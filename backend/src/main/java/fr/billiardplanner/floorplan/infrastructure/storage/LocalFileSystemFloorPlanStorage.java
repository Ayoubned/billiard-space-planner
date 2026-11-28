package fr.billiardplanner.floorplan.infrastructure.storage;

import fr.billiardplanner.floorplan.application.storage.FloorPlanStorage;
import fr.billiardplanner.floorplan.application.storage.StoredFile;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.UUID;

@Component
public class LocalFileSystemFloorPlanStorage implements FloorPlanStorage {

    private final Path storageDirectory;

    public LocalFileSystemFloorPlanStorage(
            @Value("${billiard-planner.storage.floor-plans-directory:./data/floor-plans}") String directoryPath
    ) {
        this.storageDirectory = Path.of(directoryPath);
    }

    @Override
    public StoredFile store(InputStream inputStream, long maxSizeBytes) throws IOException {
        Files.createDirectories(storageDirectory);

        String storageKey = UUID.randomUUID().toString();
        Path targetPath = storageDirectory.resolve(storageKey);

        MessageDigest messageDigest;
        try {
            messageDigest = MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm not available", e);
        }

        long totalBytes = 0;
        byte[] buffer = new byte[8192];

        try (DigestInputStream digestInputStream = new DigestInputStream(inputStream, messageDigest);
             OutputStream outputStream = Files.newOutputStream(
                     targetPath,
                     StandardOpenOption.CREATE_NEW,
                     StandardOpenOption.WRITE
             )) {

            int bytesRead;
            while ((bytesRead = digestInputStream.read(buffer)) != -1) {
                totalBytes += bytesRead;
                if (totalBytes > maxSizeBytes) {
                    throw new IllegalArgumentException(
                            "File size exceeds maximum allowed size of " + maxSizeBytes + " bytes"
                    );
                }
                outputStream.write(buffer, 0, bytesRead);
            }
            outputStream.flush();
        } catch (Exception e) {
            Files.deleteIfExists(targetPath);
            if (e instanceof IOException ioException) {
                throw ioException;
            } else if (e instanceof RuntimeException runtimeException) {
                throw runtimeException;
            }
            throw new IOException("Failed to store file: " + e.getMessage(), e);
        }

        String sha256 = HexFormat.of().formatHex(messageDigest.digest());

        return new StoredFile(storageKey, totalBytes, sha256);
    }

    @Override
    public InputStream open(String storageKey) throws IOException {
        Path targetPath = storageDirectory.resolve(storageKey);
        if (!Files.exists(targetPath) || !Files.isRegularFile(targetPath)) {
            throw new FileNotFoundException("Stored floor plan file not found: " + storageKey);
        }
        return Files.newInputStream(targetPath);
    }

    @Override
    public void delete(String storageKey) throws IOException {
        if (storageKey != null && !storageKey.isBlank()) {
            Path targetPath = storageDirectory.resolve(storageKey);
            Files.deleteIfExists(targetPath);
        }
    }
}
