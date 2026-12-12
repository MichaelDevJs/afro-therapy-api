package com.afrotherapy.music;

import com.afrotherapy.common.ApiResponse;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.time.Duration;
import java.util.Map;

@RestController
public class MediaController {

    private final MediaStorage media;

    public MediaController(MediaStorage media) {
        this.media = media;
    }

    @PostMapping(value = "/api/v1/admin/media", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<Map<String, String>> upload(@RequestParam("file") MultipartFile file) {
        MediaStorage.StoredImage saved = media.storeImage(file);
        return ApiResponse.ok(Map.of(
                "storageName", saved.storageName(),
                "url", "/api/v1/media/" + saved.storageName()
        ), "Image saved.");
    }

    @GetMapping("/api/v1/media/{name:.+}")
    public ResponseEntity<byte[]> image(@PathVariable String name) {
        MediaStorage.StoredFile file = media.load(name);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(file.contentType()))
                .cacheControl(CacheControl.maxAge(Duration.ofDays(1)).cachePublic())
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.inline().filename(file.filename()).build().toString())
                .body(file.bytes());
    }
}
