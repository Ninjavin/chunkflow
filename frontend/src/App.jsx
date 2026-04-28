import { useState } from "react";

const BACKEND_URL = "http://localhost:8080";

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
        throw new Error(`Init failed : ${initResponse.status}`);
      }

      const initData = await initResponse.json();
      console.log("Init Data : ", initData);
      const { uploadId, chunkSize } = initData;

      const totalChunks = Math.ceil(file.size / chunkSize);

      for (let index = 0; index < totalChunks; index++) {
        const start = index * chunkSize;
        const end = Math.min(start + chunkSize, file.size);
        const chunk = file.slice(start, end);

        setStatus(`Uploading chunk ${index + 1} of ${totalChunks}...`);

        const chunkResponse = await fetch(
          `${BACKEND_URL}/upload/${uploadId}/chunk/${index}`,
          {
            method: "POST",
            headers: { "Content-Type": "application/octet-stream" },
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
        { method: "POST" },
      );

      if (!completeResponse.ok) {
        throw new Error(`Complete failed: ${completeResponse.status}`);
      }

      const completeData = await completeResponse.json();
      setStatus(`Upload complete. Manifest: ${completeData.manifestPath}`);
      console.log("Complete response:", completeData);
    } catch (error) {
      console.error(error);
      setStatus(error.message || "Upload failed");
    }
  };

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
          Upload
        </button>

        {status && (
          <p style={{ marginTop: "1rem", fontSize: "0.85rem" }}>{status}</p>
        )}
      </section>
    </main>
  );
}
