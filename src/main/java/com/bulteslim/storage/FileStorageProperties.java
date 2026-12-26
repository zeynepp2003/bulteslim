package com.bulteslim.storage;

import java.nio.file.Path;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "app.storage")
public class FileStorageProperties {

    private Path root = Path.of("./uploads");

    public Path getRoot() {
        return root;
    }

    public void setRoot(Path root) {

        if (root == null || root.toString().isBlank()) {
            throw new IllegalArgumentException(
                    "Depolama dizini boş olamaz."
            );
        }

        this.root = root;
    }
}