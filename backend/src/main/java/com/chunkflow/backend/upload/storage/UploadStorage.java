package com.chunkflow.backend.upload.storage;

import java.util.List;
import java.util.Optional;

import com.chunkflow.backend.upload.model.ChunkMetadata;
import com.chunkflow.backend.upload.model.UploadManifest;
import com.chunkflow.backend.upload.model.UploadSession;

public interface UploadStorage {
    void createSession(UploadSession session);

    Optional<UploadSession> getSession(String uploadId);

    void saveSession(UploadSession session);

    void writeChunk(String uploadId, int index, byte[] bytes);

    boolean chunkExists(String uploadId, int index);

    List<ChunkMetadata> listChunks(String uploadId);

    String writeManifest(String uploadId, UploadManifest manifest);

    Optional<UploadManifest> getManifest(String uploadId);

    byte[] readChunk(String uploadId, int index);
}
