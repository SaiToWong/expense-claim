import React, { useRef, useState } from 'react';

export function AttachmentUploadPanel({ uploading, taskStatus, onUpload, disabled }: { uploading?: boolean; taskStatus?: string | null; onUpload: (file: File) => Promise<void>; disabled?: boolean; }) {
  const inputRef = useRef<HTMLInputElement | null>(null);
  const [localError, setLocalError] = useState<string | null>(null);

  const handleChange: React.ChangeEventHandler<HTMLInputElement> = async e => {
    const file = e.target.files?.[0];
    if (!file) return;
    try {
      setLocalError(null);
      await onUpload(file);
    } catch (err) {
      setLocalError(err instanceof Error ? err.message : 'Upload failed');
    } finally {
      e.target.value = '';
    }
  };

  return (
    <div className="card stack">
      <div>
        <div style={{ fontWeight: 700 }}>Attachment Upload</div>
        <div className="small">Upload invoice, receipt, PDF, image, or supporting documents.</div>
      </div>
      <div className="row">
        <button className="primary" disabled={uploading || disabled} onClick={() => inputRef.current?.click()}>{uploading ? 'Uploading...' : 'Upload and analyze'}</button>
        <span className="small">Task status: {taskStatus ?? 'IDLE'}</span>
      </div>
      {disabled && <div className="notice warn">Attachments are locked for the current claim status.</div>}
      <input ref={inputRef} type="file" hidden onChange={handleChange} accept=".pdf,.png,.jpg,.jpeg,.doc,.docx,.txt,.csv" disabled={disabled} />
      {localError && <div className="notice err">{localError}</div>}
    </div>
  );
}
