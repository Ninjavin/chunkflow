package com.chunkflow.backend.upload.api;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.chunkflow.backend.upload.model.UploadManifest;
import com.chunkflow.backend.upload.service.UploadService;

@RestController
@CrossOrigin(origins = "*")
@RequestMapping("/download")
public class DownloadController {
    private final UploadService uploadService;

    public DownloadController(UploadService uploadService) {
        this.uploadService = uploadService;
    }

    @GetMapping("/{uploadId}/manifest")
    public UploadManifest getManifest(@PathVariable String uploadId) {
        return uploadService.getManifest(uploadId);
    }

    @GetMapping("/{uploadId}/file")
    public ResponseEntity<byte[]> downloadFile(@PathVariable String uploadId) {
        byte[] fileBytes = uploadService.downloadFile(uploadId);
        String filename = uploadService.getDownloadFilename(uploadId);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .contentLength(fileBytes.length)
                .body(fileBytes);
    }
}
