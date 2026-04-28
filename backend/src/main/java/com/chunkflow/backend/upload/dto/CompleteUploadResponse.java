package com.chunkflow.backend.upload.dto;

public class CompleteUploadResponse {
    private String uploadId;
    private String status;
    private int totalChunks;
    private int receivedChunks;
    private String manifestPath;

    public CompleteUploadResponse(String uploadId, String status, int totalChunks, int receivedChunks,
            String manifestPath) {
        this.uploadId = uploadId;
        this.status = status;
        this.totalChunks = totalChunks;
        this.receivedChunks = receivedChunks;
        this.manifestPath = manifestPath;
    }

    public String getUploadId() {
        return uploadId;
    }

    public void setUploadId(String uploadId) {
        this.uploadId = uploadId;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public int getTotalChunks() {
        return totalChunks;
    }

    public void setTotalChunks(int totalChunks) {
        this.totalChunks = totalChunks;
    }

    public int getReceivedChunks() {
        return receivedChunks;
    }

    public void setReceivedChunks(int receivedChunks) {
        this.receivedChunks = receivedChunks;
    }

    public String getManifestPath() {
        return manifestPath;
    }

    public void setManifestPath(String manifestPath) {
        this.manifestPath = manifestPath;
    }

}
