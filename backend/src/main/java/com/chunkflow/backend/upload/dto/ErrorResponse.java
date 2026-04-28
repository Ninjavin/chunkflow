package com.chunkflow.backend.upload.dto;

public class ErrorResponse {
    private String code;
    private String message;
    private String uploadId;

    public ErrorResponse(String code, String message, String uploadId) {
        this.code = code;
        this.message = message;
        this.uploadId = uploadId;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getUploadId() {
        return uploadId;
    }

    public void setUploadId(String uploadId) {
        this.uploadId = uploadId;
    }

}
