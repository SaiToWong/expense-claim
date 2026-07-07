import React, { useMemo, useState } from 'react';
import { AttachmentItemResponse } from '../types/claimAnalysis.types';

export function AttachmentListPanel(props: {
  attachments: AttachmentItemResponse[];
  loading?: boolean;
  disabled?: boolean;
  onRefresh: () => Promise<void> | void;
  onDelete: (attachmentId: number) => Promise<void>;
  onReanalyze: (attachmentIds: number[]) => Promise<void>;
}) {
  const { attachments, loading, disabled, onRefresh, onDelete, onReanalyze } = props;
  const isLocked = !!disabled;
  const [selected, setSelected] = useState<Record<number, boolean>>({});
  const [busyDeleteId, setBusyDeleteId] = useState<number | null>(null);
  const selectedIds = useMemo(() => Object.entries(selected).filter(([, v]) => v).map(([k]) => Number(k)), [selected]);

  const toggle = (id: number) => {
    if (isLocked) return;
    setSelected(prev => ({ ...prev, [id]: !prev[id] }));
  };
  const toggleAll = () => {
    if (isLocked) return;
    if (selectedIds.length === attachments.length) {
      setSelected({});
      return;
    }
    const all: Record<number, boolean> = {};
    attachments.forEach(item => { all[item.attachmentId] = true; });
    setSelected(all);
  };

  const emptyColSpan = isLocked ? 5 : 6;

  return (
    <div className="card stack">
      <div className="between">
        <div>
          <div style={{ fontWeight: 700 }}>Attachments</div>
          <div className="small">Select attachments to reanalyze or delete bad uploads.</div>
        </div>
        <div className="row">
          <button type="button" className="secondary" onClick={() => void onRefresh()} disabled={loading}>Refresh</button>
          <button type="button" className="secondary" onClick={() => void onReanalyze(selectedIds)} disabled={!selectedIds.length || isLocked}>Reanalyze selected</button>
        </div>
      </div>
      {isLocked && <div className="notice warn">Attachment mutation is locked for the current claim status.</div>}
      <table className="table">
        <thead>
          <tr>
            {!isLocked && (
              <th className="checkbox-col">
                <input
                  type="checkbox"
                  checked={attachments.length > 0 && selectedIds.length === attachments.length}
                  onChange={toggleAll}
                />
              </th>
            )}
            <th>File</th>
            <th>Type</th>
            <th>Size</th>
            <th>Uploaded</th>
            <th></th>
          </tr>
        </thead>
        <tbody>
          {attachments.map(item => (
            <tr key={item.attachmentId}>
              {!isLocked && (
                <td className="checkbox-col">
                  <input
                    type="checkbox"
                    checked={!!selected[item.attachmentId]}
                    onChange={() => toggle(item.attachmentId)}
                  />
                </td>
              )}
              <td>
                <div>{item.fileName}</div>
                <div className="small">{item.contentType}</div>
              </td>
              <td>{item.attachmentType}</td>
              <td>{Math.round(item.fileSize / 1024)} KB</td>
              <td>{item.uploadedAt ? new Date(item.uploadedAt).toLocaleString() : '-'}</td>
              <td>
                <button
                  type="button"
                  className="danger"
                  disabled={busyDeleteId === item.attachmentId || isLocked}
                  onClick={async () => {
                    if (!window.confirm(`Delete ${item.fileName}?`)) return;
                    setBusyDeleteId(item.attachmentId);
                    try { await onDelete(item.attachmentId); } finally { setBusyDeleteId(null); }
                  }}
                >
                  {busyDeleteId === item.attachmentId ? 'Deleting...' : 'Delete'}
                </button>
              </td>
            </tr>
          ))}
          {!attachments.length && (
            <tr><td colSpan={emptyColSpan} className="muted">No attachments yet.</td></tr>
          )}
        </tbody>
      </table>
    </div>
  );
}
