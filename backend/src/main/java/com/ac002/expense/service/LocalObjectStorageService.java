package com.ac002.expense.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

@Service
public class LocalObjectStorageService implements ObjectStorageService {
    private final Path rootDir;

    public LocalObjectStorageService(@Value("${app.storage.local.root:./data/object-storage}") String rootPath) {
        this.rootDir = Path.of(rootPath).toAbsolutePath().normalize();
    }

    @Override
    public void write(String storageKey, byte[] content) {
        try {
            Path path = resolve(storageKey);
            Files.createDirectories(path.getParent());
            Files.write(path, content);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to write object", e);
        }
    }

    @Override
    public byte[] read(String storageKey) {
        try {
            return Files.readAllBytes(resolve(storageKey));
        } catch (IOException e) {
            throw new IllegalStateException("Failed to read object", e);
        }
    }

    private Path resolve(String storageKey) {
        Path resolved = rootDir.resolve(storageKey).normalize();
        if (!resolved.startsWith(rootDir)) {
            throw new IllegalArgumentException("Invalid storage key");
        }
        return resolved;
    }
}
