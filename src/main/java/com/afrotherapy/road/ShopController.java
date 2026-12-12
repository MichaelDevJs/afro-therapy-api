package com.afrotherapy.road;

import com.afrotherapy.common.ApiException;
import com.afrotherapy.common.ApiResponse;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/shop")
public class ShopController {

    private final RoadService roadService;
    private final StripeCheckout stripe;
    private final ObjectMapper objectMapper;

    public ShopController(RoadService roadService, StripeCheckout stripe, ObjectMapper objectMapper) {
        this.roadService = roadService;
        this.stripe = stripe;
        this.objectMapper = objectMapper;
    }

    @GetMapping("/products")
    public ApiResponse<Object> products() {
        return ApiResponse.ok(roadService.publicProducts(), "OK");
    }

    @PostMapping("/checkout")
    public ResponseEntity<ApiResponse<Map<String, String>>> checkout(@Valid @RequestBody RoadRequests.CheckoutRequest request) {
        ApiResponse<Map<String, String>> body = roadService.checkout(request);
        return ResponseEntity.status(body.code()).body(body);
    }

    @GetMapping("/orders")
    public ApiResponse<Map<String, Object>> order(@RequestParam String token, @RequestParam(required = false) String sessionId) {
        return ApiResponse.ok(roadService.orderStatus(token, sessionId), "OK");
    }

    @PostMapping("/stripe/webhook")
    public ResponseEntity<Void> webhook(HttpServletRequest request) throws java.io.IOException {
        String payload = new String(request.getInputStream().readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        if (!stripe.validSignature(payload, request.getHeader("Stripe-Signature"))) {
            throw new ApiException(400, "Payment notification was not accepted.");
        }
        JsonNode event = objectMapper.readTree(payload);
        if ("checkout.session.completed".equals(event.path("type").asText())) {
            JsonNode session = event.path("data").path("object");
            String orderId = session.path("metadata").path("orderId").asText("");
            String paymentIntent = session.path("payment_intent").isObject()
                    ? session.path("payment_intent").path("id").asText("")
                    : session.path("payment_intent").asText("");
            roadService.completeFromWebhook(orderId, paymentIntent, session.path("payment_status").asText());
        }
        return ResponseEntity.ok().build();
    }
}
