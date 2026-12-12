package com.afrotherapy.road;

import com.afrotherapy.common.ApiException;
import com.afrotherapy.config.AfroTherapyProperties;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.HexFormat;

@Component
public class StripeCheckout {

    private final AfroTherapyProperties properties;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();

    public StripeCheckout(AfroTherapyProperties properties, ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    public boolean enabled() {
        return StringUtils.hasText(properties.stripe().secretKey());
    }

    public Session createSession(ShopOrder order, String successUrl, String cancelUrl) {
        StringBuilder body = new StringBuilder();
        body.append("mode=payment");
        body.append("&success_url=").append(enc(successUrl).replace("%7BCHECKOUT_SESSION_ID%7D", "{CHECKOUT_SESSION_ID}"));
        body.append("&cancel_url=").append(enc(cancelUrl));
        body.append("&customer_email=").append(enc(order.getEmail()));
        body.append("&client_reference_id=").append(enc(order.getId()));
        body.append("&metadata[orderId]=").append(enc(order.getId()));
        int index = 0;
        for (ShopOrder.ShopOrderLine line : order.getLines()) {
            String prefix = "line_items[" + index + "]";
            body.append("&").append(prefix).append("[quantity]=").append(line.getQuantity());
            body.append("&").append(prefix).append("[price_data][currency]=").append(enc(order.getCurrency().toLowerCase()));
            body.append("&").append(prefix).append("[price_data][unit_amount]=").append(line.getUnitCents());
            body.append("&").append(prefix).append("[price_data][product_data][name]=").append(enc(line.getProductName()));
            index++;
        }
        JsonNode json = post("/v1/checkout/sessions", body.toString());
        String url = text(json, "url");
        String id = text(json, "id");
        if (!StringUtils.hasText(url) || !StringUtils.hasText(id)) {
            throw new ApiException(502, "Hosted checkout did not return a payment page.");
        }
        return new Session(id, url, text(json.path("payment_intent"), "id").isBlank()
                ? text(json, "payment_intent")
                : text(json.path("payment_intent"), "id"), text(json, "payment_status"));
    }

    public Session retrieve(String sessionId) {
        JsonNode json = get("/v1/checkout/sessions/" + enc(sessionId));
        String paymentIntent = json.path("payment_intent").isObject()
                ? text(json.path("payment_intent"), "id")
                : text(json, "payment_intent");
        return new Session(text(json, "id"), text(json, "url"), paymentIntent, text(json, "payment_status"));
    }

    public String refund(String paymentIntent, int amountCents) {
        String body = "payment_intent=" + enc(paymentIntent) + "&amount=" + amountCents;
        JsonNode json = post("/v1/refunds", body);
        return text(json, "id");
    }

    public boolean validSignature(String payload, String header) {
        String secret = properties.stripe().webhookSecret();
        if (!StringUtils.hasText(secret) || !StringUtils.hasText(header)) {
            return false;
        }
        String timestamp = null;
        String signature = null;
        for (String part : header.split(",")) {
            String[] pair = part.split("=", 2);
            if (pair.length != 2) {
                continue;
            }
            if ("t".equals(pair[0])) {
                timestamp = pair[1];
            }
            if ("v1".equals(pair[0])) {
                signature = pair[1];
            }
        }
        if (timestamp == null || signature == null) {
            return false;
        }
        try {
            long sent = Long.parseLong(timestamp);
            long now = System.currentTimeMillis() / 1000L;
            if (Math.abs(now - sent) > 300) {
                return false;
            }
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            String expected = HexFormat.of().formatHex(mac.doFinal((timestamp + "." + payload).getBytes(StandardCharsets.UTF_8)));
            return MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8), signature.getBytes(StandardCharsets.UTF_8));
        } catch (Exception ex) {
            return false;
        }
    }

    private JsonNode post(String path, String body) {
        return send("POST", path, body);
    }

    private JsonNode get(String path) {
        return send("GET", path, null);
    }

    private JsonNode send(String method, String path, String body) {
        try {
            HttpRequest.Builder builder = HttpRequest.newBuilder()
                    .uri(URI.create("https://api.stripe.com" + path))
                    .timeout(Duration.ofSeconds(12))
                    .header("Authorization", "Bearer " + properties.stripe().secretKey());
            if (body == null) {
                builder.GET();
            } else {
                builder.header("Content-Type", "application/x-www-form-urlencoded").method(method, HttpRequest.BodyPublishers.ofString(body));
            }
            HttpResponse<String> response = httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 300) {
                throw new ApiException(502, "Hosted checkout could not accept this order.");
            }
            return objectMapper.readTree(response.body());
        } catch (ApiException ex) {
            throw ex;
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new ApiException(502, "Hosted checkout could not accept this order.");
        } catch (Exception ex) {
            throw new ApiException(502, "Hosted checkout could not accept this order.");
        }
    }

    private String enc(String value) {
        return URLEncoder.encode(value == null ? "" : value, StandardCharsets.UTF_8);
    }

    private String text(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value == null || value.isNull() ? "" : value.asText("");
    }

    public record Session(String id, String url, String paymentIntent, String paymentStatus) {
    }
}
