package com.chunkflow.backend.upload.service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.chunkflow.backend.upload.config.UploadProperties;
import com.chunkflow.backend.upload.dto.CompleteUploadResponse;
import com.chunkflow.backend.upload.dto.InitUploadRequest;
import com.chunkflow.backend.upload.dto.InitUploadResponse;
import com.chunkflow.backend.upload.dto.UploadChunkResponse;
import com.chunkflow.backend.upload.dto.UploadStatusResponse;
import com.chunkflow.backend.upload.model.ChunkMetadata;
import com.chunkflow.backend.upload.model.UploadManifest;
import com.chunkflow.backend.upload.model.UploadSession;
import com.chunkflow.backend.upload.model.UploadStatus;
import com.chunkflow.backend.upload.storage.UploadStorage;

@Service
public class UploadService {

    private final UploadStorage uploadStorage;
    private final UploadProperties uploadProperties;

    public UploadService(UploadStorage uploadStorage, UploadProperties uploadProperties) {
        this.uploadStorage = uploadStorage;
        this.uploadProperties = uploadProperties;
    }

    public InitUploadResponse initUpload(InitUploadRequest request) {
        validateInitRequest(request);

        String uploadId = UUID.randomUUID().toString();
        Long chunkSize = uploadProperties.getChunkSize();
        int totalChunks = (int) ((request.getSize() + chunkSize - 1) / chunkSize);

        UploadSession session = new UploadSession(uploadId, request.getFilename(), request.getSize(), chunkSize,
                totalChunks, UploadStatus.INITIATED, new HashSet<>(), Instant.now(), null);

        uploadStorage.createSession(session);

        return new InitUploadResponse(uploadId, chunkSize);
    }

    public UploadStatusResponse getUploadStatus(String uploadId) {
        UploadSession session = uploadStorage.getSession(uploadId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Upload session not found!"));

        return new UploadStatusResponse(
                session.getUploadId(),
                session.getFilename(),
                session.getSize(),
                session.getChunkSize(),
                session.getTotalChunks(),
                session.getStatus().name(),
                session.getReceivedChunks(),
                session.getCreatedAt(),
                session.getCompletedAt());
    }

    public UploadChunkResponse storeChunk(String uploadId, int index, byte[] bytes) {

        UploadSession session = uploadStorage.getSession(uploadId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Upload session not found!"));

        if (session.getStatus() == UploadStatus.COMPLETED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Upload already completed!");
        }

        if (index < 0 || index >= session.getTotalChunks()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid chunk index!");
        }

        if (bytes == null || bytes.length == 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Chunk body is empty!");
        }

        if (uploadStorage.chunkExists(uploadId, index)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Chunk already uploaded!");
        }

        long expectedChunkSize = expectedChunkSize(session, index);
        if (bytes.length != expectedChunkSize) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid chunk size. Expected " + expectedChunkSize + " bytes but got " + bytes.length);
        }

        uploadStorage.writeChunk(uploadId, index, bytes);

        if (session.getReceivedChunks() == null) {
            session.setReceivedChunks(new HashSet<>());
        }

        session.getReceivedChunks().add(index);

        if (session.getStatus() == UploadStatus.INITIATED) {
            session.setStatus(UploadStatus.IN_PROGRESS);
        }

        uploadStorage.saveSession(session);

        return new UploadChunkResponse(uploadId, index, "RECEIVED");
    }

    public CompleteUploadResponse completeUpload(String uploadId) {

        UploadSession session = uploadStorage.getSession(uploadId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Upload session not found!"));

        if (session.getStatus() == UploadStatus.COMPLETED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Upload already completed!");
        }

        List<Integer> missingChunks = new ArrayList<>();
        for (int index = 0; index < session.getTotalChunks(); index++) {
            if (!uploadStorage.chunkExists(uploadId, index)) {
                missingChunks.add(index);
            }
        }

        if (!missingChunks.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Cannot complete upload. Missing chunks : " + missingChunks);
        }

        Instant completedAt = Instant.now();
        List<ChunkMetadata> chunkMetadata = uploadStorage.listChunks(uploadId);

        UploadManifest manifest = new UploadManifest(session.getUploadId(), session.getFilename(), session.getSize(),
                session.getChunkSize(), session.getTotalChunks(), chunkMetadata, session.getCreatedAt(), completedAt);

        String manifestPath = uploadStorage.writeManifest(uploadId, manifest);

        session.setStatus(UploadStatus.COMPLETED);
        session.setCompletedAt(completedAt);
        uploadStorage.saveSession(session);

        return new CompleteUploadResponse(uploadId, "COMPLETED", session.getTotalChunks(), chunkMetadata.size(),
                manifestPath);
    }

    public UploadManifest getManifest(String uploadId) {
        UploadSession session = uploadStorage.getSession(uploadId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Upload session not found!"));

        if (session.getStatus() != UploadStatus.COMPLETED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Upload is not completed yet!");
        }

        return uploadStorage.getManifest(uploadId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Manifest not found!"));
    }

    public byte[] downloadFile(String uploadId) {
        UploadSession session = uploadStorage.getSession(uploadId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Upload session not found!"));

        if (session.getStatus() != UploadStatus.COMPLETED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Upload is not completed yet!");
        }

        UploadManifest manifest = uploadStorage.getManifest(uploadId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Manifest not found!"));

        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            for (ChunkMetadata chunk : manifest.getChunks()) {
                byte[] chunkBytes = uploadStorage.readChunk(uploadId, chunk.getIndex());
                outputStream.write(chunkBytes);
            }
            return outputStream.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to assemble download", e);
        }
    }

    public String getDownloadFilename(String uploadId) {
        UploadSession session = uploadStorage.getSession(uploadId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Upload session not found!"));

        return session.getFilename();
    }

    private void validateInitRequest(InitUploadRequest request) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Request body is required");
        }

        if (request.getFilename() == null || request.getFilename().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Filename is required");
        }

        if (request.getSize() == null || request.getSize() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Size must be greater than 0");
        }
    }

    private long expectedChunkSize(UploadSession session, int index) {
        long start = (long) index * session.getChunkSize();
        long remaining = session.getSize() - start;
        return Math.min(session.getChunkSize(), remaining);
    }
}
