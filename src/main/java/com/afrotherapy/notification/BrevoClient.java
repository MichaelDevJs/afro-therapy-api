package com.afrotherapy.notification;

import com.afrotherapy.common.ApiException;
import com.afrotherapy.config.AfroTherapyProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

@Component
public class BrevoClient {

    private static final Logger log = LoggerFactory.getLogger(BrevoClient.class);

    private final AfroTherapyProperties properties;
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(8))
            .build();

    public BrevoClient(AfroTherapyProperties properties) {
        this.properties = properties;
    }

    public boolean enabled() {
        AfroTherapyProperties.Brevo brevo = properties.brevo();
        return brevo.enabled()
                && StringUtils.hasText(brevo.apiKey())
                && brevo.listId() != null
                && brevo.templateId() != null;
    }

    public void addConfirmedContact(String email, String firstName, String city, String country) {
        String attributes = attributes(firstName, city, country);
        String body = """
                {"email":"%s","attributes":%s,"listIds":[%d],"updateEnabled":true}
                """.formatted(json(email), attributes, properties.brevo().listId());
        post("/v3/contacts", body);
    }

    public void requestDoubleOptIn(String email, String firstName, String city, String country) {
        String attributes = attributes(firstName, city, country);
        String body = """
                {"email":"%s","attributes":%s,"includeListIds":[%d],"templateId":%d,"redirectionUrl":"%s"}
                """.formatted(
                json(email),
                attributes,
                properties.brevo().listId(),
                properties.brevo().templateId(),
                json(properties.brevo().redirectionUrl())
        );
        post("/v3/contacts/doubleOptinConfirmation", body);
    }

    public void removeFromList(String email) {
        String encoded = java.net.URLEncoder.encode(email, java.nio.charset.StandardCharsets.UTF_8);
        String body = """
                {"unlinkListIds":[%d]}
                """.formatted(properties.brevo().listId());
        send("PUT", "/v3/contacts/" + encoded, body);
    }

    private String attributes(String firstName, String city, String country) {
        String firstNameField = StringUtils.hasText(firstName)
                ? ",\"FIRSTNAME\":\"" + json(firstName) + "\""
                : "";
        return """
                {"CITY":"%s","COUNTRY":"%s"%s}
                """.formatted(json(city), json(country), firstNameField).trim();
    }

    private void post(String path, String body) {
        send("POST", path, body);
    }

    private void send(String method, String path, String body) {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("https://api.brevo.com" + path))
                    .timeout(Duration.ofSeconds(12))
                    .header("accept", "application/json")
                    .header("content-type", "application/json")
                    .header("api-key", properties.brevo().apiKey())
                    .method(method, HttpRequest.BodyPublishers.ofString(body))
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 300) {
                log.warn("Brevo request failed with status {}", response.statusCode());
                throw new ApiException(502, "The email provider could not accept this request.");
            }
        } catch (ApiException ex) {
            throw ex;
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new ApiException(502, "The email provider could not accept this request.");
        } catch (Exception ex) {
            log.warn("Brevo request failed");
            throw new ApiException(502, "The email provider could not accept this request.");
        }
    }

    private String json(String value) {
        if (value == null) {
            return "";
        }
        return value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", " ")
                .replace("\r", " ");
    }
}
