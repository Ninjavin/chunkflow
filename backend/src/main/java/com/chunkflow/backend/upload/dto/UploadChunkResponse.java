package com.chunkflow.backend.upload.dto;

public class UploadChunkResponse {
    private String uploadId;
    private int chunkIndex;
    private String status;

    public UploadChunkResponse(String uploadId, int chunkIndex, String status) {
        this.uploadId = uploadId;
        this.chunkIndex = chunkIndex;
        this.status = status;
    }

    public String getUploadId() {
        return uploadId;
    }

    public void setUploadId(String uploadId) {
        this.uploadId = uploadId;
    }

    public int getChunkIndex() {
        return chunkIndex;
    }

    public void setChunkIndex(int chunkIndex) {
        this.chunkIndex = chunkIndex;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

}
