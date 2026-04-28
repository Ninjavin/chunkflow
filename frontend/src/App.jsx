import { useState } from "react";

const BACKEND_URL = "http://localhost:8080";
const STORAGE_KEY = "chunkflow-active-upload";
const COMPLETED_KEY = "chunkflow-last-completed-upload";

export default function App() {
  const [file, setFile] = useState(null);
  const [status, setStatus] = useState("");

  const handleFileChange = (e) => {
    if (e.target.files && e.target.files[0]) {
      setFile(e.target.files[0]);
      setStatus("");
    }
  };

  const handleFileUpload = async () => {
    if (!file) return;

    try {
      let uploadId;
      let chunkSize;
      let receivedChunks = [];

      const savedUpload = loadSavedUpload();

      if (
        savedUpload &&
        savedUpload.filename === file.name &&
        savedUpload.size === file.size
      ) {
        setStatus("Found previous upload. Fetching status...");

        const statusResponse = await fetch(
          `${BACKEND_URL}/upload/${savedUpload.uploadId}/status`,
        );

        if (statusResponse.ok) {
          const statusData = await statusResponse.json();

          if (statusData.status === "COMPLETED") {
            saveCompletedUpload({
              uploadId: statusData.uploadId,
              filename: statusData.filename,
            });
            setStatus("This file is already fully uploaded.");
            clearSavedUpload();
            return;
          }

          uploadId = statusData.uploadId;
          chunkSize = statusData.chunkSize;
          receivedChunks = statusData.receivedChunks || [];
        } else {
          clearSavedUpload();
        }
      }

      if (!uploadId) {
        setStatus("Initializing upload...");

        const initResponse = await fetch(`${BACKEND_URL}/upload/init`, {
          method: "POST",
          headers: {
            "Content-Type": "application/json",
          },
          body: JSON.stringify({
            filename: file.name,
            size: file.size,
          }),
        });

        if (!initResponse.ok) {
          throw new Error(`Init failed: ${initResponse.status}`);
        }

        const initData = await initResponse.json();
        uploadId = initData.uploadId;
        chunkSize = initData.chunkSize;
        receivedChunks = [];

        saveUpload({
          uploadId,
          filename: file.name,
          size: file.size,
        });
      }

      const receivedChunkSet = new Set(receivedChunks);
      const totalChunks = Math.ceil(file.size / chunkSize);

      for (let index = 0; index < totalChunks; index++) {
        if (receivedChunkSet.has(index)) {
          continue;
        }

        const start = index * chunkSize;
        const end = Math.min(start + chunkSize, file.size);
        const chunk = file.slice(start, end);

        setStatus(`Uploading chunk ${index + 1} of ${totalChunks}...`);

        const chunkResponse = await fetch(
          `${BACKEND_URL}/upload/${uploadId}/chunk/${index}`,
          {
            method: "POST",
            headers: {
              "Content-Type": "application/octet-stream",
            },
            body: chunk,
          },
        );

        if (!chunkResponse.ok) {
          throw new Error(`Chunk ${index} failed: ${chunkResponse.status}`);
        }
      }

      setStatus("Completing upload...");

      const completeResponse = await fetch(
        `${BACKEND_URL}/upload/${uploadId}/complete`,
        {
          method: "POST",
        },
      );

      if (!completeResponse.ok) {
        throw new Error(`Complete failed: ${completeResponse.status}`);
      }

      const completeData = await completeResponse.json();
      clearSavedUpload();
      saveCompletedUpload({
        uploadId,
        filename: file.name,
      });
      setStatus(`Upload complete. Manifest: ${completeData.manifestPath}`);
    } catch (error) {
      console.error(error);
      setStatus(error.message || "Upload failed");
    }
  };

  const handleDownload = () => {
    const completed = loadCompletedUpload();
    if (!completed) {
      setStatus("No completed upload available to download.");
      return;
    }

    window.open(`${BACKEND_URL}/download/${completed.uploadId}/file`, "_blank");
  };

  const handleManifest = () => {
    const completed = loadCompletedUpload();
    if (!completed) {
      setStatus("No completed upload available to inspect.");
      return;
    }

    window.open(
      `${BACKEND_URL}/download/${completed.uploadId}/manifest`,
      "_blank",
    );
  };

  function saveUpload(upload) {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(upload));
  }

  function loadSavedUpload() {
    const value = localStorage.getItem(STORAGE_KEY);
    return value ? JSON.parse(value) : null;
  }

  function clearSavedUpload() {
    localStorage.removeItem(STORAGE_KEY);
  }

  function saveCompletedUpload(upload) {
    localStorage.setItem(COMPLETED_KEY, JSON.stringify(upload));
  }

  function loadCompletedUpload() {
    const value = localStorage.getItem(COMPLETED_KEY);
    return value ? JSON.parse(value) : null;
  }

  return (
    <main className="app-shell">
      <section className="card">
        <h3 className="eyebrow" style={{ marginBottom: "2rem" }}>
          Chunkflow React App
        </h3>

        <input
          type="file"
          onChange={handleFileChange}
          style={{ marginBottom: "2rem" }}
        />

        {file && (
          <div style={{ marginBottom: "2rem", fontSize: "0.75rem" }}>
            <p>File Name : {file.name}</p>
            <p>Size : {file.size}</p>
          </div>
        )}

        <button onClick={handleFileUpload} disabled={!file}>
          Upload / Resume
        </button>

        <button onClick={handleManifest} style={{ marginLeft: "1rem" }}>
          View Manifest
        </button>

        <button onClick={handleDownload} style={{ marginLeft: "1rem" }}>
          Download File
        </button>

        {status && (
          <p style={{ marginTop: "1rem", fontSize: "0.85rem" }}>{status}</p>
        )}
      </section>
    </main>
  );
}
