# Chunkflow Architecture

## 1. Overview

Chunkflow is a split-stack application with:

- a React frontend for file selection, upload orchestration, resume, and download actions
- a Spring Boot backend for upload session management, chunk persistence, manifest creation, resume support, and file reconstruction

The current system supports:

- upload initialization
- chunked upload
- upload completion
- upload resume
- manifest retrieval
- file download

The backend persists upload state and chunk data on the filesystem.

---

## 2. Current Goals

The current implementation is focused on a reliable basic ingestion flow:

1. Initialize an upload session
2. Upload file chunks in fixed 5 MB parts
3. Track received chunks durably
4. Complete the upload by generating a manifest
5. Resume interrupted uploads
6. Reconstruct and download the final file

This is intentionally a filesystem-first design. It avoids a database for the current stage while keeping the service and storage boundaries clean enough to evolve later.

---

## 3. System Components

### Frontend

Location:

- `frontend/src/App.jsx`

Responsibilities:

- select a file from the browser
- call `POST /upload/init`
- split the file into chunks using `File.slice(...)`
- upload missing chunks to `POST /upload/{uploadId}/chunk/{index}`
- call `POST /upload/{uploadId}/complete`
- store active upload metadata in `localStorage`
- resume uploads using `GET /upload/{uploadId}/status`
- trigger manifest and file download endpoints

### Backend

Location:

- `backend/src/main/java/com/chunkflow/backend/upload`

Responsibilities:

- create upload sessions
- validate upload and chunk rules
- persist session metadata
- store chunk binaries
- generate manifests
- expose upload status for resume
- reconstruct a file from stored chunks

---

## 4. Backend Package Structure

### `api`

Files:

- `UploadController`
- `DownloadController`

Responsibilities:

- define REST endpoints
- map request bodies and path variables
- delegate to the service layer
- return DTOs or file responses

This layer should remain thin.

### `dto`

Files:

- `InitUploadRequest`
- `InitUploadResponse`
- `UploadChunkResponse`
- `CompleteUploadResponse`
- `UploadStatusResponse`
- `ErrorResponse`

Responsibilities:

- define API request and response contracts

### `model`

Files:

- `UploadSession`
- `UploadStatus`
- `UploadManifest`
- `ChunkMetadata`

Responsibilities:

- capture upload lifecycle state
- represent final manifest data
- describe stored chunk metadata

### `service`

Files:

- `UploadService`

Responsibilities:

- implement upload business logic
- validate upload and chunk state
- coordinate storage operations
- expose status, completion, and download workflows

This is the central orchestration layer.

### `storage`

Files:

- `UploadStorage`
- `FileSystemUploadStorage`

Responsibilities:

- persist and retrieve upload sessions
- write and read chunk files
- write and read manifests
- isolate filesystem path logic from business logic

### `config`

Files:

- `UploadProperties`

Responsibilities:

- bind upload configuration values from `application.properties`

Current properties:

- `upload.root-dir=uploads`
- `upload.chunk-size=5242880`

---

## 5. Core Domain Objects

### `UploadSession`

Represents the mutable state of one upload.

Important fields:

- `uploadId`
- `filename`
- `size`
- `chunkSize`
- `totalChunks`
- `status`
- `receivedChunks`
- `createdAt`
- `completedAt`

Persisted as:

- `session.json`

### `UploadStatus`

Lifecycle states:

- `INITIATED`
- `IN_PROGRESS`
- `COMPLETED`

### `UploadManifest`

Represents the completed upload layout and chunk inventory.

Important fields:

- upload metadata
- ordered chunk metadata list
- creation/completion timestamps

Persisted as:

- `manifest.json`

### `ChunkMetadata`

Describes an individual stored chunk.

Fields:

- `index`
- `size`
- `path`

---

## 6. Storage Design

The current backend uses filesystem-backed storage.

### Directory Layout

For one upload:

