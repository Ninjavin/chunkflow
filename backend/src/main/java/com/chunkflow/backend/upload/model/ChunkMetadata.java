package com.chunkflow.backend.upload.model;

public class ChunkMetadata {
    private int index;
    private Long size;
    private String path;

    public ChunkMetadata() {
    }

    public ChunkMetadata(int index, Long size, String path) {
        this.index = index;
        this.size = size;
        this.path = path;
    }

    public int getIndex() {
        return index;
    }

    public void setIndex(int index) {
        this.index = index;
    }

    public Long getSize() {
        return size;
    }

    public void setSize(Long size) {
        this.size = size;
    }

    public String getPath() {
        return path;
    }

    public void setPath(String path) {
        this.path = path;
    }

}
