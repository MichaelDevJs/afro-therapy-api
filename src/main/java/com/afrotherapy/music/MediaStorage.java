package com.afrotherapy.music;

import com.afrotherapy.brand.BrandFileStore;
import com.afrotherapy.common.ApiException;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.UUID;

@Service
public class MediaStorage {

    private static final int MAX_BYTES = 5 * 1024 * 1024;

    private final BrandFileStore files;

    public MediaStorage(BrandFileStore files) {
        this.files = files;
    }

    public StoredImage storeImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ApiException(400, "Choose an image to upload.");
        }
        String declared = file.getContentType() == null ? "" : file.getContentType().toLowerCase();
        if (declared.startsWith("audio/") || declared.startsWith("video/")) {
            throw new ApiException(400, "Upload a JPEG, PNG or WebP image. Audio and video files are not accepted.");
        }
        byte[] bytes = read(file);
        if (bytes.length == 0 || bytes.length > MAX_BYTES) {
            throw new ApiException(400, "Images must be 5 MB or smaller.");
        }
        String extension = extensionFor(bytes);
        if (extension == null) {
            throw new ApiException(400, "Upload a JPEG, PNG or WebP image. Audio and video files are not accepted.");
        }
        String storageName = UUID.randomUUID() + "." + extension;
        files.writeLibrary(storageName, bytes);
        return new StoredImage(storageName, contentType(extension));
    }

    public boolean exists(String storageName) {
        return files.libraryExists(storageName);
    }

    public StoredFile load(String storageName) {
        String extension = extensionOf(storageName);
        return new StoredFile(files.readLibrary(storageName), contentType(extension), "artwork." + extension);
    }

    private byte[] read(MultipartFile file) {
        try {
            return file.getBytes();
        } catch (IOException ex) {
            throw new ApiException(400, "That image could not be read.");
        }
    }

    private String extensionOf(String storageName) {
        int dot = storageName.lastIndexOf('.');
        if (dot < 0 || !exists(storageName)) {
            throw new ApiException(404, "Image not found.");
        }
        return storageName.substring(dot + 1);
    }

    private static String extensionFor(byte[] bytes) {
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

    private static String contentType(String extension) {
        return switch (extension) {
            case "png" -> "image/png";
            case "webp" -> "image/webp";
            default -> "image/jpeg";
        };
    }

    public record StoredImage(String storageName, String contentType) {
    }

    public record StoredFile(byte[] bytes, String contentType, String filename) {
    }
}
