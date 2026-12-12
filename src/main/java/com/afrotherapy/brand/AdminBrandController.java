package com.afrotherapy.brand;

import com.afrotherapy.common.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/brands")
public class AdminBrandController {

    private final BrandService brandService;

    public AdminBrandController(BrandService brandService) {
        this.brandService = brandService;
    }

    @GetMapping
    public ApiResponse<List<BrandViews.AdminBrand>> list(
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String country,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String eventId
    ) {
        return ApiResponse.ok(brandService.list(category, city, country, status, eventId), "OK");
    }

    @GetMapping("/export")
    public ResponseEntity<byte[]> export(@RequestParam(required = false) String eventId) {
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("application/zip"))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"afro-therapy-brand-screens.zip\"")
                .body(brandService.export(eventId));
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<BrandViews.AdminBrand> create(
            @RequestPart("brand") @Valid BrandWriteRequest request,
            @RequestPart(value = "logo", required = false) MultipartFile logo,
            @RequestPart(value = "products", required = false) List<MultipartFile> products
    ) {
        return ApiResponse.ok(brandService.create(request, logo, products), "Brand added.");
    }

    @PatchMapping("/{id}")
    public ApiResponse<BrandViews.AdminBrand> update(@PathVariable String id, @Valid @RequestBody BrandWriteRequest request) {
        return ApiResponse.ok(brandService.update(id, request), "Brand updated.");
    }

    @PostMapping(value = "/{id}/assets", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<BrandViews.AdminBrand> assets(
            @PathVariable String id,
            @RequestPart(value = "logo", required = false) MultipartFile logo,
            @RequestPart(value = "products", required = false) List<MultipartFile> products
    ) {
        return ApiResponse.ok(brandService.addAssets(id, logo, products), "Materials saved.");
    }

    @DeleteMapping("/{id}/assets/{assetId}")
    public ApiResponse<BrandViews.AdminBrand> deleteAsset(@PathVariable String id, @PathVariable String assetId) {
        return ApiResponse.ok(brandService.deleteAsset(id, assetId), "Image removed.");
    }

    @GetMapping("/{id}/assets/{assetId}")
    public ResponseEntity<byte[]> asset(@PathVariable String id, @PathVariable String assetId) {
        return BrandController.file(brandService.adminFile(id, assetId));
    }
}
