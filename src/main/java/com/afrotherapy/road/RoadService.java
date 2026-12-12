package com.afrotherapy.road;

import com.afrotherapy.common.ApiException;
import com.afrotherapy.common.ApiResponse;
import com.afrotherapy.config.AfroTherapyProperties;
import com.afrotherapy.music.CommunityCatalog;
import com.afrotherapy.music.CountryCatalog;
import com.afrotherapy.notification.MailGateway;
import com.afrotherapy.waitlist.WaitlistRepository;
import com.afrotherapy.waitlist.WaitlistSignup;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.URI;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class RoadService {

    public static final String VOTE_NOTICE = "Voting shows demand. It does not guarantee that an artist will be booked.";
    public static final String MERCH_NOTICE = "A wristband is merchandise. It is not a ticket and does not reserve admission to the festival.";

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Set<String> CAMPAIGN_STATUSES = Set.of(
            VoteCampaign.DRAFT, VoteCampaign.PREVIEW, VoteCampaign.PUBLISHED, VoteCampaign.PAUSED, VoteCampaign.CLOSED
    );

    private final VoteCampaignRepository campaigns;
    private final VoteArtistRepository artists;
    private final VoterRepository voters;
    private final CommunityVoteRepository votes;
    private final ShareClickRepository shares;
    private final WristbandProductRepository products;
    private final ShopOrderRepository orders;
    private final ShopRefundRepository refunds;
    private final AdSpendRepository spend;
    private final WaitlistRepository waitlist;
    private final MailGateway mailGateway;
    private final StripeCheckout stripe;
    private final AfroTherapyProperties properties;
    private final RoadImageRepository images;
    private final XrBotRepository bots;
    private final RoadFileStore portraits;

    public RoadService(
            VoteCampaignRepository campaigns,
            VoteArtistRepository artists,
            VoterRepository voters,
            CommunityVoteRepository votes,
            ShareClickRepository shares,
            WristbandProductRepository products,
            ShopOrderRepository orders,
            ShopRefundRepository refunds,
            AdSpendRepository spend,
            WaitlistRepository waitlist,
            MailGateway mailGateway,
            StripeCheckout stripe,
            AfroTherapyProperties properties,
            RoadImageRepository images,
            XrBotRepository bots,
            RoadFileStore portraits
    ) {
        this.campaigns = campaigns;
        this.artists = artists;
        this.voters = voters;
        this.votes = votes;
        this.shares = shares;
        this.products = products;
        this.orders = orders;
        this.refunds = refunds;
        this.spend = spend;
        this.waitlist = waitlist;
        this.mailGateway = mailGateway;
        this.stripe = stripe;
        this.properties = properties;
        this.images = images;
        this.bots = bots;
        this.portraits = portraits;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> publicCampaign() {
        VoteCampaign campaign = current().orElse(null);
        if (campaign == null) {
            return Map.of("open", false, "rankingsVisible", false, "notice", VOTE_NOTICE);
        }
        boolean open = votingOpen(campaign);
        boolean rankings = rankingsVisible(campaign);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("id", campaign.getId());
        body.put("slug", campaign.getSlug());
        body.put("name", campaign.getName());
        body.put("status", campaign.getStatus());
        body.put("open", open);
        body.put("rankingsVisible", rankings);
        body.put("notice", VOTE_NOTICE);
        return body;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> publicArtists(String communityId) {
        VoteCampaign campaign = requireRanked();
        if (!CommunityCatalog.known(communityId)) {
            throw new ApiException(404, "That community is not part of XFRORAVE.");
        }
        Map<String, Long> counts = counts(campaign.getId());
        return artists.findByCampaignIdAndStatusOrderByNameAsc(campaign.getId(), VoteArtist.PUBLISHED).stream()
                .filter(artist -> communityId.equals(artist.getCommunityId()))
                .map(artist -> artistView(artist, counts))
                .toList();
    }

    @Transactional(readOnly = true)
    public Map<String, Object> publicArtist(String slug) {
        VoteCampaign campaign = current().orElseThrow(() -> new ApiException(404, "That artist is not on the voting list."));
        VoteArtist artist = artists.findByCampaignIdAndSlug(campaign.getId(), slug)
                .filter(row -> VoteArtist.PUBLISHED.equals(row.getStatus()))
                .orElseThrow(() -> new ApiException(404, "That artist is not on the voting list."));
        List<Map<String, Object>> board = rankingsVisible(campaign) ? leaderboard(campaign.getId()) : List.of();
        Map<String, Object> view = artistView(artist, counts(campaign.getId()));
        view.put("rank", board.stream().filter(row -> artist.getSlug().equals(row.get("slug"))).map(row -> row.get("rank")).findFirst().orElse(null));
        view.put("open", votingOpen(campaign));
        view.put("faces", proof(votes.findByCampaignIdAndCountedTrue(campaign.getId()).stream()
                .filter(vote -> artist.getId().equals(vote.getArtistId()))
                .toList(), bots.findByActiveTrueOrderBySortOrderAscNameAsc(), artist.getId()));
        view.put("notice", VOTE_NOTICE);
        view.put("sharePath", "/vote/artist/" + artist.getSlug());
        return view;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> publicLeaderboard() {
        VoteCampaign campaign = requireRanked();
        return leaderboard(campaign.getId());
    }

    @Transactional(readOnly = true)
    public Map<String, Object> publicFeatured() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("notice", VOTE_NOTICE);
        VoteCampaign campaign = current().orElse(null);
        if (campaign == null) {
            body.put("open", false);
            body.put("artists", List.of());
            return body;
        }
        Map<String, Long> totals = counts(campaign.getId());
        Map<String, List<CommunityVote>> countedByArtist = new HashMap<>();
        for (CommunityVote vote : votes.findByCampaignIdAndCountedTrue(campaign.getId())) {
            countedByArtist.computeIfAbsent(vote.getArtistId(), ignored -> new ArrayList<>()).add(vote);
        }
        List<XrBot> social = bots.findByActiveTrueOrderBySortOrderAscNameAsc();
        List<Map<String, Object>> featured = artists.findByCampaignIdAndStatusOrderByNameAsc(campaign.getId(), VoteArtist.PUBLISHED).stream()
                .filter(artist -> Boolean.TRUE.equals(artist.getFeatured()))
                .map(artist -> {
                    Map<String, Object> view = artistView(artist, totals);
                    view.put("faces", proof(countedByArtist.getOrDefault(artist.getId(), List.of()), social, artist.getId()));
                    return view;
                })
                .sorted(Comparator.comparingLong((Map<String, Object> row) -> ((Number) row.get("votes")).longValue()).reversed())
                .toList();
        body.put("open", votingOpen(campaign));
        body.put("status", campaign.getStatus());
        body.put("artists", featured);
        return body;
    }

    @Transactional
    public ApiResponse<Map<String, String>> castVote(RoadRequests.VoteRequest request) {
        if (StringUtils.hasText(request.website())) {
            return ApiResponse.ok(Map.of(), "Check your inbox to confirm this vote.");
        }
        VoteCampaign campaign = requireOpen();
        if (!CommunityCatalog.known(request.communityId())) {
            throw new ApiException(400, "Choose a musical community from the XFRORAVE list.");
        }
        VoteArtist artist = artists.findByCampaignIdAndSlug(campaign.getId(), request.artistSlug().trim())
                .filter(row -> VoteArtist.PUBLISHED.equals(row.getStatus()))
                .orElseThrow(() -> new ApiException(404, "That artist is not on the voting list."));
        if (!artist.getCommunityId().equals(request.communityId())) {
            throw new ApiException(400, "That artist is listed under a different community.");
        }
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        Voter voter = voters.findByEmail(email).orElseGet(() -> newVoter(email, request));
        if (voter.getReferredBy() == null) {
            applyReferral(voter, request.referralCode());
        }
        if (request.marketingConsent()) {
            voter.setMarketingConsent(true);
        }
        if (StringUtils.hasText(request.city())) {
            voter.setCity(request.city().trim());
        }
        if (StringUtils.hasText(request.country())) {
            voter.setCountry(request.country().trim());
        }
        voters.save(voter);

        CommunityVote vote = votes.findByCampaignIdAndVoterIdAndCommunityId(campaign.getId(), voter.getId(), artist.getCommunityId())
                .orElseGet(CommunityVote::new);
        if (vote.getId() == null) {
            vote.setId(UUID.randomUUID().toString());
            vote.setCampaignId(campaign.getId());
            vote.setVoterId(voter.getId());
            vote.setCommunityId(artist.getCommunityId());
        }
        vote.setArtistId(artist.getId());
        vote.setCounted(voter.isEmailVerified());
        vote.setUpdatedAt(Instant.now());
        votes.save(vote);

        Map<String, String> data = new LinkedHashMap<>();
        data.put("referralCode", voter.getReferralCode());
        data.put("sharePath", "/vote/artist/" + artist.getSlug() + "?ref=" + voter.getReferralCode());
        if (!voter.isEmailVerified()) {
            if (!mailGateway.enabled()) {
                return ApiResponse.ok(data, "Your vote is saved. Confirmation email is not configured in this environment yet, so this vote is not counted.");
            }
            sendConfirm(voter);
            return ApiResponse.ok(data, "Check your inbox to confirm your email. The vote is counted after that. Marketing mail stays off unless you opted in.");
        }
        return ApiResponse.ok(data, "Your vote for this community is now with " + artist.getName() + ". You can change it.");
    }

    @Transactional
    public ApiResponse<Map<String, String>> confirmVote(String token) {
        if (!StringUtils.hasText(token) || token.length() > 128) {
            throw new ApiException(400, "This link is not valid.");
        }
        Voter voter = voters.findByConfirmToken(token.trim())
                .orElseThrow(() -> new ApiException(404, "This link is not valid."));
        if (!voter.isEmailVerified()) {
            voter.setEmailVerified(true);
            voter.setVerifiedAt(Instant.now());
            voters.save(voter);
        }
        for (CommunityVote vote : votes.findByVoterId(voter.getId())) {
            campaigns.findById(vote.getCampaignId()).ifPresent(campaign -> {
                vote.setCounted(true);
                vote.setUpdatedAt(Instant.now());
                votes.save(vote);
            });
        }
        Map<String, String> data = Map.of("referralCode", voter.getReferralCode());
        return ApiResponse.ok(data, "Your email is confirmed and your votes are counted. A vote is not a booking.");
    }

    @Transactional
    public ApiResponse<Void> nominate(RoadRequests.NominationRequest request) {
        if (StringUtils.hasText(request.website())) {
            return ApiResponse.ok(null, "Nomination received. It stays private until the team reviews it.");
        }
        VoteCampaign campaign = requireOpen();
        if (!CommunityCatalog.known(request.communityId())) {
            throw new ApiException(400, "Choose a musical community from the XFRORAVE list.");
        }
        VoteArtist artist = new VoteArtist();
        artist.setId(UUID.randomUUID().toString());
        artist.setCampaignId(campaign.getId());
        artist.setName(request.name().trim());
        artist.setSlug(uniqueSlug(campaign.getId(), request.name()));
        artist.setCommunityId(request.communityId());
        artist.setStatus(VoteArtist.NOMINATED);
        artist.setNomineeEmail(request.email().trim().toLowerCase(Locale.ROOT));
        artist.setNote(blank(request.note()));
        artist.setCreatedAt(Instant.now());
        artists.save(artist);
        return ApiResponse.accepted("Nomination received. It is not on the public list until the team publishes it.");
    }

    @Transactional
    public ApiResponse<Void> share(RoadRequests.ShareRequest request) {
        if (StringUtils.hasText(request.website())) {
            return ApiResponse.ok(null, "Recorded.");
        }
        VoteCampaign campaign = requireRanked();
        artists.findByCampaignIdAndSlug(campaign.getId(), request.artistSlug().trim())
                .filter(row -> VoteArtist.PUBLISHED.equals(row.getStatus()))
                .orElseThrow(() -> new ApiException(404, "That artist is not on the voting list."));
        ShareClick click = new ShareClick();
        click.setId(UUID.randomUUID().toString());
        click.setCampaignId(campaign.getId());
        click.setArtistSlug(request.artistSlug().trim());
        click.setReferralCode(blank(request.referralCode()));
        click.setCreatedAt(Instant.now());
        shares.save(click);
        return ApiResponse.ok(null, "Recorded.");
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> publicProducts() {
        return products.findByActiveTrueOrderByNameAsc().stream()
                .sorted(Comparator.comparingInt((WristbandProduct product) -> product.getDisplayOrder() == null ? 0 : product.getDisplayOrder())
                        .thenComparing(WristbandProduct::getName))
                .map(this::publicProduct)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<WristbandProduct> allProducts() {
        return products.findAll();
    }

    @Transactional
    public ApiResponse<Map<String, String>> checkout(RoadRequests.CheckoutRequest request) {
        if (StringUtils.hasText(request.website())) {
            return ApiResponse.ok(Map.of(), "Checkout opened.");
        }
        if (!stripe.enabled()) {
            throw new ApiException(503, "Hosted checkout is not configured yet. No payment was taken.");
        }
        if (request.lines() == null || request.lines().isEmpty()) {
            throw new ApiException(400, "Choose a wristband.");
        }
        ShopOrder order = new ShopOrder();
        order.setId(UUID.randomUUID().toString());
        order.setPublicToken(token());
        order.setEmail(request.email().trim().toLowerCase(Locale.ROOT));
        order.setStatus(ShopOrder.PENDING);
        order.setShipName(request.shipName().trim());
        order.setLine1(request.line1().trim());
        order.setCity(request.city().trim());
        order.setPostalCode(request.postalCode().trim());
        order.setCountry(request.country().trim());
        order.setCurrency("EUR");
        order.setMerchandiseOnly(true);
        order.setProvider("STRIPE");
        order.setCreatedAt(Instant.now());
        List<ShopOrder.ShopOrderLine> lines = new ArrayList<>();
        int total = 0;
        for (RoadRequests.CheckoutLine requested : request.lines()) {
            WristbandProduct product = products.findBySlug(requested.slug())
                    .filter(WristbandProduct::isActive)
                    .orElseThrow(() -> new ApiException(404, "That wristband is not for sale."));
            if (!product.purchasable()) {
                throw new ApiException(409, product.getName() + " is not available to order.");
            }
            boolean hold = product.sellable() >= requested.quantity();
            if (!hold && !"PREORDER".equals(product.resolvedAvailability())) {
                throw new ApiException(409, product.getName() + " does not have enough stock.");
            }
            if (hold) {
                product.setStock(product.getStock() - requested.quantity());
                products.save(product);
            }
            ShopOrder.ShopOrderLine line = new ShopOrder.ShopOrderLine();
            line.setProductId(product.getId());
            line.setProductName(product.getName());
            line.setQuantity(requested.quantity());
            line.setUnitCents(product.getPriceCents());
            line.setStockHeld(hold);
            lines.add(line);
            total += Math.multiplyExact(product.getPriceCents(), requested.quantity());
            order.setCurrency(product.getCurrency());
        }
        order.setLines(lines);
        order.setTotalCents(total);
        orders.save(order);
        String site = siteUrl();
        try {
            StripeCheckout.Session session = stripe.createSession(
                    order,
                    site + "/wristbands/order?token=" + order.getPublicToken() + "&session_id={CHECKOUT_SESSION_ID}",
                    site + "/wristbands?cancelled=1"
            );
            order.setProviderSessionId(session.id());
            order.setProviderPaymentId(blank(session.paymentIntent()));
            orders.save(order);
            return ApiResponse.ok(Map.of("url", session.url(), "token", order.getPublicToken()), "Continue to the hosted payment page. Card details stay with the payment provider.");
        } catch (RuntimeException ex) {
            restoreStock(order);
            order.setStatus(ShopOrder.CANCELLED);
            orders.save(order);
            throw ex;
        }
    }

    @Transactional
    public Map<String, Object> orderStatus(String token, String sessionId) {
        ShopOrder order = orders.findByPublicToken(token == null ? "" : token.trim())
                .orElseThrow(() -> new ApiException(404, "This order link is not valid."));
        if (ShopOrder.PENDING.equals(order.getStatus()) && stripe.enabled() && StringUtils.hasText(sessionId)) {
            StripeCheckout.Session session = stripe.retrieve(sessionId.trim());
            if ("paid".equals(session.paymentStatus())) {
                markPaid(order, session.paymentIntent());
            }
        }
        return orderView(order, false);
    }

    @Transactional
    public void completeFromWebhook(String orderId, String paymentIntent, String paymentStatus) {
        if (!"paid".equals(paymentStatus)) {
            return;
        }
        ShopOrder order = orders.findById(orderId).orElse(null);
        if (order == null) {
            return;
        }
        markPaid(order, paymentIntent);
    }

    @Transactional(readOnly = true)
    public List<VoteCampaign> adminCampaigns() {
        return campaigns.findAll();
    }

    @Transactional
    public VoteCampaign saveCampaign(RoadRequests.CampaignWrite request) {
        VoteCampaign campaign = new VoteCampaign();
        campaign.setId(UUID.randomUUID().toString());
        campaign.setName(request.name().trim());
        campaign.setSlug(StringUtils.hasText(request.slug()) ? slug(request.slug()) : slug(request.name()));
        if (campaigns.findBySlug(campaign.getSlug()).isPresent()) {
            throw new ApiException(409, "A campaign with that slug already exists.");
        }
        campaign.setStatus(VoteCampaign.DRAFT);
        campaign.setCreatedAt(Instant.now());
        campaign.setUpdatedAt(campaign.getCreatedAt());
        return campaigns.save(campaign);
    }

    @Transactional
    public VoteCampaign setStatus(String id, String status) {
        String next = status.trim().toUpperCase(Locale.ROOT);
        if (!CAMPAIGN_STATUSES.contains(next)) {
            throw new ApiException(400, "Choose draft, preview, published, paused or closed.");
        }
        VoteCampaign campaign = campaigns.findById(id).orElseThrow(() -> new ApiException(404, "Campaign not found."));
        campaign.setStatus(next);
        campaign.setUpdatedAt(Instant.now());
        return campaigns.save(campaign);
    }

    @Transactional
    public AdSpend addSpend(String campaignId, RoadRequests.SpendWrite request) {
        if (!campaigns.existsById(campaignId)) {
            throw new ApiException(404, "Campaign not found.");
        }
        AdSpend row = new AdSpend();
        row.setId(UUID.randomUUID().toString());
        row.setCampaignId(campaignId);
        row.setAmountCents(request.amountCents());
        row.setNote(request.note().trim());
        row.setRecordedAt(Instant.now());
        return spend.save(row);
    }

    @Transactional(readOnly = true)
    public List<VoteArtist> adminArtists(String campaignId) {
        VoteCampaign campaign = resolveCampaign(campaignId);
        return artists.findByCampaignIdOrderByCreatedAtDesc(campaign.getId());
    }

    @Transactional
    public VoteArtist addArtist(RoadRequests.ArtistWrite request) {
        if (!campaigns.existsById(request.campaignId())) {
            throw new ApiException(404, "Campaign not found.");
        }
        if (!CommunityCatalog.known(request.communityId())) {
            throw new ApiException(400, "Choose a musical community from the XFRORAVE list.");
        }
        VoteArtist artist = new VoteArtist();
        artist.setId(UUID.randomUUID().toString());
        artist.setCampaignId(request.campaignId());
        artist.setName(request.name().trim());
        artist.setSlug(uniqueSlug(request.campaignId(), request.name()));
        artist.setCommunityId(request.communityId());
        artist.setStatus(VoteArtist.PUBLISHED);
        artist.setCreatedAt(Instant.now());
        applyPresentation(artist, request.voteGoal(), request.countryCode(), request.city(), request.featured(), request.imageUrl(), request.shownVotes(), request.instagramUrl(), request.spotifyUrl(), request.youtubeUrl(), request.tiktokUrl(), request.xUrl());
        return artists.save(artist);
    }

    @Transactional
    public VoteArtist setPresentation(String id, RoadRequests.ArtistPresentation request) {
        VoteArtist artist = artists.findById(id).orElseThrow(() -> new ApiException(404, "Artist not found."));
        applyPresentation(artist, request.voteGoal(), request.countryCode(), request.city(), request.featured(), request.imageUrl(), request.shownVotes(), request.instagramUrl(), request.spotifyUrl(), request.youtubeUrl(), request.tiktokUrl(), request.xUrl());
        return artists.save(artist);
    }

    @Transactional
    public Map<String, String> storePortrait(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ApiException(400, "Choose a picture to upload.");
        }
        byte[] bytes = readPortrait(file);
        if (bytes.length > 8 * 1024 * 1024) {
            throw new ApiException(400, "Pictures must be 8 MB or smaller.");
        }
        Detected detected = detectPortrait(bytes);
        if (detected == null) {
            throw new ApiException(400, "Upload a JPEG, PNG or WebP picture.");
        }
        String id = UUID.randomUUID().toString();
        String storageName = id + "." + detected.extension;
        portraits.write(storageName, bytes);
        RoadImage image = new RoadImage();
        image.setId(id);
        image.setStorageName(storageName);
        image.setContentType(detected.contentType);
        image.setByteSize(bytes.length);
        image.setCreatedAt(Instant.now());
        images.save(image);
        return Map.of("id", id, "url", "/api/v1/road/media/" + id);
    }

    @Transactional(readOnly = true)
    public Stored portrait(String id) {
        RoadImage image = images.findById(id).orElseThrow(() -> new ApiException(404, "That picture could not be found."));
        return new Stored(portraits.read(image.getStorageName()), image.getContentType());
    }

    @Transactional(readOnly = true)
    public List<XrBot> adminBots() {
        return bots.findAllByOrderBySortOrderAscNameAsc();
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> publicBots() {
        return bots.findByActiveTrueOrderBySortOrderAscNameAsc().stream().map(bot -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", bot.getId());
            row.put("name", bot.getName());
            row.put("imageUrl", bot.getImageUrl());
            return row;
        }).toList();
    }

    @Transactional
    public XrBot saveBot(String id, RoadRequests.BotWrite request) {
        XrBot bot = id == null ? new XrBot() : bots.findById(id).orElseThrow(() -> new ApiException(404, "That bot could not be found."));
        if (bot.getId() == null) {
            bot.setId(UUID.randomUUID().toString());
            bot.setCreatedAt(Instant.now());
        }
        bot.setName(request.name().trim());
        bot.setImageUrl(picture(request.imageUrl()));
        bot.setActive(!Boolean.FALSE.equals(request.active()));
        bot.setSortOrder(request.sortOrder() == null ? 0 : request.sortOrder());
        bot.setArtistIds(placement(request.artistIds()));
        return bots.save(bot);
    }

    @Transactional
    public void deleteArtist(String id) {
        if (!artists.existsById(id)) {
            throw new ApiException(404, "Artist not found.");
        }
        votes.deleteByArtistId(id);
        artists.deleteById(id);
    }

    @Transactional
    public void deleteBot(String id) {
        if (!bots.existsById(id)) {
            throw new ApiException(404, "That social proof could not be found.");
        }
        bots.deleteById(id);
    }

    @Transactional
    public VoteArtist setArtistStatus(String id, String status) {
        String next = status.trim().toUpperCase(Locale.ROOT);
        if (!Set.of(VoteArtist.PUBLISHED, VoteArtist.NOMINATED, VoteArtist.REJECTED).contains(next)) {
            throw new ApiException(400, "Choose published, nominated or rejected.");
        }
        VoteArtist artist = artists.findById(id).orElseThrow(() -> new ApiException(404, "Artist not found."));
        artist.setStatus(next);
        return artists.save(artist);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> adminLeaderboard(String campaignId) {
        return leaderboard(resolveCampaign(campaignId).getId());
    }

    @Transactional
    public WristbandProduct saveProduct(String id, RoadRequests.ProductWrite request) {
        WristbandProduct product = id == null
                ? new WristbandProduct()
                : products.findById(id).orElseThrow(() -> new ApiException(404, "Product not found."));
        if (product.getId() == null) {
            product.setId(UUID.randomUUID().toString());
            product.setSlug(uniqueProductSlug(request.name()));
        }
        if (StringUtils.hasText(request.communityId()) && !CommunityCatalog.known(request.communityId())) {
            throw new ApiException(400, "Choose a musical community from the XFRORAVE list.");
        }
        product.setName(request.name().trim());
        product.setCommunityId(blank(request.communityId()));
        product.setDescription(blank(request.description()));
        product.setPhotoUrl(blank(request.photoUrl()));
        product.setPriceCents(request.priceCents());
        product.setCurrency(StringUtils.hasText(request.currency()) ? request.currency().trim().toUpperCase(Locale.ROOT) : "EUR");
        if (product.getSlug() == null) {
            product.setStock(request.stock());
        } else if (id == null) {
            product.setStock(request.stock());
        }
        if (id == null) {
            product.setStock(request.stock());
        }
        applyCatalogue(product, request);
        return products.save(product);
    }

    private void applyCatalogue(WristbandProduct product, RoadRequests.ProductWrite request) {
        String publication = StringUtils.hasText(request.publication())
                ? request.publication().trim().toUpperCase(Locale.ROOT)
                : (request.active() ? "PUBLISHED" : "DRAFT");
        if (!Set.of("DRAFT", "PUBLISHED").contains(publication)) {
            throw new ApiException(400, "Choose draft or published.");
        }
        String availability = StringUtils.hasText(request.availability())
                ? request.availability().trim().toUpperCase(Locale.ROOT)
                : (request.preorderEnabled() ? "PREORDER" : "IN_STOCK");
        if (!Set.of("COMING_SOON", "PREORDER", "IN_STOCK", "LOW_STOCK", "SOLD_OUT", "DISCONTINUED").contains(availability)) {
            throw new ApiException(400, "Choose an availability status.");
        }
        String collection = blank(request.collection());
        if (collection != null) {
            collection = collection.toUpperCase(Locale.ROOT);
            if (!Set.of("XR_ORIGINALS", "SOUND_IDENTITY", "CULTURAL_IDENTITY", "LIFESTYLE", "FOUNDING", "LIMITED").contains(collection)) {
                throw new ApiException(400, "Choose a collection.");
            }
        }
        String fulfilment = StringUtils.hasText(request.fulfilmentMethod())
                ? request.fulfilmentMethod().trim().toUpperCase(Locale.ROOT)
                : "INTERNAL_FULFILMENT";
        if (!Set.of("INTERNAL_FULFILMENT", "THIRD_PARTY_LOGISTICS", "SUPPLIER_FULFILMENT", "PREORDER_BATCH").contains(fulfilment)) {
            throw new ApiException(400, "Choose a fulfilment method.");
        }
        String country = blank(request.countryCode());
        if (country != null) {
            country = country.toUpperCase(Locale.ROOT);
            if (!CountryCatalog.known(country)) {
                throw new ApiException(400, "Choose a country from the list.");
            }
        }
        product.setPublication(publication);
        product.setActive("PUBLISHED".equals(publication));
        product.setAvailability(availability);
        product.setPreorderEnabled("PREORDER".equals(availability));
        product.setCollection(collection);
        product.setCountryCode(country);
        product.setColours(blank(request.colours()));
        product.setSizes(blank(request.sizes()));
        product.setCompareAtCents(request.compareAtCents());
        product.setManufacturingCostCents(request.manufacturingCostCents());
        product.setLandedCostCents(request.landedCostCents());
        product.setSku(blank(request.sku()));
        if (request.reservedQuantity() != null) {
            product.setReservedQuantity(request.reservedQuantity());
        } else if (product.getReservedQuantity() == null) {
            product.setReservedQuantity(0);
        }
        if (product.getSoldQuantity() == null) {
            product.setSoldQuantity(0);
        }
        product.setSupplier(blank(request.supplier()));
        product.setSupplierSku(blank(request.supplierSku()));
        product.setNfcChipType(blank(request.nfcChipType()));
        product.setFeatured(Boolean.TRUE.equals(request.featured()));
        product.setLimitedEdition(Boolean.TRUE.equals(request.limitedEdition()));
        product.setDisplayOrder(request.displayOrder() == null ? 0 : request.displayOrder());
        product.setFrontImageUrl(imageAddress(request.frontImageUrl()));
        product.setBackImageUrl(imageAddress(request.backImageUrl()));
        product.setPhotoUrl(imageAddress(request.photoUrl()));
        product.setFulfilmentMethod(fulfilment);
        product.setIdentifierRequired(request.identifierRequired());
    }

    private Map<String, Object> publicProduct(WristbandProduct product) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", product.getId());
        row.put("slug", product.getSlug());
        row.put("name", product.getName());
        row.put("description", product.getDescription());
        row.put("photoUrl", product.getPhotoUrl());
        row.put("frontImageUrl", product.getFrontImageUrl());
        row.put("backImageUrl", product.getBackImageUrl());
        row.put("collection", product.getCollection());
        row.put("communityId", product.getCommunityId());
        row.put("countryCode", product.getCountryCode());
        row.put("flag", CountryCatalog.flag(product.getCountryCode()));
        row.put("colours", splitList(product.getColours()));
        row.put("sizes", splitList(product.getSizes()));
        row.put("priceCents", product.getPriceCents());
        row.put("compareAtCents", product.getCompareAtCents());
        row.put("currency", product.getCurrency());
        row.put("stock", product.sellable());
        row.put("availability", product.resolvedAvailability());
        row.put("featured", Boolean.TRUE.equals(product.getFeatured()));
        row.put("limitedEdition", Boolean.TRUE.equals(product.getLimitedEdition()));
        row.put("displayOrder", product.getDisplayOrder() == null ? 0 : product.getDisplayOrder());
        row.put("purchasable", product.purchasable());
        row.put("preorder", "PREORDER".equals(product.resolvedAvailability()));
        return row;
    }

    private static List<String> splitList(String value) {
        if (!StringUtils.hasText(value)) {
            return List.of();
        }
        return java.util.Arrays.stream(value.split(","))
                .map(String::trim)
                .filter(StringUtils::hasText)
                .toList();
    }

    private static String imageAddress(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        String address = value.trim();
        boolean sitePath = address.startsWith("/") && !address.startsWith("//");
        boolean https = address.startsWith("https://");
        if (!sitePath && !https) {
            throw new ApiException(400, "An image address must be an https link or a path on this site.");
        }
        return address;
    }

    @Transactional
    public WristbandProduct setStock(String id, int stock) {
        WristbandProduct product = products.findById(id).orElseThrow(() -> new ApiException(404, "Product not found."));
        product.setStock(stock);
        return products.save(product);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> adminOrders() {
        return orders.findAllByOrderByCreatedAtDesc().stream().map(order -> orderView(order, true)).toList();
    }

    @Transactional
    public Map<String, Object> refund(String orderId, RoadRequests.RefundWrite request) {
        ShopOrder order = orders.findById(orderId).orElseThrow(() -> new ApiException(404, "Order not found."));
        if (!ShopOrder.PAID.equals(order.getStatus())) {
            throw new ApiException(409, "Only a paid merchandise order can be refunded.");
        }
        int remaining = order.getTotalCents() - order.getRefundedCents();
        if (request.amountCents() > remaining) {
            throw new ApiException(400, "That refund is larger than the amount still paid.");
        }
        String reference = null;
        if (StringUtils.hasText(order.getProviderPaymentId()) && stripe.enabled()) {
            reference = stripe.refund(order.getProviderPaymentId(), request.amountCents());
        }
        ShopRefund refund = new ShopRefund();
        refund.setId(UUID.randomUUID().toString());
        refund.setOrderId(order.getId());
        refund.setAmountCents(request.amountCents());
        refund.setReason(request.reason().trim());
        refund.setProviderReference(reference);
        refund.setCreatedAt(Instant.now());
        refunds.save(refund);
        order.setRefundedCents(order.getRefundedCents() + request.amountCents());
        if (order.getRefundedCents() >= order.getTotalCents()) {
            order.setStatus(ShopOrder.REFUNDED);
            for (ShopOrder.ShopOrderLine line : order.getLines()) {
                products.findById(line.getProductId()).ifPresent(product -> {
                    product.setSoldQuantity(Math.max(0, product.sold() - line.getQuantity()));
                    products.save(product);
                });
            }
            restoreStock(order);
        }
        orders.save(order);
        return orderView(order, true);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> referrals(String campaignId) {
        String id = resolveCampaign(campaignId).getId();
        Map<String, Long> clicks = new LinkedHashMap<>();
        for (ShareClick click : shares.findByCampaignId(id)) {
            clicks.merge(click.getArtistSlug(), 1L, Long::sum);
        }
        Map<String, Long> signups = new LinkedHashMap<>();
        voters.findAll().stream()
                .filter(voter -> StringUtils.hasText(voter.getReferredBy()))
                .forEach(voter -> signups.merge(voter.getReferredBy(), 1L, Long::sum));
        return Map.of("shareClicks", clicks, "referralSignups", signups);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> insights(String campaignId) {
        VoteCampaign campaign = resolveCampaign(campaignId);
        List<CommunityVote> counted = votes.findByCampaignIdAndCountedTrue(campaign.getId());
        Set<String> voterIds = counted.stream().map(CommunityVote::getVoterId).collect(java.util.stream.Collectors.toSet());
        List<Voter> votingPeople = voters.findAllById(voterIds);
        Map<String, Long> countries = new LinkedHashMap<>();
        for (Voter voter : votingPeople) {
            if (StringUtils.hasText(voter.getCountry())) {
                countries.merge(voter.getCountry(), 1L, Long::sum);
            }
        }
        Map<String, Long> communities = new LinkedHashMap<>();
        for (CommunityVote vote : counted) {
            communities.merge(vote.getCommunityId(), 1L, Long::sum);
        }
        List<ShopOrder> paid = orders.findAll().stream()
                .filter(order -> ShopOrder.PAID.equals(order.getStatus()) || ShopOrder.REFUNDED.equals(order.getStatus()))
                .toList();
        int gross = paid.stream().mapToInt(ShopOrder::getTotalCents).sum();
        int refunded = paid.stream().mapToInt(ShopOrder::getRefundedCents).sum();
        long paying = paid.stream().map(ShopOrder::getEmail).distinct().count();
        int ad = spend.findByCampaignIdOrderByRecordedAtDesc(campaign.getId()).stream().mapToInt(AdSpend::getAmountCents).sum();
        long verified = voters.countByEmailVerifiedTrue();
        long confirmedWaitlist = waitlist.findAll().stream().filter(row -> "CONFIRMED".equals(row.getStatus())).count();
        Set<String> paidEmails = paid.stream().map(ShopOrder::getEmail).collect(java.util.stream.Collectors.toSet());
        long converted = waitlist.findAll().stream()
                .filter(row -> "CONFIRMED".equals(row.getStatus()))
                .map(WaitlistSignup::getEmail)
                .filter(paidEmails::contains)
                .distinct()
                .count();
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("campaign", campaign.getName());
        body.put("verifiedRegistrations", verified);
        body.put("uniqueVoters", voterIds.size());
        body.put("totalVotes", counted.size());
        body.put("rankings", leaderboard(campaign.getId()));
        body.put("communities", communities);
        body.put("countries", countries);
        body.put("wristbandOrders", paid.size());
        body.put("payingCustomers", paying);
        body.put("grossCents", gross);
        body.put("refundCents", refunded);
        body.put("netCents", gross - refunded);
        body.put("adSpendCents", ad);
        body.put("costPerVerifiedRegistrationCents", verified == 0 ? null : ad / verified);
        body.put("costPerPayingCustomerCents", paying == 0 ? null : ad / paying);
        body.put("confirmedWaitlist", confirmedWaitlist);
        body.put("waitlistPurchases", converted);
        body.put("waitlistConversion", confirmedWaitlist == 0 ? null : (double) converted / confirmedWaitlist);
        body.putAll(referrals(campaign.getId()));
        return body;
    }

    @Transactional(readOnly = true)
    public String reportCsv(String campaignId) {
        Map<String, Object> data = insights(campaignId);
        StringBuilder csv = new StringBuilder();
        csv.append("section,label,value\n");
        metric(csv, "summary", "Verified registrations", data.get("verifiedRegistrations"));
        metric(csv, "summary", "Unique voters", data.get("uniqueVoters"));
        metric(csv, "summary", "Total votes", data.get("totalVotes"));
        metric(csv, "summary", "Wristband orders", data.get("wristbandOrders"));
        metric(csv, "summary", "Paying customers", data.get("payingCustomers"));
        metric(csv, "summary", "Gross cents", data.get("grossCents"));
        metric(csv, "summary", "Refund cents", data.get("refundCents"));
        metric(csv, "summary", "Net cents", data.get("netCents"));
        metric(csv, "summary", "Ad spend cents", data.get("adSpendCents"));
        metric(csv, "summary", "Cost per verified registration cents", data.get("costPerVerifiedRegistrationCents"));
        metric(csv, "summary", "Cost per paying customer cents", data.get("costPerPayingCustomerCents"));
        metric(csv, "summary", "Confirmed waitlist", data.get("confirmedWaitlist"));
        metric(csv, "summary", "Waitlist purchases", data.get("waitlistPurchases"));
        metric(csv, "summary", "Waitlist conversion", data.get("waitlistConversion"));
        for (Map<String, Object> row : castList(data.get("rankings"))) {
            metric(csv, "ranking", String.valueOf(row.get("name")), row.get("votes"));
        }
        writeMap(csv, "community", data.get("communities"));
        writeMap(csv, "country", data.get("countries"));
        writeMap(csv, "share_clicks", data.get("shareClicks"));
        writeMap(csv, "referral_signups", data.get("referralSignups"));
        return csv.toString();
    }

    private void markPaid(ShopOrder order, String paymentIntent) {
        if (!ShopOrder.PENDING.equals(order.getStatus())) {
            if (StringUtils.hasText(paymentIntent)) {
                order.setProviderPaymentId(paymentIntent);
                orders.save(order);
            }
            return;
        }
        for (ShopOrder.ShopOrderLine line : order.getLines()) {
            WristbandProduct product = products.findById(line.getProductId()).orElse(null);
            if (product != null) {
                product.setSoldQuantity(product.sold() + line.getQuantity());
                products.save(product);
            }
            if (product != null && product.isIdentifierRequired() && !StringUtils.hasText(line.getWristbandCodes())) {
                List<String> codes = new ArrayList<>();
                for (int i = 0; i < line.getQuantity(); i++) {
                    codes.add("ATW-" + token().substring(0, 8).toUpperCase(Locale.ROOT));
                }
                line.setWristbandCodes(String.join(" ", codes));
            }
        }
        order.setStatus(ShopOrder.PAID);
        if (StringUtils.hasText(paymentIntent)) {
            order.setProviderPaymentId(paymentIntent);
        }
        orders.save(order);
    }

    private void restoreStock(ShopOrder order) {
        for (ShopOrder.ShopOrderLine line : order.getLines()) {
            if (!line.isStockHeld()) {
                continue;
            }
            products.findById(line.getProductId()).ifPresent(product -> {
                product.setStock(product.getStock() + line.getQuantity());
                products.save(product);
            });
            line.setStockHeld(false);
        }
    }

    private Map<String, Object> orderView(ShopOrder order, boolean admin) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("id", order.getId());
        body.put("status", order.getStatus());
        body.put("totalCents", order.getTotalCents());
        body.put("refundedCents", order.getRefundedCents());
        body.put("currency", order.getCurrency());
        body.put("merchandiseOnly", order.isMerchandiseOnly());
        body.put("notice", MERCH_NOTICE);
        body.put("createdAt", order.getCreatedAt());
        body.put("lines", order.getLines().stream().map(line -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("name", line.getProductName());
            row.put("quantity", line.getQuantity());
            row.put("unitCents", line.getUnitCents());
            row.put("wristbandCodes", line.getWristbandCodes());
            return row;
        }).toList());
        if (admin) {
            body.put("email", order.getEmail());
            body.put("shipName", order.getShipName());
            body.put("city", order.getCity());
            body.put("country", order.getCountry());
            body.put("provider", order.getProvider());
            body.put("providerPaymentId", order.getProviderPaymentId());
        }
        return body;
    }

    private List<Map<String, Object>> leaderboard(String campaignId) {
        Map<String, Long> counts = counts(campaignId);
        List<VoteArtist> rows = artists.findByCampaignIdAndStatusOrderByNameAsc(campaignId, VoteArtist.PUBLISHED);
        rows.sort(Comparator.comparingLong((VoteArtist artist) -> counts.getOrDefault(artist.getId(), 0L)).reversed()
                .thenComparing(VoteArtist::getName));
        List<Map<String, Object>> board = new ArrayList<>();
        int rank = 0;
        long previous = -1;
        int index = 0;
        for (VoteArtist artist : rows) {
            index++;
            long count = counts.getOrDefault(artist.getId(), 0L);
            if (count != previous) {
                rank = index;
                previous = count;
            }
            Map<String, Object> row = artistView(artist, counts);
            row.put("rank", rank);
            board.add(row);
        }
        return board;
    }

    private Map<String, Long> counts(String campaignId) {
        Map<String, Long> counts = new HashMap<>();
        for (CommunityVote vote : votes.findByCampaignIdAndCountedTrue(campaignId)) {
            counts.merge(vote.getArtistId(), 1L, Long::sum);
        }
        return counts;
    }

    private Map<String, Object> artistView(VoteArtist artist, Map<String, Long> counts) {
        Map<String, Object> row = new LinkedHashMap<>();
        long counted = counts.getOrDefault(artist.getId(), 0L);
        long total = artist.getShownVotes() == null ? counted : artist.getShownVotes();
        Integer goal = artist.getVoteGoal();
        row.put("slug", artist.getSlug());
        row.put("name", artist.getName());
        row.put("communityId", artist.getCommunityId());
        row.put("votes", total);
        row.put("voteGoal", goal);
        row.put("goalReached", goal != null && goal > 0 && total >= goal);
        row.put("countryCode", artist.getCountryCode());
        row.put("country", CountryCatalog.name(artist.getCountryCode()));
        row.put("flag", CountryCatalog.flag(artist.getCountryCode()));
        row.put("city", artist.getCity());
        row.put("imageUrl", artist.getImageUrl());
        row.put("featured", Boolean.TRUE.equals(artist.getFeatured()));
        List<Map<String, String>> links = new ArrayList<>();
        addLink(links, "IG", artist.getInstagramUrl());
        addLink(links, "Spotify", artist.getSpotifyUrl());
        addLink(links, "YouTube", artist.getYoutubeUrl());
        addLink(links, "TikTok", artist.getTiktokUrl());
        addLink(links, "X", artist.getXUrl());
        if (!links.isEmpty()) {
            row.put("links", links);
        }
        return row;
    }

    private void addLink(List<Map<String, String>> links, String label, String url) {
        if (url == null || url.isBlank()) {
            return;
        }
        Map<String, String> link = new LinkedHashMap<>();
        link.put("label", label);
        link.put("url", url);
        links.add(link);
    }

    private void applyPresentation(VoteArtist artist, Integer voteGoal, String countryCode, String city, Boolean featured, String imageUrl, Integer shownVotes, String instagramUrl, String spotifyUrl, String youtubeUrl, String tiktokUrl, String xUrl) {
        String code = blank(countryCode);
        if (code != null) {
            code = code.toUpperCase(Locale.ROOT);
            if (!CountryCatalog.known(code)) {
                throw new ApiException(400, "Choose a country from the list.");
            }
        }
        artist.setVoteGoal(voteGoal);
        artist.setCountryCode(code);
        artist.setCity(blank(city));
        artist.setFeatured(Boolean.TRUE.equals(featured));
        artist.setImageUrl(picture(imageUrl));
        artist.setShownVotes(shownVotes);
        artist.setInstagramUrl(profileLink(instagramUrl, "Instagram", "instagram.com", ""));
        artist.setSpotifyUrl(spotifyProfile(spotifyUrl));
        artist.setYoutubeUrl(profileLink(youtubeUrl, "YouTube", "youtube.com", "@"));
        artist.setTiktokUrl(profileLink(tiktokUrl, "TikTok", "tiktok.com", "@"));
        artist.setXUrl(profileLink(xUrl, "X", "x.com", ""));
    }

    private String spotifyProfile(String raw) {
        String value = blank(raw);
        if (value == null) {
            return null;
        }
        if (value.matches("[A-Za-z0-9]{22}")) {
            value = "https://open.spotify.com/artist/" + value;
        }
        return "https://open.spotify.com/artist/" + SpotifyArtistLink.id(value);
    }

    private String profileLink(String raw, String label, String host, String handlePrefix) {
        String value = blank(raw);
        if (value == null) {
            return null;
        }
        if (value.regionMatches(true, 0, "https://", 0, 8)) {
            URI uri;
            try {
                uri = URI.create(value);
            } catch (IllegalArgumentException ex) {
                throw new ApiException(400, label + " needs a handle or an https link.");
            }
            String found = uri.getHost() == null ? "" : uri.getHost().toLowerCase(Locale.ROOT);
            if (found.startsWith("www.")) {
                found = found.substring(4);
            }
            boolean youtubeShort = "youtube.com".equals(host) && "youtu.be".equals(found);
            boolean oldTwitter = "x.com".equals(host) && "twitter.com".equals(found);
            if (!host.equals(found) && !youtubeShort && !oldTwitter) {
                throw new ApiException(400, label + " needs a handle or an https link.");
            }
            String path = uri.getRawPath() == null ? "" : uri.getRawPath();
            if (path.length() < 2) {
                throw new ApiException(400, label + " needs a handle or an https link.");
            }
            if (oldTwitter) {
                return "https://x.com" + path;
            }
            return "https://" + (uri.getHost() == null ? host : uri.getHost()) + path;
        }
        String handle = value.startsWith("@") ? value.substring(1) : value;
        if (!handle.matches("[A-Za-z0-9][A-Za-z0-9._-]{0,79}")) {
            throw new ApiException(400, label + " needs a handle or an https link.");
        }
        return "https://" + host + "/" + handlePrefix + handle;
    }

    private String picture(String imageUrl) {
        String value = blank(imageUrl);
        if (value == null) {
            return null;
        }
        boolean https = value.startsWith("https://") && !value.contains(" ");
        boolean uploaded = value.matches("/api/v1/road/media/[0-9a-fA-F-]{36}");
        if (!https && !uploaded) {
            throw new ApiException(400, "Upload a picture, or use an https address.");
        }
        if (uploaded && images.findById(value.substring(value.lastIndexOf('/') + 1)).isEmpty()) {
            throw new ApiException(400, "Upload the picture again.");
        }
        return value;
    }

    private static byte[] readPortrait(MultipartFile file) {
        try {
            return file.getBytes();
        } catch (IOException ex) {
            throw new ApiException(400, "That picture could not be read.");
        }
    }

    private static Detected detectPortrait(byte[] bytes) {
        if (bytes.length >= 8 && (bytes[0] & 0xFF) == 0x89 && bytes[1] == 0x50 && bytes[2] == 0x4E && bytes[3] == 0x47) {
            return new Detected("png", "image/png");
        }
        if (bytes.length >= 3 && (bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xD8 && (bytes[2] & 0xFF) == 0xFF) {
            return new Detected("jpg", "image/jpeg");
        }
        if (bytes.length >= 12 && bytes[0] == 'R' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == 'F'
                && bytes[8] == 'W' && bytes[9] == 'E' && bytes[10] == 'B' && bytes[11] == 'P') {
            return new Detected("webp", "image/webp");
        }
        return null;
    }

    public record Stored(byte[] bytes, String contentType) {
    }

    private record Detected(String extension, String contentType) {
    }

    private Voter newVoter(String email, RoadRequests.VoteRequest request) {
        Voter voter = new Voter();
        voter.setId(UUID.randomUUID().toString());
        voter.setEmail(email);
        voter.setConfirmToken(token());
        voter.setReferralCode(token().substring(0, 8));
        voter.setMarketingConsent(request.marketingConsent());
        voter.setCreatedAt(Instant.now());
        applyReferral(voter, request.referralCode());
        return voter;
    }

    private void applyReferral(Voter voter, String code) {
        if (!StringUtils.hasText(code) || code.equals(voter.getReferralCode())) {
            return;
        }
        voters.findByReferralCode(code.trim()).ifPresent(referrer -> {
            if (!referrer.getId().equals(voter.getId())) {
                voter.setReferredBy(referrer.getReferralCode());
            }
        });
    }

    private void sendConfirm(Voter voter) {
        if (!mailGateway.enabled()) {
            return;
        }
        String link = siteUrl() + "/vote/confirm?token=" + voter.getConfirmToken();
        mailGateway.send(voter.getEmail(), "Confirm your XFRORAVE vote", """
                XFRORAVE

                Confirm your email so this vote can be counted:
                %s

                Voting shows demand. It does not book an artist.
                Marketing mail is separate and stays off unless you opted in.
                """.formatted(link));
    }

    private java.util.Optional<VoteCampaign> current() {
        return campaigns.findAll().stream()
                .max(Comparator.comparingInt(this::visibilityRank).thenComparing(VoteCampaign::getUpdatedAt));
    }

    private int visibilityRank(VoteCampaign campaign) {
        return switch (campaign.getStatus()) {
            case VoteCampaign.PUBLISHED -> 5;
            case VoteCampaign.PAUSED -> 4;
            case VoteCampaign.CLOSED -> 3;
            case VoteCampaign.PREVIEW -> 2;
            default -> 1;
        };
    }

    private boolean votingOpen(VoteCampaign campaign) {
        return campaign != null
                && !VoteCampaign.PAUSED.equals(campaign.getStatus())
                && !VoteCampaign.CLOSED.equals(campaign.getStatus());
    }

    private String placement(List<String> artistIds) {
        if (artistIds == null || artistIds.isEmpty()) {
            return "";
        }
        List<String> chosen = new ArrayList<>();
        for (String id : artistIds) {
            if (id == null) {
                continue;
            }
            String trimmed = id.trim();
            if (trimmed.length() == 36 && artists.existsById(trimmed) && !chosen.contains(trimmed)) {
                chosen.add(trimmed);
            }
        }
        return String.join(",", chosen);
    }

    private boolean placedOn(XrBot bot, String artistId) {
        if (bot.getArtistIds() == null || bot.getArtistIds().isBlank()) {
            return false;
        }
        for (String id : bot.getArtistIds().split(",")) {
            if (artistId.equals(id.trim())) {
                return true;
            }
        }
        return false;
    }

    private List<Map<String, Object>> proof(List<CommunityVote> counted, List<XrBot> social, String artistId) {
        List<Map<String, Object>> faces = new ArrayList<>();
        counted.stream()
                .sorted(Comparator.comparing(CommunityVote::getUpdatedAt).reversed())
                .limit(4)
                .forEach(vote -> {
                    Map<String, Object> face = new LinkedHashMap<>();
                    face.put("id", vote.getId());
                    faces.add(face);
                });
        for (XrBot person : social) {
            if (faces.size() >= 5 || !placedOn(person, artistId)) {
                continue;
            }
            Map<String, Object> face = new LinkedHashMap<>();
            face.put("id", person.getId());
            face.put("name", person.getName());
            face.put("imageUrl", person.getImageUrl());
            faces.add(face);
        }
        return faces;
    }

    private VoteCampaign requireOpen() {
        VoteCampaign campaign = current().orElseThrow(() -> new ApiException(409, "Voting is not open."));
        if (!votingOpen(campaign)) {
            throw new ApiException(409, "Voting is not open.");
        }
        return campaign;
    }

    private VoteCampaign requireRanked() {
        VoteCampaign campaign = current().filter(this::rankingsVisible)
                .orElseThrow(() -> new ApiException(404, "The leaderboard is not public yet."));
        return campaign;
    }

    private boolean rankingsVisible(VoteCampaign campaign) {
        return VoteCampaign.PUBLISHED.equals(campaign.getStatus())
                || VoteCampaign.PAUSED.equals(campaign.getStatus())
                || VoteCampaign.CLOSED.equals(campaign.getStatus());
    }

    private VoteCampaign resolveCampaign(String campaignId) {
        if (StringUtils.hasText(campaignId)) {
            return campaigns.findById(campaignId).orElseThrow(() -> new ApiException(404, "Campaign not found."));
        }
        return current().orElseThrow(() -> new ApiException(404, "Create a campaign first."));
    }

    private String uniqueSlug(String campaignId, String name) {
        String base = slug(name);
        String next = base;
        int suffix = 2;
        while (artists.existsByCampaignIdAndSlug(campaignId, next)) {
            next = base + "-" + suffix;
            suffix++;
        }
        return next;
    }

    private String uniqueProductSlug(String name) {
        String base = slug(name);
        String next = base;
        int suffix = 2;
        while (products.findBySlug(next).isPresent()) {
            next = base + "-" + suffix;
            suffix++;
        }
        return next;
    }

    private String slug(String value) {
        String slug = value.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("^-|-$", "");
        if (slug.isBlank()) {
            throw new ApiException(400, "A name is required.");
        }
        return slug.length() > 80 ? slug.substring(0, 80) : slug;
    }

    private String siteUrl() {
        return properties.publicSiteUrl().replaceAll("/$", "");
    }

    private String blank(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private String token() {
        byte[] bytes = new byte[16];
        RANDOM.nextBytes(bytes);
        return HexFormat.of().formatHex(bytes);
    }

    private void metric(StringBuilder csv, String section, String label, Object value) {
        csv.append(section).append(',').append(escape(label)).append(',').append(escape(value == null ? "" : String.valueOf(value))).append('\n');
    }

    private void writeMap(StringBuilder csv, String section, Object raw) {
        if (!(raw instanceof Map<?, ?> map)) {
            return;
        }
        map.forEach((key, value) -> metric(csv, section, String.valueOf(key), value));
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> castList(Object raw) {
        if (raw instanceof List<?> list) {
            return (List<Map<String, Object>>) list;
        }
        return List.of();
    }

    private String escape(String value) {
        String cleaned = value.replace("\"", "\"\"");
        if (cleaned.contains(",") || cleaned.contains("\"") || cleaned.contains("\n")) {
            return "\"" + cleaned + "\"";
        }
        return cleaned;
    }
}
