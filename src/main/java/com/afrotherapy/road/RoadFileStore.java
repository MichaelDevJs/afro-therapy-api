package com.afrotherapy.road;

import com.afrotherapy.common.ApiException;
import com.afrotherapy.config.AfroTherapyProperties;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

@Component
public class RoadFileStore {

    private final Path root;

    public RoadFileStore(AfroTherapyProperties properties) {
        this.root = Path.of(properties.storage().dir()).toAbsolutePath().normalize().resolve("road");
    }

    public void write(String storageName, byte[] bytes) {
        Path destination = resolve(storageName);
        try {
            Files.createDirectories(destination.getParent());
            Files.write(destination, bytes);
        } catch (IOException ex) {
            throw new ApiException(500, "The picture could not be stored.");
        }
    }

    public byte[] read(String storageName) {
        Path source = resolve(storageName);
        if (!Files.exists(source)) {
            throw new ApiException(404, "That picture could not be found.");
        }
        try {
            return Files.readAllBytes(source);
        } catch (IOException ex) {
            throw new ApiException(500, "The picture could not be read.");
        }
    }

    private Path resolve(String storageName) {
        if (storageName == null || !storageName.matches("[0-9a-fA-F-]{36}\\.(png|jpg|webp)")) {
            throw new ApiException(400, "That picture could not be used.");
        }
        Path destination = root.resolve(storageName).normalize();
        if (!destination.startsWith(root)) {
            throw new ApiException(400, "That picture could not be used.");
        }
        return destination;
    }
}
