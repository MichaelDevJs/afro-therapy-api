package com.afrotherapy.road;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "wristband_products")
public class WristbandProduct {

    @Id
    @Column(length = 36)
    private String id;

    @Column(nullable = false, unique = true, length = 80)
    private String slug;

    @Column(nullable = false, length = 160)
    private String name;

    @Column(length = 48)
    private String communityId;

    @Column(length = 1000)
    private String description;

    @Column(length = 300)
    private String photoUrl;

    @Column(nullable = false)
    private int priceCents;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(nullable = false)
    private int stock;

    @Column(nullable = false)
    private boolean preorderEnabled;

    @Column(nullable = false)
    private boolean active;

    @Column(nullable = false)
    private boolean identifierRequired;

    @Column(length = 40)
    private String collection;

    @Column(length = 2)
    private String countryCode;

    @Column(length = 200)
    private String colours;

    @Column(length = 120)
    private String sizes;

    private Integer compareAtCents;

    private Integer manufacturingCostCents;

    private Integer landedCostCents;

    @Column(length = 64)
    private String sku;

    private Integer reservedQuantity;

    private Integer soldQuantity;

    @Column(length = 120)
    private String supplier;

    @Column(length = 80)
    private String supplierSku;

    @Column(length = 80)
    private String nfcChipType;

    private Boolean featured;

    private Boolean limitedEdition;

    @Column(length = 16)
    private String publication;

    private Integer displayOrder;

    @Column(length = 24)
    private String availability;

    @Column(length = 300)
    private String frontImageUrl;

    @Column(length = 300)
    private String backImageUrl;

    @Column(length = 32)
    private String fulfilmentMethod;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getSlug() {
        return slug;
    }

    public void setSlug(String slug) {
        this.slug = slug;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCommunityId() {
        return communityId;
    }

    public void setCommunityId(String communityId) {
        this.communityId = communityId;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getPhotoUrl() {
        return photoUrl;
    }

    public void setPhotoUrl(String photoUrl) {
        this.photoUrl = photoUrl;
    }

    public int getPriceCents() {
        return priceCents;
    }

    public void setPriceCents(int priceCents) {
        this.priceCents = priceCents;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public int getStock() {
        return stock;
    }

    public void setStock(int stock) {
        this.stock = stock;
    }

    public boolean isPreorderEnabled() {
        return preorderEnabled;
    }

    public void setPreorderEnabled(boolean preorderEnabled) {
        this.preorderEnabled = preorderEnabled;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public boolean isIdentifierRequired() {
        return identifierRequired;
    }

    public void setIdentifierRequired(boolean identifierRequired) {
        this.identifierRequired = identifierRequired;
    }

    public String getCollection() {
        return collection;
    }

    public void setCollection(String collection) {
        this.collection = collection;
    }

    public String getCountryCode() {
        return countryCode;
    }

    public void setCountryCode(String countryCode) {
        this.countryCode = countryCode;
    }

    public String getColours() {
        return colours;
    }

    public void setColours(String colours) {
        this.colours = colours;
    }

    public String getSizes() {
        return sizes;
    }

    public void setSizes(String sizes) {
        this.sizes = sizes;
    }

    public Integer getCompareAtCents() {
        return compareAtCents;
    }

    public void setCompareAtCents(Integer compareAtCents) {
        this.compareAtCents = compareAtCents;
    }

    public Integer getManufacturingCostCents() {
        return manufacturingCostCents;
    }

    public void setManufacturingCostCents(Integer manufacturingCostCents) {
        this.manufacturingCostCents = manufacturingCostCents;
    }

    public Integer getLandedCostCents() {
        return landedCostCents;
    }

    public void setLandedCostCents(Integer landedCostCents) {
        this.landedCostCents = landedCostCents;
    }

    public String getSku() {
        return sku;
    }

    public void setSku(String sku) {
        this.sku = sku;
    }

    public Integer getReservedQuantity() {
        return reservedQuantity;
    }

    public void setReservedQuantity(Integer reservedQuantity) {
        this.reservedQuantity = reservedQuantity;
    }

    public Integer getSoldQuantity() {
        return soldQuantity;
    }

    public void setSoldQuantity(Integer soldQuantity) {
        this.soldQuantity = soldQuantity;
    }

    public String getSupplier() {
        return supplier;
    }

    public void setSupplier(String supplier) {
        this.supplier = supplier;
    }

    public String getSupplierSku() {
        return supplierSku;
    }

    public void setSupplierSku(String supplierSku) {
        this.supplierSku = supplierSku;
    }

    public String getNfcChipType() {
        return nfcChipType;
    }

    public void setNfcChipType(String nfcChipType) {
        this.nfcChipType = nfcChipType;
    }

    public Boolean getFeatured() {
        return featured;
    }

    public void setFeatured(Boolean featured) {
        this.featured = featured;
    }

    public Boolean getLimitedEdition() {
        return limitedEdition;
    }

    public void setLimitedEdition(Boolean limitedEdition) {
        this.limitedEdition = limitedEdition;
    }

    public String getPublication() {
        return publication;
    }

    public void setPublication(String publication) {
        this.publication = publication;
    }

    public Integer getDisplayOrder() {
        return displayOrder;
    }

    public void setDisplayOrder(Integer displayOrder) {
        this.displayOrder = displayOrder;
    }

    public String getAvailability() {
        return availability;
    }

    public void setAvailability(String availability) {
        this.availability = availability;
    }

    public String getFrontImageUrl() {
        return frontImageUrl;
    }

    public void setFrontImageUrl(String frontImageUrl) {
        this.frontImageUrl = frontImageUrl;
    }

    public String getBackImageUrl() {
        return backImageUrl;
    }

    public void setBackImageUrl(String backImageUrl) {
        this.backImageUrl = backImageUrl;
    }

    public String getFulfilmentMethod() {
        return fulfilmentMethod;
    }

    public void setFulfilmentMethod(String fulfilmentMethod) {
        this.fulfilmentMethod = fulfilmentMethod;
    }

    public int reserved() {
        return reservedQuantity == null ? 0 : reservedQuantity;
    }

    public int sold() {
        return soldQuantity == null ? 0 : soldQuantity;
    }

    public int sellable() {
        return Math.max(0, stock - reserved());
    }

    public String resolvedAvailability() {
        if (availability != null && !availability.isBlank()) {
            return availability;
        }
        if (preorderEnabled && stock < 1) {
            return "PREORDER";
        }
        if (stock < 1) {
            return "SOLD_OUT";
        }
        return "IN_STOCK";
    }

    public boolean purchasable() {
        if (!active) {
            return false;
        }
        String status = resolvedAvailability();
        if ("COMING_SOON".equals(status) || "SOLD_OUT".equals(status) || "DISCONTINUED".equals(status)) {
            return false;
        }
        if ("PREORDER".equals(status)) {
            return true;
        }
        return sellable() > 0;
    }
}
