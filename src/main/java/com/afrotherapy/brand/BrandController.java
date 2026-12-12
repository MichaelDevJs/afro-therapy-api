package com.afrotherapy.brand;

import com.afrotherapy.common.ApiResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/brands")
public class BrandController {

    private final BrandService brandService;

    public BrandController(BrandService brandService) {
        this.brandService = brandService;
    }

    @GetMapping
    public ApiResponse<List<BrandViews.PublicBrand>> published() {
        return ApiResponse.ok(brandService.published(), "OK");
    }

    @GetMapping("/{id}/assets/{assetId}")
    public ResponseEntity<byte[]> asset(@PathVariable String id, @PathVariable String assetId) {
        return file(brandService.publicFile(id, assetId));
    }

    @PostMapping(value = "/applications", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<Void>> apply(
            @RequestParam Map<String, String> fields,
            @RequestPart(value = "logo", required = false) MultipartFile logo,
            @RequestPart(value = "products", required = false) List<MultipartFile> products
    ) {
        ApiResponse<Void> body = brandService.apply(fields, logo, products);
        return ResponseEntity.status(body.code()).body(body);
    }

    static ResponseEntity<byte[]> file(BrandService.StoredFile file) {
        String cache = file.published() ? "public, max-age=3600" : "private, no-store";
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(file.contentType()))
                .header(HttpHeaders.CACHE_CONTROL, cache)
                .body(file.bytes());
    }
}
