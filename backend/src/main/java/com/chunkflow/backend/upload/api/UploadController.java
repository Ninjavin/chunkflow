package com.chunkflow.backend.upload.api;

import org.springframework.web.bind.annotation.RequestMapping;

import com.chunkflow.backend.upload.dto.CompleteUploadResponse;
import com.chunkflow.backend.upload.dto.InitUploadRequest;
import com.chunkflow.backend.upload.dto.InitUploadResponse;
import com.chunkflow.backend.upload.dto.UploadChunkResponse;
import com.chunkflow.backend.upload.dto.UploadStatusResponse;
import com.chunkflow.backend.upload.service.UploadService;

import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@CrossOrigin(origins = "*")
@RequestMapping("/upload")
public class UploadController {

    private final UploadService uploadService;

    public UploadController(UploadService uploadService) {
        this.uploadService = uploadService;
    }

    @PostMapping("/init")
    public InitUploadResponse init(@RequestBody InitUploadRequest request) {
        System.out.println("Request : " + request);
        return uploadService.initUpload(request);
    }

    @GetMapping("/{uploadId}/status")
    public UploadStatusResponse getStatus(@PathVariable String uploadId) {
        return uploadService.getUploadStatus(uploadId);
    }

    @PostMapping("/{uploadId}/chunk/{index}")
    public UploadChunkResponse chunkResponse(@PathVariable String uploadId, @PathVariable int index,
            @RequestBody byte[] bytes) {
        System.out.println("Upload ID : " + uploadId + " Index : " + index);
        return uploadService.storeChunk(uploadId, index, bytes);
    }

    @PostMapping("/{uploadId}/complete")
    public CompleteUploadResponse completeUploadResponse(@PathVariable String uploadId) {
        return uploadService.completeUpload(uploadId);
    }
}
