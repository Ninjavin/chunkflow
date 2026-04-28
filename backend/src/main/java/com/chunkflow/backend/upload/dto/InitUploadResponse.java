package com.chunkflow.backend.upload.dto;

public class InitUploadResponse {
    private String uploadId;
    private Long chunkSize;

    public InitUploadResponse(String uploadId, Long chunkSize) {
        this.uploadId = uploadId;
        this.chunkSize = chunkSize;
    }

    public String getUploadId() {
        return uploadId;
    }

    public void setUploadId(String uploadId) {
        this.uploadId = uploadId;
    }

    public Long getChunkSize() {
        return chunkSize;
    }

    public void setChunkSize(Long chunkSize) {
        this.chunkSize = chunkSize;
    }

}
