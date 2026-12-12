package com.afrotherapy.road;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "shop_orders")
public class ShopOrder {

    public static final String PENDING = "PENDING_PAYMENT";
    public static final String PAID = "PAID";
    public static final String REFUNDED = "REFUNDED";
    public static final String CANCELLED = "CANCELLED";

    @Id
    @Column(length = 36)
    private String id;

    @Column(nullable = false, unique = true, length = 64)
    private String publicToken;

    @Column(nullable = false, length = 254)
    private String email;

    @Column(nullable = false, length = 24)
    private String status;

    @Column(nullable = false, length = 120)
    private String shipName;

    @Column(nullable = false, length = 160)
    private String line1;

    @Column(nullable = false, length = 80)
    private String city;

    @Column(nullable = false, length = 20)
    private String postalCode;

    @Column(nullable = false, length = 80)
    private String country;

    @Column(nullable = false)
    private int totalCents;

    @Column(nullable = false)
    private int refundedCents;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(length = 16)
    private String provider;

    @Column(length = 120)
    private String providerSessionId;

    @Column(length = 120)
    private String providerPaymentId;

    @Column(nullable = false)
    private boolean merchandiseOnly;

    @Column(nullable = false)
    private Instant createdAt;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "shop_order_lines", joinColumns = @JoinColumn(name = "order_id"))
    private List<ShopOrderLine> lines = new ArrayList<>();

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getPublicToken() {
        return publicToken;
    }

    public void setPublicToken(String publicToken) {
        this.publicToken = publicToken;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getShipName() {
        return shipName;
    }

    public void setShipName(String shipName) {
        this.shipName = shipName;
    }

    public String getLine1() {
        return line1;
    }

    public void setLine1(String line1) {
        this.line1 = line1;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public String getPostalCode() {
        return postalCode;
    }

    public void setPostalCode(String postalCode) {
        this.postalCode = postalCode;
    }

    public String getCountry() {
        return country;
    }

    public void setCountry(String country) {
        this.country = country;
    }

    public int getTotalCents() {
        return totalCents;
    }

    public void setTotalCents(int totalCents) {
        this.totalCents = totalCents;
    }

    public int getRefundedCents() {
        return refundedCents;
    }

    public void setRefundedCents(int refundedCents) {
        this.refundedCents = refundedCents;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public String getProvider() {
        return provider;
    }

    public void setProvider(String provider) {
        this.provider = provider;
    }

    public String getProviderSessionId() {
        return providerSessionId;
    }

    public void setProviderSessionId(String providerSessionId) {
        this.providerSessionId = providerSessionId;
    }

    public String getProviderPaymentId() {
        return providerPaymentId;
    }

    public void setProviderPaymentId(String providerPaymentId) {
        this.providerPaymentId = providerPaymentId;
    }

    public boolean isMerchandiseOnly() {
        return merchandiseOnly;
    }

    public void setMerchandiseOnly(boolean merchandiseOnly) {
        this.merchandiseOnly = merchandiseOnly;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public List<ShopOrderLine> getLines() {
        return lines;
    }

    public void setLines(List<ShopOrderLine> lines) {
        this.lines = lines;
    }

    @Embeddable
    public static class ShopOrderLine {

        @Column(nullable = false, length = 36)
        private String productId;

        @Column(nullable = false, length = 160)
        private String productName;

        @Column(nullable = false)
        private int quantity;

        @Column(nullable = false)
        private int unitCents;

        @Column(length = 400)
        private String wristbandCodes;

        @Column(nullable = false)
        private boolean stockHeld;

        public String getProductId() {
            return productId;
        }

        public void setProductId(String productId) {
            this.productId = productId;
        }

        public String getProductName() {
            return productName;
        }

        public void setProductName(String productName) {
            this.productName = productName;
        }

        public int getQuantity() {
            return quantity;
        }

        public void setQuantity(int quantity) {
            this.quantity = quantity;
        }

        public int getUnitCents() {
            return unitCents;
        }

        public void setUnitCents(int unitCents) {
            this.unitCents = unitCents;
        }

        public String getWristbandCodes() {
            return wristbandCodes;
        }

        public void setWristbandCodes(String wristbandCodes) {
            this.wristbandCodes = wristbandCodes;
        }

        public boolean isStockHeld() {
            return stockHeld;
        }

        public void setStockHeld(boolean stockHeld) {
            this.stockHeld = stockHeld;
        }
    }
}
