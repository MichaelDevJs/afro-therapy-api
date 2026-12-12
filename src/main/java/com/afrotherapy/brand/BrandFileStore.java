package com.afrotherapy.brand;

import com.afrotherapy.common.ApiException;
import com.afrotherapy.config.AfroTherapyProperties;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

@Component
public class BrandFileStore {

    private final Path root;

    public BrandFileStore(AfroTherapyProperties properties) {
        this.root = Path.of(properties.storage().dir()).toAbsolutePath().normalize();
    }

    public void write(String brandId, String storageName, byte[] bytes) {
        Path destination = resolve(brandId, storageName);
        try {
            Files.createDirectories(destination.getParent());
            Files.write(destination, bytes);
        } catch (IOException ex) {
            throw new ApiException(500, "The image could not be stored.");
        }
    }

    public byte[] read(String brandId, String storageName) {
        Path source = resolve(brandId, storageName);
        if (!Files.exists(source)) {
            throw new ApiException(404, "That image could not be found.");
        }
        try {
            return Files.readAllBytes(source);
        } catch (IOException ex) {
            throw new ApiException(500, "The image could not be read.");
        }
    }

    public void delete(String brandId, String storageName) {
        try {
            Files.deleteIfExists(resolve(brandId, storageName));
        } catch (IOException ex) {
            throw new ApiException(500, "The image could not be removed.");
        }
    }

    public void writeLibrary(String storageName, byte[] bytes) {
        Path destination = resolveLibrary(storageName);
        try {
            Files.createDirectories(destination.getParent());
            Files.write(destination, bytes);
        } catch (IOException ex) {
            throw new ApiException(500, "The image could not be stored.");
        }
    }

    public byte[] readLibrary(String storageName) {
        Path source = resolveLibrary(storageName);
        if (!Files.exists(source)) {
            throw new ApiException(404, "That image could not be found.");
        }
        try {
            return Files.readAllBytes(source);
        } catch (IOException ex) {
            throw new ApiException(500, "The image could not be read.");
        }
    }

    public boolean libraryExists(String storageName) {
        try {
            return Files.exists(resolveLibrary(storageName));
        } catch (ApiException ex) {
            return false;
        }
    }

    private Path resolve(String brandId, String storageName) {
        if (!brandId.matches("[0-9a-fA-F-]{36}") || !storageName.matches("[0-9a-fA-F-]{36}\\.(png|jpg|webp)")) {
            throw new ApiException(400, "That image could not be used.");
        }
        Path destination = root.resolve(brandId).resolve(storageName).normalize();
        if (!destination.startsWith(root)) {
            throw new ApiException(400, "That image could not be used.");
        }
        return destination;
    }

    private Path resolveLibrary(String storageName) {
        if (storageName == null || !storageName.matches("[0-9a-fA-F-]{36}\\.(png|jpg|webp)")) {
            throw new ApiException(400, "That image could not be used.");
        }
        Path destination = root.resolve("music").resolve(storageName).normalize();
        if (!destination.startsWith(root)) {
            throw new ApiException(400, "That image could not be used.");
        }
        return destination;
    }
}