```text
uploads/{uploadId}/
  session.json
  manifest.json
  chunks/
    0.part
    1.part
    2.part
```

### What is persisted

- upload session metadata in `session.json`
- chunk payloads as `.part` files
- final upload manifest in `manifest.json`

### Why this design works now

- easy to inspect manually
- natural fit for chunk binaries
- good enough for single-node development
- supports resume and download without introducing a DB yet

### Current limitation

If backend storage is not mounted to persistent disk in Docker, upload state is lost on container recreation.

Resume Manager therefore depends on durable storage configuration, not just durable code.

---

## 7. Responsibility Boundaries

### Controller Layer

Handles:

- HTTP routing
- request binding
- response shaping

Should not handle:

- validation-heavy business logic
- filesystem operations

### Service Layer

Handles:

- workflow orchestration
- state validation
- upload lifecycle decisions
- completion rules
- download reconstruction

Should not handle:

- low-level path construction
- JSON file read/write details

### Storage Layer

Handles:

- session persistence
- chunk persistence
- manifest persistence
- file reads

Should not handle:

- lifecycle decisions
- upload business rules

---

## 8. API Surface

### Upload APIs

- `POST /upload/init`
- `GET /upload/{uploadId}/status`
- `POST /upload/{uploadId}/chunk/{index}`
- `POST /upload/{uploadId}/complete`

### Download APIs

- `GET /download/{uploadId}/manifest`
- `GET /download/{uploadId}/file`

---

## 9. Implemented Flows

### 9.1 Upload Initialization

Client sends:

```json
{
  "filename": "video.mp4",
  "size": 104857600
}
```

Backend:

- validates request
- generates `uploadId`
- computes `totalChunks`
- creates `UploadSession`
- persists `session.json`
- returns `uploadId` and `chunkSize`

### 9.2 Chunk Upload

Client:

- slices the file into 5 MB chunks
- uploads each chunk as `application/octet-stream`

Backend:

- validates upload existence
- validates state
- validates index and chunk size
- writes chunk file
- updates `receivedChunks`
- saves session

### 9.3 Upload Completion

Backend:

- verifies all expected chunks are present
- lists chunk metadata
- builds `UploadManifest`
- writes `manifest.json`
- marks session completed

### 9.4 Resume

Client:

- stores active upload metadata in `localStorage`
- later asks backend for upload status

Backend:

- loads `session.json`
- returns chunk receipt state

Client:

- skips already uploaded chunks
- uploads only missing ones

### 9.5 Manifest Retrieval

Client or tool:

- calls `GET /download/{uploadId}/manifest`

Backend:

- validates upload exists and is completed
- returns `manifest.json`

### 9.6 File Download

Client:

- calls `GET /download/{uploadId}/file`

Backend:

- validates upload is completed
- loads manifest
- reads chunks in order
- assembles file bytes
- returns downloadable file response

---

## 10. Sequence Diagrams

### 10.1 Upload Init

```mermaid
sequenceDiagram
    participant U as User
    participant F as Frontend
    participant UC as UploadController
    participant US as UploadService
    participant ST as UploadStorage
    participant FS as Filesystem

    U->>F: Select file and click upload
    F->>UC: POST /upload/init { filename, size }
    UC->>US: initUpload(request)
    US->>US: Validate request
    US->>US: Generate uploadId and totalChunks
    US->>ST: createSession(session)
    ST->>FS: Create uploads/{uploadId}/ and session.json
    FS-->>ST: Session persisted
    ST-->>US: Success
    US-->>UC: InitUploadResponse(uploadId, chunkSize)
    UC-->>F: 200 JSON response
    F-->>U: Upload initialized
```

### 10.2 Chunk Upload

