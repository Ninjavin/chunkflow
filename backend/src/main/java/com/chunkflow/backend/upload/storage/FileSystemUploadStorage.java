package com.chunkflow.backend.upload.storage;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import org.springframework.stereotype.Component;

import com.chunkflow.backend.upload.config.UploadProperties;
import com.chunkflow.backend.upload.model.ChunkMetadata;
import com.chunkflow.backend.upload.model.UploadManifest;
import com.chunkflow.backend.upload.model.UploadSession;
import com.fasterxml.jackson.databind.ObjectMapper;

@Component
public class FileSystemUploadStorage implements UploadStorage {
    private final UploadProperties uploadProperties;
    private final ObjectMapper objectMapper;

    public FileSystemUploadStorage(UploadProperties uploadProperties, ObjectMapper objectMapper) {
        this.uploadProperties = uploadProperties;
        this.objectMapper = objectMapper;
    }

    @Override
    public void createSession(UploadSession session) {
        try {
            Files.createDirectories(uploadDir(session.getUploadId()));
            Files.createDirectories(chunksDir(session.getUploadId()));
            saveSession(session);
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to create upload session", e);
        }
    }

    @Override
    public Optional<UploadSession> getSession(String uploadId) {
        Path sessionPath = sessionPath(uploadId);
        if (!Files.exists(sessionPath)) {
            return Optional.empty();
        }

        try {
            return Optional.of(objectMapper.readValue(sessionPath.toFile(), UploadSession.class));
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to read upload session", e);
        }
    }

    @Override
    public void saveSession(UploadSession session) {
        try {
            Files.createDirectories(uploadDir(session.getUploadId()));
            objectMapper.writeValue(sessionPath(session.getUploadId()).toFile(), session);
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to save upload session", e);
        }
    }

    @Override
    public void writeChunk(String uploadId, int index, byte[] bytes) {
        try {
            Files.createDirectories(chunksDir(uploadId));
            Files.write(chunkPath(uploadId, index), bytes, StandardOpenOption.CREATE,
                    StandardOpenOption.TRUNCATE_EXISTING);
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to write chunk", e);
        }
    }

    @Override
    public boolean chunkExists(String uploadId, int index) {
        return Files.exists(chunkPath(uploadId, index));
    }

    @Override
    public List<ChunkMetadata> listChunks(String uploadId) {
        Path chunksPath = chunksDir(uploadId);

        if (!Files.exists(chunksPath)) {
            return List.of();
        }

        try (Stream<Path> stream = Files.list(chunksPath)) {
            return stream
                    .filter(path -> path.getFileName().toString().endsWith(".part"))
                    .map(path -> toChunkMetadata(uploadId, path))
                    .sorted(Comparator.comparingInt(ChunkMetadata::getIndex))
                    .toList();
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to list chunks", e);
        }
    }

    @Override
    public String writeManifest(String uploadId, UploadManifest manifest) {
        try {
            Path manifestPath = manifestPath(uploadId);
            objectMapper.writeValue(manifestPath.toFile(), manifest);
            return manifestPath.toString();
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to write manifest", e);
        }
    }

    @Override
    public Optional<UploadManifest> getManifest(String uploadId) {
        Path manifestPath = manifestPath(uploadId);
        if (!Files.exists(manifestPath)) {
            return Optional.empty();
        }

        try {
            return Optional.of(objectMapper.readValue(manifestPath.toFile(), UploadManifest.class));
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to read manifest", e);
        }

    }

    @Override
    public byte[] readChunk(String uploadId, int index) {
        try {
            return Files.readAllBytes(chunkPath(uploadId, index));
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to read chunk", e);
        }
    }

    private ChunkMetadata toChunkMetadata(String uploadId, Path path) {
        try {
            return new ChunkMetadata(
                    parseChunkIndex(path.getFileName().toString()),
                    Files.size(path),
                    path.toString());
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to build chunk metadata", e);
        }
    }

    private int parseChunkIndex(String fileName) {
        return Integer.parseInt(fileName.replace(".part", ""));
    }

    private Path uploadDir(String uploadId) {
        return Paths.get(uploadProperties.getRootDir(), uploadId);
    }

    private Path chunksDir(String uploadId) {
        return uploadDir(uploadId).resolve("chunks");
    }

    private Path sessionPath(String uploadId) {
        return uploadDir(uploadId).resolve("session.json");
    }

    private Path manifestPath(String uploadId) {
        return uploadDir(uploadId).resolve("manifest.json");
    }

    private Path chunkPath(String uploadId, int index) {
        return chunksDir(uploadId).resolve(index + ".part");
    }
}
