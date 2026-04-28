package com.chunkflow.backend.upload.model;

import java.time.Instant;
import java.util.List;

public class UploadManifest {
    private String uploadId;
    private String filename;
    private Long size;
    private Long chunkSize;
    private int totalChunks;
    private List<ChunkMetadata> chunks;
    private Instant createdAt;
    private Instant completedAt;

    public UploadManifest(String uploadId, String filename, Long size, Long chunkSize, int totalChunks,
            List<ChunkMetadata> chunks, Instant createdAt, Instant completedAt) {
        this.uploadId = uploadId;
        this.filename = filename;
        this.size = size;
        this.chunkSize = chunkSize;
        this.totalChunks = totalChunks;
        this.chunks = chunks;
        this.createdAt = createdAt;
        this.completedAt = completedAt;
    }

    public UploadManifest() {
    }

    public String getUploadId() {
        return uploadId;
    }

    public void setUploadId(String uploadId) {
        this.uploadId = uploadId;
    }

    public String getFilename() {
        return filename;
    }

    public void setFilename(String filename) {
        this.filename = filename;
    }

    public Long getSize() {
        return size;
    }

    public void setSize(Long size) {
        this.size = size;
    }

    public Long getChunkSize() {
        return chunkSize;
    }

    public void setChunkSize(Long chunkSize) {
        this.chunkSize = chunkSize;
    }

    public int getTotalChunks() {
        return totalChunks;
    }

    public void setTotalChunks(int totalChunks) {
        this.totalChunks = totalChunks;
    }

    public List<ChunkMetadata> getChunks() {
        return chunks;
    }

    public void setChunks(List<ChunkMetadata> chunks) {
        this.chunks = chunks;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    public void setCompletedAt(Instant completedAt) {
        this.completedAt = completedAt;
    }

}