```mermaid
sequenceDiagram
    participant F as Frontend
    participant UC as UploadController
    participant US as UploadService
    participant ST as UploadStorage
    participant FS as Filesystem

    loop For each missing chunk
        F->>UC: POST /upload/{uploadId}/chunk/{index} (bytes)
        UC->>US: storeChunk(uploadId, index, bytes)
        US->>ST: getSession(uploadId)
        ST->>FS: Read session.json
        FS-->>ST: UploadSession
        ST-->>US: UploadSession
        US->>US: Validate status, index, chunk size
        US->>ST: writeChunk(uploadId, index, bytes)
        ST->>FS: Write chunks/{index}.part
        FS-->>ST: Chunk written
        ST-->>US: Success
        US->>US: Update receivedChunks/status
        US->>ST: saveSession(session)
        ST->>FS: Update session.json
        FS-->>ST: Session saved
        ST-->>US: Success
        US-->>UC: UploadChunkResponse
        UC-->>F: 200 JSON response
    end
```

### 10.3 Upload Complete

```mermaid
sequenceDiagram
    participant F as Frontend
    participant UC as UploadController
    participant US as UploadService
    participant ST as UploadStorage
    participant FS as Filesystem

    F->>UC: POST /upload/{uploadId}/complete
    UC->>US: completeUpload(uploadId)
    US->>ST: getSession(uploadId)
    ST->>FS: Read session.json
    FS-->>ST: UploadSession
    ST-->>US: UploadSession
    US->>US: Verify all chunks exist
    loop For each expected chunk
        US->>ST: chunkExists(uploadId, index)
        ST->>FS: Check chunks/{index}.part
        FS-->>ST: Exists / Missing
        ST-->>US: Result
    end
    US->>ST: listChunks(uploadId)
    ST->>FS: List chunks/*.part
    FS-->>ST: Chunk metadata
    ST-->>US: Ordered chunk list
    US->>US: Build UploadManifest
    US->>ST: writeManifest(uploadId, manifest)
    ST->>FS: Write manifest.json
    FS-->>ST: Manifest saved
    ST-->>US: manifestPath
    US->>ST: saveSession(COMPLETED)
    ST->>FS: Update session.json
    FS-->>ST: Session saved
    ST-->>US: Success
    US-->>UC: CompleteUploadResponse
    UC-->>F: 200 JSON response
```

### 10.4 Resume Status Lookup

```mermaid
sequenceDiagram
    participant F as Frontend
    participant LS as localStorage
    participant UC as UploadController
    participant US as UploadService
    participant ST as UploadStorage
    participant FS as Filesystem

    F->>LS: Read active upload metadata
    LS-->>F: uploadId, filename, size
    F->>UC: GET /upload/{uploadId}/status
    UC->>US: getUploadStatus(uploadId)
    US->>ST: getSession(uploadId)
    ST->>FS: Read session.json
    FS-->>ST: UploadSession
    ST-->>US: UploadSession
    US-->>UC: UploadStatusResponse
    UC-->>F: 200 JSON response
    F->>F: Build Set(receivedChunks)
    F->>F: Skip already uploaded chunk indexes
```

### 10.5 Resume Upload Continuation

```mermaid
sequenceDiagram
    participant U as User
    participant F as Frontend
    participant LS as localStorage
    participant UC as UploadController
    participant US as UploadService
    participant ST as UploadStorage

    U->>F: Re-select same file
    F->>LS: Load saved upload metadata
    LS-->>F: uploadId, filename, size
    F->>UC: GET /upload/{uploadId}/status
    UC->>US: getUploadStatus(uploadId)
    US->>ST: getSession(uploadId)
    ST-->>US: UploadSession
    US-->>UC: UploadStatusResponse(receivedChunks)
    UC-->>F: 200 JSON response
    loop Missing chunk only
        F->>UC: POST /upload/{uploadId}/chunk/{index}
        UC->>US: storeChunk(...)
        US->>ST: writeChunk/saveSession
        ST-->>US: Success
        US-->>UC: UploadChunkResponse
        UC-->>F: 200 JSON response
    end
    F->>UC: POST /upload/{uploadId}/complete
    UC->>US: completeUpload(uploadId)
    US-->>UC: CompleteUploadResponse
    UC-->>F: 200 JSON response
```

