package com.chunkflow.backend.upload.model;

import java.time.Instant;
import java.util.Set;

public class UploadSession {
    private String uploadId;
    private String filename;
    private Long size;
    private Long chunkSize;
    private int totalChunks;
    private UploadStatus status;
    private Set<Integer> receivedChunks;
    private Instant createdAt;
    private Instant completedAt;

    public UploadSession() {
    }

    public UploadSession(String uploadId, String filename, Long size, Long chunkSize, int totalChunks,
            UploadStatus status, Set<Integer> receivedChunks, Instant createdAt, Instant completedAt) {
        this.uploadId = uploadId;
        this.filename = filename;
        this.size = size;
        this.chunkSize = chunkSize;
        this.totalChunks = totalChunks;
        this.status = status;
        this.receivedChunks = receivedChunks;
        this.createdAt = createdAt;
        this.completedAt = completedAt;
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

    public UploadStatus getStatus() {
        return status;
    }

    public void setStatus(UploadStatus status) {
        this.status = status;
    }

    public Set<Integer> getReceivedChunks() {
        return receivedChunks;
    }

    public void setReceivedChunks(Set<Integer> receivedChunks) {
        this.receivedChunks = receivedChunks;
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
