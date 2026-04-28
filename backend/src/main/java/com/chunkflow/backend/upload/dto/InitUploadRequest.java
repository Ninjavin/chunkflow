package com.chunkflow.backend.upload.dto;

public class InitUploadRequest {
    private String filename;
    private Long size;

    public InitUploadRequest(String filename, Long size) {
        this.filename = filename;
        this.size = size;
    }

    public InitUploadRequest() {
    }

    @Override
    public String toString() {
        return "InitUploadRequest [filename=" + filename + ", size=" + size + "]";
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

}
