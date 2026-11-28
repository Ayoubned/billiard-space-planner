package fr.billiardplanner.floorplan.infrastructure.storage;

import fr.billiardplanner.floorplan.application.storage.StoredFile;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;

import static org.junit.jupiter.api.Assertions.*;

class LocalFileSystemFloorPlanStorageTest {

    @TempDir
    Path tempDir;

    private LocalFileSystemFloorPlanStorage storage;

    @BeforeEach
    void setUp() {
        storage = new LocalFileSystemFloorPlanStorage(tempDir.toString());
    }

    @Test
    void shouldStoreFileAndComputeSha256() throws Exception {
        byte[] content = "test file content for billiard planner".getBytes(StandardCharsets.UTF_8);
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        String expectedSha256 = HexFormat.of().formatHex(md.digest(content));

        StoredFile storedFile = storage.store(new ByteArrayInputStream(content), 1024 * 1024);

        assertNotNull(storedFile.storageKey());
        assertEquals(content.length, storedFile.fileSizeBytes());
        assertEquals(expectedSha256, storedFile.sha256());

        Path filePath = tempDir.resolve(storedFile.storageKey());
        assertTrue(Files.exists(filePath));
        assertArrayEquals(content, Files.readAllBytes(filePath));
    }

    @Test
    void shouldRejectWhenFileSizeExceedsMaximum() {
        byte[] content = "oversized content".getBytes(StandardCharsets.UTF_8);

        assertThrows(IllegalArgumentException.class, () ->
                storage.store(new ByteArrayInputStream(content), 5)
        );

        // Verify no leftover files
        try (var stream = Files.list(tempDir)) {
            assertEquals(0, stream.count());
        } catch (IOException e) {
            fail(e);
        }
    }

    @Test
    void shouldOpenFile() throws Exception {
        byte[] content = "readable content".getBytes(StandardCharsets.UTF_8);
        StoredFile storedFile = storage.store(new ByteArrayInputStream(content), 1024);

        try (InputStream in = storage.open(storedFile.storageKey())) {
            assertArrayEquals(content, in.readAllBytes());
        }
    }

    @Test
    void shouldThrowWhenOpeningNonExistentFile() {
        assertThrows(FileNotFoundException.class, () ->
                storage.open("non-existent-key")
        );
    }

    @Test
    void shouldDeleteFile() throws Exception {
        byte[] content = "to delete".getBytes(StandardCharsets.UTF_8);
        StoredFile storedFile = storage.store(new ByteArrayInputStream(content), 1024);
        Path filePath = tempDir.resolve(storedFile.storageKey());

        assertTrue(Files.exists(filePath));

        storage.delete(storedFile.storageKey());

        assertFalse(Files.exists(filePath));
    }

    @Test
    void shouldNotFailWhenDeletingNonExistentFile() {
        assertDoesNotThrow(() -> storage.delete("non-existent-key"));
    }
}
