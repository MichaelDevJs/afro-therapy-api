package com.afrotherapy.brand;

import com.afrotherapy.common.ApiException;
import com.afrotherapy.common.ApiResponse;
import com.afrotherapy.config.AfroTherapyProperties;
import com.afrotherapy.notification.MailGateway;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

@Service
public class BrandService {

    private static final Logger log = LoggerFactory.getLogger(BrandService.class);

    private final BrandRepository brandRepository;
    private final BrandAssetRepository assetRepository;
    private final BrandFileStore fileStore;
    private final MailGateway mailGateway;
    private final AfroTherapyProperties properties;
    private final ObjectMapper objectMapper;

    public BrandService(
            BrandRepository brandRepository,
            BrandAssetRepository assetRepository,
            BrandFileStore fileStore,
            MailGateway mailGateway,
            AfroTherapyProperties properties,
            ObjectMapper objectMapper
    ) {
        this.brandRepository = brandRepository;
        this.assetRepository = assetRepository;
        this.fileStore = fileStore;
        this.mailGateway = mailGateway;
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public int count() {
        return (int) brandRepository.count();
    }

    @Transactional(readOnly = true)
    public List<BrandViews.PublicBrand> published() {
        List<Brand> brands = brandRepository.findByPublishedTrueOrderByBrandNameAsc();
        Map<String, List<BrandAsset>> assets = assetsFor(brands);
        return brands.stream()
                .map(brand -> BrandViews.PublicBrand.from(brand, assets.getOrDefault(brand.getId(), List.of())))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<BrandViews.AdminBrand> list(
            String category,
            String city,
            String country,
            String status,
            String eventId
    ) {
        List<Brand> brands = brandRepository.findAllByOrderByCreatedAtDesc().stream()
                .filter(brand -> matches(brand, category, city, country, status, eventId))
                .toList();
        Map<String, List<BrandAsset>> assets = assetsFor(brands);
        return brands.stream()
                .map(brand -> BrandViews.AdminBrand.from(brand, assets.getOrDefault(brand.getId(), List.of())))
                .toList();
    }

    @Transactional
    public ApiResponse<Void> apply(Map<String, String> fields, MultipartFile logo, List<MultipartFile> products) {
        if (StringUtils.hasText(fields.get("companySite"))) {
            return ApiResponse.accepted("Application received. We will reply by email. Selection does not make the business a paid sponsor.");
        }
        Prepared prepared = prepare(fields, true);
        if (logo == null || logo.isEmpty()) {
            prepared.errors().put("logo", "Add a brand logo.");
        }
        List<MultipartFile> photos = present(products);
        if (photos.isEmpty()) {
            prepared.errors().put("products", "Add at least one product photograph.");
        }
        if (!prepared.errors().isEmpty()) {
            throw new ApiException(400, "Check the brand form and try again.", prepared.errors());
        }

        Brand brand = newBrand(prepared.draft(), "APPLICATION", "PENDING_REVIEW", false);
        brandRepository.save(brand);
        storeNewFiles(brand, logo, photos);
        log.info("Brand application stored id={}", brand.getId());
        return notify(brand);
    }

    @Transactional
    public BrandViews.AdminBrand create(BrandWriteRequest request, MultipartFile logo, List<MultipartFile> products) {
        Prepared prepared = prepare(request, false);
        if (!prepared.errors().isEmpty()) {
            throw new ApiException(400, "Check the brand form and try again.", prepared.errors());
        }
        Brand brand = newBrand(prepared.draft(), "MANUAL", prepared.draft().status(), prepared.draft().published());
        brandRepository.save(brand);
        storeNewFiles(brand, logo, present(products));
        log.info("Brand added manually id={}", brand.getId());
        return adminView(brand);
    }

    @Transactional
    public BrandViews.AdminBrand update(String id, BrandWriteRequest request) {
        Brand brand = require(id);
        Prepared prepared = prepare(request, false);
        if (!prepared.errors().isEmpty()) {
            throw new ApiException(400, "Check the brand form and try again.", prepared.errors());
        }
        applyDraft(brand, prepared.draft(), brand.getSource(), prepared.draft().status(), prepared.draft().published());
        brand.setUpdatedAt(Instant.now());
        brandRepository.save(brand);
        return adminView(brand);
    }

    @Transactional
    public BrandViews.AdminBrand addAssets(String id, MultipartFile logo, List<MultipartFile> products) {
        Brand brand = require(id);
        List<MultipartFile> photos = present(products);
        if ((logo == null || logo.isEmpty()) && photos.isEmpty()) {
            throw new ApiException(400, "Choose a logo or product photographs.");
        }
        storeNewFiles(brand, logo, photos);
        brand.setUpdatedAt(Instant.now());
        brandRepository.save(brand);
        return adminView(brand);
    }

    @Transactional
    public BrandViews.AdminBrand deleteAsset(String brandId, String assetId) {
        Brand brand = require(brandId);
        BrandAsset asset = assetRepository.findByIdAndBrand_Id(assetId, brandId)
                .orElseThrow(() -> new ApiException(404, "That image could not be found."));
        fileStore.delete(brandId, asset.getStorageName());
        assetRepository.delete(asset);
        brand.setUpdatedAt(Instant.now());
        brandRepository.save(brand);
        return adminView(brand);
    }

    @Transactional(readOnly = true)
    public StoredFile publicFile(String brandId, String assetId) {
        Brand brand = brandRepository.findById(brandId)
                .filter(Brand::isPublished)
                .orElseThrow(() -> new ApiException(404, "That image could not be found."));
        return readFile(brand, assetId, true);
    }

    @Transactional(readOnly = true)
    public StoredFile adminFile(String brandId, String assetId) {
        Brand brand = require(brandId);
        return readFile(brand, assetId, false);
    }

    @Transactional(readOnly = true)
    public byte[] export(String eventId) {
        String eventFilter = StringUtils.hasText(eventId) ? eventId.trim() : null;
        List<Brand> brands = brandRepository.findAllByOrderByCreatedAtDesc().stream()
                .filter(brand -> BrandRules.publishable(brand.getStatus()))
                .filter(brand -> eventFilter == null || brand.getEventIds().contains(eventFilter))
                .toList();
        if (brands.isEmpty()) {
            throw new ApiException(404, "No approved brands to export for that filter.");
        }
        Map<String, List<BrandAsset>> assets = assetsFor(brands);
        try {
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            List<Map<String, Object>> manifestBrands = new ArrayList<>();
            try (ZipOutputStream zip = new ZipOutputStream(buffer, StandardCharsets.UTF_8)) {
                for (Brand brand : brands) {
                    String folder = folderName(brand);
                    List<Map<String, String>> files = new ArrayList<>();
                    for (BrandAsset asset : assets.getOrDefault(brand.getId(), List.of())) {
                        String entryName = folder + "/" + asset.getStorageName();
                        zip.putNextEntry(new ZipEntry(entryName));
                        zip.write(fileStore.read(brand.getId(), asset.getStorageName()));
                        zip.closeEntry();
                        files.add(Map.of(
                                "kind", asset.getKind(),
                                "file", entryName,
                                "originalFilename", asset.getOriginalFilename()
                        ));
                    }
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("id", brand.getId());
                    row.put("brandName", brand.getBrandName());
                    row.put("status", brand.getStatus());
                    row.put("participationType", brand.getParticipationType());
                    row.put("city", brand.getCity());
                    row.put("country", brand.getCountry());
                    row.put("exhibitionSpot", brand.getExhibitionSpot());
                    row.put("eventIds", List.copyOf(brand.getEventIds()));
                    row.put("paidSponsor", false);
                    row.put("files", files);
                    manifestBrands.add(row);
                }
                Map<String, Object> manifest = new LinkedHashMap<>();
                manifest.put("programme", "Black Business Therapy");
                manifest.put("paidSponsor", false);
                manifest.put("note", "Recognition assets for festival screens. None of these brands are classified as paid sponsors.");
                manifest.put("brands", manifestBrands);
                zip.putNextEntry(new ZipEntry("manifest.json"));
                zip.write(objectMapper.writerWithDefaultPrettyPrinter().writeValueAsBytes(manifest));
                zip.closeEntry();
            }
            return buffer.toByteArray();
        } catch (IOException ex) {
            throw new ApiException(500, "The screen export could not be prepared.");
        }
    }

    private StoredFile readFile(Brand brand, String assetId, boolean published) {
        BrandAsset asset = assetRepository.findByIdAndBrand_Id(assetId, brand.getId())
                .orElseThrow(() -> new ApiException(404, "That image could not be found."));
        return new StoredFile(
                fileStore.read(brand.getId(), asset.getStorageName()),
                asset.getContentType(),
                published
        );
    }

    private BrandViews.AdminBrand adminView(Brand brand) {
        return BrandViews.AdminBrand.from(brand, assetRepository.findByBrand_IdOrderByCreatedAtAsc(brand.getId()));
    }

    private void storeNewFiles(Brand brand, MultipartFile logo, List<MultipartFile> photos) {
        ImageUpload logoFile = logo == null || logo.isEmpty() ? null : inspect(logo);
        List<ImageUpload> photoFiles = photos.stream().map(this::inspect).toList();
        long productCount = assetRepository.countByBrand_IdAndKind(brand.getId(), "PRODUCT");
        if (productCount + photoFiles.size() > BrandRules.MAX_PRODUCTS) {
            throw new ApiException(400, "A brand can have up to " + BrandRules.MAX_PRODUCTS + " product photographs.");
        }
        if (logoFile != null) {
            List<BrandAsset> existing = assetRepository.findByBrand_IdOrderByCreatedAtAsc(brand.getId()).stream()
                    .filter(asset -> "LOGO".equals(asset.getKind()))
                    .toList();
            for (BrandAsset previous : existing) {
                fileStore.delete(brand.getId(), previous.getStorageName());
                assetRepository.delete(previous);
            }
            saveAsset(brand, "LOGO", logoFile);
        }
        for (ImageUpload photo : photoFiles) {
            saveAsset(brand, "PRODUCT", photo);
        }
    }

    private void saveAsset(Brand brand, String kind, ImageUpload file) {
        String assetId = UUID.randomUUID().toString();
        String storageName = assetId + "." + file.extension();
        fileStore.write(brand.getId(), storageName, file.bytes());
        BrandAsset asset = new BrandAsset();
        asset.setId(assetId);
        asset.setBrand(brand);
        asset.setKind(kind);
        asset.setOriginalFilename(file.filename());
        asset.setContentType(contentType(file.extension()));
        asset.setStorageName(storageName);
        asset.setByteSize(file.bytes().length);
        asset.setCreatedAt(Instant.now());
        try {
            assetRepository.save(asset);
        } catch (RuntimeException ex) {
            fileStore.delete(brand.getId(), storageName);
            throw ex;
        }
    }

    private ImageUpload inspect(MultipartFile file) {
        byte[] bytes = readBytes(file);
        if (bytes.length > BrandRules.MAX_BYTES) {
            throw new ApiException(400, "Each image must be 5 MB or smaller.");
        }
        String extension = extensionFor(bytes);
        if (extension == null) {
            throw new ApiException(400, "Use a PNG, JPEG or WebP image.");
        }
        return new ImageUpload(bytes, extension, cleanFilename(file.getOriginalFilename()));
    }

    private Brand newBrand(Draft draft, String source, String status, boolean published) {
        Brand brand = new Brand();
        brand.setId(UUID.randomUUID().toString());
        Instant now = Instant.now();
        brand.setCreatedAt(now);
        brand.setPrivacyAcceptedAt(now);
        applyDraft(brand, draft, source, status, published);
        brand.setUpdatedAt(now);
        return brand;
    }

    private void applyDraft(Brand brand, Draft draft, String source, String status, boolean published) {
        if (published && !BrandRules.publishable(status)) {
            throw new ApiException(400, "Publish a brand after it is selected for a showcase, a screen, or a commercial partnership.");
        }
        if (published && (!draft.blackOwnedDeclared() || !draft.displayPermission())) {
            throw new ApiException(400, "Publishing needs the Black-owned declaration and permission to display the materials.");
        }
        brand.setBrandName(draft.brandName());
        brand.setFounderName(draft.founderName());
        brand.setEmail(draft.email());
        brand.setCity(draft.city());
        brand.setCountry(draft.country());
        brand.setCategory(draft.category());
        brand.setWebsiteUrl(draft.websiteUrl());
        brand.setInstagramUrl(draft.instagramUrl());
        brand.setTiktokUrl(draft.tiktokUrl());
        brand.setDescription(draft.description());
        brand.setParticipationType(draft.participationType());
        brand.setAttendance(draft.attendance());
        brand.setBlackOwnedDeclared(draft.blackOwnedDeclared());
        brand.setDisplayPermission(draft.displayPermission());
        brand.setStatus(status);
        brand.setPublished(published && BrandRules.publishable(status));
        brand.setSource(source);
        brand.setExhibitionSpot(draft.exhibitionSpot());
        brand.replaceEventIds(draft.eventIds());
    }

    private ApiResponse<Void> notify(Brand brand) {
        String inbox = properties.emails().partnerships();
        String saved = "Your brand application is saved. Selection does not make the business a paid sponsor.";
        if (!mailGateway.enabled()) {
            return ApiResponse.accepted(saved + " Email delivery is not configured yet, so write to " + inbox + " if you need a reply soon.");
        }
        String text = """
                Black Business Therapy application
                This is a brand recognition application. It is not a paid sponsorship.

                Brand: %s
                Founder: %s
                Email: %s
                City: %s
                Country: %s
                Category: %s
                Participation: %s
                Can attend: %s
                Website: %s
                Instagram: %s
                TikTok: %s

                %s
                """.formatted(
                brand.getBrandName(),
                brand.getFounderName(),
                brand.getEmail(),
                brand.getCity(),
                brand.getCountry(),
                brand.getCategory(),
                brand.getParticipationType(),
                brand.getAttendance(),
                display(brand.getWebsiteUrl()),
                display(brand.getInstagramUrl()),
                display(brand.getTiktokUrl()),
                brand.getDescription()
        );
        mailGateway.send(inbox, "[XFRORAVE] Black-owned brand application", text);
        return ApiResponse.ok(null, "Application received. We will reply by email. Selection does not make the business a paid sponsor.");
    }

    private Prepared prepare(Map<String, String> fields, boolean application) {
        return prepare(
                fields.get("brandName"),
                fields.get("founderName"),
                fields.get("email"),
                fields.get("city"),
                fields.get("country"),
                fields.get("category"),
                fields.get("websiteUrl"),
                fields.get("instagramUrl"),
                fields.get("tiktokUrl"),
                fields.get("description"),
                fields.get("participationType"),
                fields.get("attendance"),
                truthy(fields.get("blackOwnedDeclared")),
                truthy(fields.get("displayPermission")),
                truthy(fields.get("privacyAccepted")),
                application ? "PENDING_REVIEW" : fields.get("status"),
                application ? false : truthy(fields.get("published")),
                fields.get("exhibitionSpot"),
                splitIds(fields.get("eventIds")),
                application
        );
    }

    private Prepared prepare(BrandWriteRequest request, boolean application) {
        return prepare(
                request.brandName(),
                request.founderName(),
                request.email(),
                request.city(),
                request.country(),
                request.category(),
                request.websiteUrl(),
                request.instagramUrl(),
                request.tiktokUrl(),
                request.description(),
                request.participationType(),
                request.attendance(),
                Boolean.TRUE.equals(request.blackOwnedDeclared()),
                Boolean.TRUE.equals(request.displayPermission()),
                Boolean.TRUE.equals(request.privacyAccepted()),
                application ? "PENDING_REVIEW" : request.status(),
                !application && Boolean.TRUE.equals(request.published()),
                request.exhibitionSpot(),
                request.eventIds() == null ? List.of() : request.eventIds(),
                application
        );
    }

    private Prepared prepare(
            String brandName,
            String founderName,
            String email,
            String city,
            String country,
            String category,
            String websiteUrl,
            String instagramUrl,
            String tiktokUrl,
            String description,
            String participationType,
            String attendance,
            boolean blackOwnedDeclared,
            boolean displayPermission,
            boolean privacyAccepted,
            String status,
            boolean published,
            String exhibitionSpot,
            Collection<String> eventIds,
            boolean application
    ) {
        Map<String, String> errors = new LinkedHashMap<>();
        String name = required(brandName, 2, 120, "brandName", "Enter the brand name.", errors);
        String founder = required(founderName, 2, 120, "founderName", "Enter the founder name.", errors);
        String mail = required(email, 3, 254, "email", "Enter a business email.", errors);
        if (mail != null) {
            mail = mail.toLowerCase(Locale.ROOT);
            if (!mail.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
                errors.put("email", "Enter a valid business email.");
            }
        }
        String cityValue = required(city, 2, 80, "city", "Enter a city.", errors);
        String countryValue = required(country, 2, 80, "country", "Enter a country.", errors);
        String categoryValue = token(category, BrandRules.CATEGORIES, "category", "Choose a category.", errors);
        String participation = token(participationType, BrandRules.PARTICIPATION, "participationType", "Choose a participation type.", errors);
        String attendanceValue = token(attendance, BrandRules.ATTENDANCE, "attendance", "Say whether the brand can attend.", errors);
        String statusValue = token(status, BrandRules.STATUSES, "status", "Choose a status.", errors);
        String descriptionValue = required(description, 20, 2000, "description", "Describe the brand in at least a sentence.", errors);
        String site = cleanUrl(websiteUrl, "websiteUrl", errors);
        String instagram = cleanUrl(instagramUrl, "instagramUrl", errors);
        String tiktok = cleanUrl(tiktokUrl, "tiktokUrl", errors);
        String spot = blankToNull(exhibitionSpot);
        if (spot != null && spot.length() > 80) {
            errors.put("exhibitionSpot", "Use 80 characters or fewer.");
        }
        Set<String> events = new LinkedHashSet<>();
        if (eventIds != null) {
            for (String eventId : eventIds) {
                if (!StringUtils.hasText(eventId)) {
                    continue;
                }
                String trimmed = eventId.trim();
                if (trimmed.length() > 80 || !trimmed.matches("[A-Za-z0-9][A-Za-z0-9-]{0,79}")) {
                    errors.put("eventIds", "Choose a festival edition from the list.");
                } else {
                    events.add(trimmed);
                }
            }
        }
        if (events.size() > 20) {
            errors.put("eventIds", "Choose 20 editions or fewer.");
        }
        if (!blackOwnedDeclared) {
            errors.put("blackOwnedDeclared", "The business must declare that it is Black-owned.");
        }
        if (!displayPermission) {
            errors.put("displayPermission", "Permission to display the materials is required.");
        }
        if (!privacyAccepted) {
            errors.put("privacyAccepted", "Acknowledge the privacy notice.");
        }
        if (application) {
            statusValue = "PENDING_REVIEW";
            published = false;
        }
        Draft draft = new Draft(
                name,
                founder,
                mail,
                cityValue,
                countryValue,
                categoryValue,
                site,
                instagram,
                tiktok,
                descriptionValue,
                participation,
                attendanceValue,
                blackOwnedDeclared,
                displayPermission,
                statusValue,
                published,
                spot,
                events
        );
        return new Prepared(draft, errors);
    }

    private Map<String, List<BrandAsset>> assetsFor(List<Brand> brands) {
        if (brands.isEmpty()) {
            return Map.of();
        }
        List<String> ids = brands.stream().map(Brand::getId).toList();
        Map<String, List<BrandAsset>> grouped = new LinkedHashMap<>();
        for (BrandAsset asset : assetRepository.findByBrand_IdIn(ids)) {
            grouped.computeIfAbsent(asset.getBrand().getId(), ignored -> new ArrayList<>()).add(asset);
        }
        return grouped;
    }

    private boolean matches(Brand brand, String category, String city, String country, String status, String eventId) {
        if (StringUtils.hasText(category) && !category.trim().equals(brand.getCategory())) {
            return false;
        }
        if (StringUtils.hasText(status) && !status.trim().equals(brand.getStatus())) {
            return false;
        }
        if (!contains(brand.getCity(), city) || !contains(brand.getCountry(), country)) {
            return false;
        }
        return !StringUtils.hasText(eventId) || brand.getEventIds().contains(eventId.trim());
    }

    private boolean contains(String value, String expected) {
        if (!StringUtils.hasText(expected)) {
            return true;
        }
        return value != null && value.toLowerCase(Locale.ROOT).contains(expected.trim().toLowerCase(Locale.ROOT));
    }

    private Brand require(String id) {
        return brandRepository.findById(id).orElseThrow(() -> new ApiException(404, "That brand could not be found."));
    }

    private List<MultipartFile> present(List<MultipartFile> files) {
        if (files == null) {
            return List.of();
        }
        return files.stream().filter(file -> file != null && !file.isEmpty()).toList();
    }

    private byte[] readBytes(MultipartFile file) {
        try {
            return file.getBytes();
        } catch (IOException ex) {
            throw new ApiException(400, "That image could not be read.");
        }
    }

    private String extensionFor(byte[] bytes) {
        if (bytes.length >= 8
                && (bytes[0] & 0xFF) == 0x89
                && bytes[1] == 0x50
                && bytes[2] == 0x4E
                && bytes[3] == 0x47) {
            return "png";
        }
        if (bytes.length >= 3 && (bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xD8 && (bytes[2] & 0xFF) == 0xFF) {
            return "jpg";
        }
        if (bytes.length >= 12
                && bytes[0] == 'R' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == 'F'
                && bytes[8] == 'W' && bytes[9] == 'E' && bytes[10] == 'B' && bytes[11] == 'P') {
            return "webp";
        }
        return null;
    }

    private String contentType(String extension) {
        return switch (extension) {
            case "png" -> "image/png";
            case "webp" -> "image/webp";
            default -> "image/jpeg";
        };
    }

    private String cleanFilename(String original) {
        String name = original == null ? "image" : original.replace('\\', '/');
        int slash = name.lastIndexOf('/');
        if (slash >= 0) {
            name = name.substring(slash + 1);
        }
        name = name.replaceAll("[^A-Za-z0-9._-]", "");
        if (!StringUtils.hasText(name)) {
            return "image";
        }
        return name.length() > 160 ? name.substring(0, 160) : name;
    }

    private String folderName(Brand brand) {
        String normalized = Normalizer.normalize(brand.getBrandName(), Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        String slug = normalized.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("^-|-$", "");
        if (slug.isBlank()) {
            slug = "brand";
        }
        return slug + "-" + brand.getId().substring(0, 8);
    }

    private String required(String value, int min, int max, String field, String message, Map<String, String> errors) {
        String trimmed = value == null ? "" : value.trim();
        if (trimmed.length() < min || trimmed.length() > max) {
            errors.put(field, message);
            return null;
        }
        return trimmed;
    }

    private String token(String value, Set<String> allowed, String field, String message, Map<String, String> errors) {
        String trimmed = value == null ? "" : value.trim().toUpperCase(Locale.ROOT);
        if (!allowed.contains(trimmed)) {
            errors.put(field, message);
            return null;
        }
        return trimmed;
    }

    private String cleanUrl(String value, String field, Map<String, String> errors) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.length() > 300 || !trimmed.matches("(?i)https?://\\S+")) {
            errors.put(field, "Use a full http or https link.");
            return null;
        }
        return trimmed;
    }

    private List<String> splitIds(String value) {
        if (!StringUtils.hasText(value)) {
            return List.of();
        }
        List<String> ids = new ArrayList<>();
        for (String part : value.split(",")) {
            ids.add(part);
        }
        return ids;
    }

    private boolean truthy(String value) {
        return "true".equalsIgnoreCase(value) || "on".equalsIgnoreCase(value) || "yes".equalsIgnoreCase(value);
    }

    private String blankToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private String display(String value) {
        return value == null ? "—" : value;
    }

    public record StoredFile(byte[] bytes, String contentType, boolean published) {
    }

    private record Draft(
            String brandName,
            String founderName,
            String email,
            String city,
            String country,
            String category,
            String websiteUrl,
            String instagramUrl,
            String tiktokUrl,
            String description,
            String participationType,
            String attendance,
            boolean blackOwnedDeclared,
            boolean displayPermission,
            String status,
            boolean published,
            String exhibitionSpot,
            Set<String> eventIds
    ) {
    }

    private record Prepared(Draft draft, Map<String, String> errors) {
    }

    private record ImageUpload(byte[] bytes, String extension, String filename) {
    }
}