### 10.6 Manifest Retrieval

```mermaid
sequenceDiagram
    participant F as Frontend or Client
    participant DC as DownloadController
    participant US as UploadService
    participant ST as UploadStorage
    participant FS as Filesystem

    F->>DC: GET /download/{uploadId}/manifest
    DC->>US: getManifest(uploadId)
    US->>ST: getSession(uploadId)
    ST->>FS: Read session.json
    FS-->>ST: UploadSession
    ST-->>US: UploadSession
    US->>US: Validate status == COMPLETED
    US->>ST: getManifest(uploadId)
    ST->>FS: Read manifest.json
    FS-->>ST: UploadManifest
    ST-->>US: UploadManifest
    US-->>DC: UploadManifest
    DC-->>F: 200 JSON response
```

### 10.7 File Download

```mermaid
sequenceDiagram
    participant F as Frontend or Client
    participant DC as DownloadController
    participant US as UploadService
    participant ST as UploadStorage
    participant FS as Filesystem

    F->>DC: GET /download/{uploadId}/file
    DC->>US: downloadFile(uploadId)
    US->>ST: getSession(uploadId)
    ST->>FS: Read session.json
    FS-->>ST: UploadSession
    ST-->>US: UploadSession
    US->>US: Validate status == COMPLETED
    US->>ST: getManifest(uploadId)
    ST->>FS: Read manifest.json
    FS-->>ST: UploadManifest
    ST-->>US: UploadManifest
    loop For each chunk in manifest order
        US->>ST: readChunk(uploadId, index)
        ST->>FS: Read chunks/{index}.part
        FS-->>ST: Chunk bytes
        ST-->>US: Chunk bytes
        US->>US: Append bytes to output stream
    end
    US-->>DC: Final file bytes
    DC-->>F: 200 file download response
```

---

## 11. Frontend State Model

The frontend uses browser `localStorage` for lightweight client-side continuity.

Keys:

- active upload metadata
- last completed upload metadata

Used for:

- reconnecting to in-progress uploads
- remembering the last downloadable upload

This is client convenience state, not the source of truth.

The source of truth for upload state is the backend `session.json`.

---

## 12. Current Strengths

- clear separation of controller, service, and storage concerns
- durable chunk/session storage for single-node execution
- manifest-based completion model
- resumable uploads without introducing a DB yet
- simple download reconstruction path
- easy local inspectability for debugging

---

## 13. Current Limitations

### File download is memory-based

The current download path assembles the full file into memory before returning it.

Good enough now, but not ideal for very large files.

Future improvement:

- stream chunk-by-chunk directly to the HTTP response

### No database yet

Metadata is stored on disk only.

Future DB use cases:

- querying uploads by user/status
- multi-instance coordination
- analytics and auditability

### Chunk upload is not idempotent

Re-uploading an already uploaded chunk currently conflicts.

Possible future improvement:

- allow safe repeated chunk upload when bytes match

### No cleanup lifecycle

Old uploads remain on disk until manually deleted.

Future improvement:

- cleanup and retention policies

### Single-node storage assumption

The current design assumes the same backend node handles the upload lifecycle and has access to the same filesystem.

---

## 14. Future Evolution Path

The current architecture can evolve naturally into:

1. Resume hardening
2. Chunk processing pipeline
3. Deduplication index
4. Streaming download
5. Metadata DB
6. Object storage for chunks
7. Multi-node execution model

Likely future architecture split:

- metadata in a DB
- chunk binaries in object storage
- service layer mostly unchanged

---

## 15. Summary

Chunkflow currently implements a clean chunked-upload architecture built around:

- upload sessions
- persisted chunk files
- manifest generation
- resumability
- file reconstruction

The most important design decision so far is the separation between:

- API layer
- workflow/service layer
- storage layer

That boundary is what will make the next features practical rather than chaotic.
