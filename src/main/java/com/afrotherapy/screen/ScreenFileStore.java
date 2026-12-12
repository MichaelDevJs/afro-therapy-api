package com.afrotherapy.screen;

import com.afrotherapy.common.ApiException;
import com.afrotherapy.config.AfroTherapyProperties;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

@Component
public class ScreenFileStore {

    private final Path root;

    public ScreenFileStore(AfroTherapyProperties properties) {
        this.root = Path.of(properties.storage().dir()).toAbsolutePath().normalize().resolve("screen");
    }

    public void write(String storageName, byte[] bytes) {
        Path destination = resolve(storageName);
        try {
            Files.createDirectories(destination.getParent());
            Files.write(destination, bytes);
        } catch (IOException ex) {
            throw new ApiException(500, "The file could not be stored.");
        }
    }

    public byte[] read(String storageName) {
        Path source = resolve(storageName);
        if (!Files.exists(source)) {
            throw new ApiException(404, "That file could not be found.");
        }
        try {
            return Files.readAllBytes(source);
        } catch (IOException ex) {
            throw new ApiException(500, "The file could not be read.");
        }
    }

    private Path resolve(String storageName) {
        if (storageName == null || !storageName.matches("[0-9a-fA-F-]{36}\\.(png|jpg|webp|mp4|webm)")) {
            throw new ApiException(400, "That file could not be used.");
        }
        Path destination = root.resolve(storageName).normalize();
        if (!destination.startsWith(root)) {
            throw new ApiException(400, "That file could not be used.");
        }
        return destination;
    }
}
