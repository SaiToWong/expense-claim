import React, { useMemo } from 'react';
import { ActionLogItem } from '../types/claimWorkflow.types';
import { fmtTime } from '../utils/format';
import { translateBackendMessage } from '../utils/errorMessages';

const ACTION_LABELS: Record<string, string> = {
  SAVE_VOUCHER: 'Voucher Saved',
  SAVE_DRAFT: 'Draft Saved',
  APPROVE: 'Approved',
  SUBMIT: 'Submitted',
  ATTACHMENT_UPLOAD: 'File Uploaded',
  ANALYSIS_ACCEPTED: 'AI Analysis Applied',
  ATTACHMENT_DELETE: 'File Removed',
  RETURN: 'Returned',
  COMPLETE: 'Completed',
  CREATE_CLAIM: 'Claim Created',
  APPLY_SUGGESTIONS: 'AI Suggestions Applied',
  BOOTSTRAP_DEMO_CLAIM: 'Demo Claim Created',
};

const HIDDEN_DETAIL_KEYS = new Set([
  'taskId',
  'requestId',
  'attachmentId',
  'attachmentIds',
  'analysisRunId',
]);

const CONSUMED_DETAIL_KEYS = new Set([
  'errors',
  'warnings',
  'errorMessage',
  'warningMessage',
  'errorCount',
  'warningCount',
  'hasErrors',
]);

const NOISE_ACTION_TYPES = new Set(['SAVE_DRAFT', 'SAVE_VOUCHER']);

type DetailKind = 'info' | 'error' | 'warning';

export type DetailSegment = {
  kind: DetailKind;
  text: string;
};

function formatActionName(action: string): string {
  const normalized = action.trim().toUpperCase();
  if (ACTION_LABELS[normalized]) return ACTION_LABELS[normalized];
  return normalized
    .split('_')
    .filter(Boolean)
    .map(word => word.charAt(0) + word.slice(1).toLowerCase())
    .join(' ');
}

function formatFileSize(size: unknown): string | null {
  const bytes = Number(size);
  if (!Number.isFinite(bytes) || bytes < 0) return null;
  if (bytes < 1024) return `${bytes} B`;
  if (bytes < 1024 * 1024) return `${Math.round(bytes / 1024)} KB`;
  return `${(bytes / (1024 * 1024)).toFixed(1)} MB`;
}

function formatFileType(contentType: unknown): string | null {
  if (contentType == null) return null;
  const raw = String(contentType).trim();
  if (!raw) return null;
  const subtype = raw.split('/').pop()?.split(';')[0]?.trim();
  if (!subtype) return raw.toUpperCase();
  if (subtype.includes('pdf')) return 'PDF';
  if (subtype.includes('jpeg') || subtype === 'jpg') return 'JPEG';
  if (subtype.includes('png')) return 'PNG';
  if (subtype.includes('spreadsheet') || subtype.includes('excel')) return 'Excel';
  if (subtype.includes('word')) return 'Word';
  return subtype.toUpperCase();
}

function isSystemIdKey(key: string): boolean {
  if (HIDDEN_DETAIL_KEYS.has(key)) return true;
  return /Id(s)?$/i.test(key);
}

function shouldHideDetailEntry(key: string, value: unknown): boolean {
  if (CONSUMED_DETAIL_KEYS.has(key) || isSystemIdKey(key)) return true;
  if (value === false || value === 0 || value === '0') return true;
  if (value === null || value === undefined || value === '') return true;
  if (Array.isArray(value) && value.length === 0) return true;
  return false;
}

function normalizeMessages(value: unknown): string[] {
  if (value == null) return [];
  if (typeof value === 'string') {
    const text = value.trim();
    return text ? [translateBackendMessage(text)] : [];
  }
  if (Array.isArray(value)) {
    return value
      .map(item => {
        if (typeof item === 'string') {
          const text = item.trim();
          return text ? translateBackendMessage(text) : '';
        }
        return String(item ?? '').trim();
      })
      .filter(Boolean);
  }
  const text = String(value).trim();
  return text ? [text] : [];
}

function appendUniqueMessages(segments: DetailSegment[], kind: DetailKind, messages: string[]) {
  const seen = new Set(segments.filter(segment => segment.kind === kind).map(segment => segment.text));
  for (const text of messages) {
    if (seen.has(text)) continue;
    seen.add(text);
    segments.push({ kind, text });
  }
}

function formatDetailValue(key: string, value: unknown): DetailSegment | null {
  if (key === 'size') {
    const text = formatFileSize(value);
    return text ? { kind: 'info', text } : null;
  }
  if (key === 'contentType') {
    const text = formatFileType(value);
    return text ? { kind: 'info', text } : null;
  }
  if (key === 'applied') {
    const count = Number(value);
    if (!Number.isFinite(count) || count <= 0) return null;
    return { kind: 'info', text: `${count} field${count === 1 ? '' : 's'} updated` };
  }
  if (key === 'skipped') {
    const count = Number(value);
    if (!Number.isFinite(count) || count <= 0) return null;
    return { kind: 'info', text: `${count} field${count === 1 ? '' : 's'} skipped` };
  }
  if (typeof value === 'boolean') {
    if (!value) return null;
    const text = key.replace(/([A-Z])/g, ' $1').replace(/^./, s => s.toUpperCase());
    return { kind: 'info', text };
  }
  if (Array.isArray(value)) {
    const items = value.map(item => String(item ?? '')).filter(Boolean);
    return items.length ? { kind: 'info', text: items.join(', ') } : null;
  }
  if (typeof value === 'object') {
    return null;
  }
  const text = String(value).trim();
  return text ? { kind: 'info', text } : null;
}

function appendValidationFallbacks(record: Record<string, unknown>, segments: DetailSegment[]) {
  const hasErrors = segments.some(segment => segment.kind === 'error');
  const hasWarnings = segments.some(segment => segment.kind === 'warning');

  if (!hasErrors) {
    const errorCount = Number(record.errorCount);
    if (Number.isFinite(errorCount) && errorCount > 0) {
      segments.push({
        kind: 'error',
        text: `${errorCount} validation error${errorCount === 1 ? '' : 's'}`,
      });
    } else if (record.hasErrors === true) {
      segments.push({ kind: 'error', text: 'Validation errors present' });
    }
  }

  if (!hasWarnings) {
    const warningCount = Number(record.warningCount);
    if (Number.isFinite(warningCount) && warningCount > 0) {
      segments.push({
        kind: 'warning',
        text: `${warningCount} warning${warningCount === 1 ? '' : 's'}`,
      });
    }
  }
}

export function formatDetails(details: unknown, actionType?: string): DetailSegment[] {
  if (details == null) return [];
  if (typeof details === 'string') {
    const text = details.trim();
    return text ? [{ kind: 'info', text }] : [];
  }
  if (typeof details !== 'object') {
    const text = String(details).trim();
    return text ? [{ kind: 'info', text }] : [];
  }

  const record = details as Record<string, unknown>;
  const normalizedAction = actionType?.trim().toUpperCase();
  const segments: DetailSegment[] = [];

  appendUniqueMessages(segments, 'error', normalizeMessages(record.errors ?? record.errorMessage));
  appendUniqueMessages(segments, 'warning', normalizeMessages(record.warnings ?? record.warningMessage));

  if (normalizedAction === 'ATTACHMENT_UPLOAD') {
    const uploadInfo: DetailSegment[] = [];
    const size = formatFileSize(record.size);
    const type = formatFileType(record.contentType);
    if (size) uploadInfo.push({ kind: 'info', text: size });
    if (type) uploadInfo.push({ kind: 'info', text: type });
    return [...uploadInfo, ...segments];
  }

  for (const [key, value] of Object.entries(record)) {
    if (shouldHideDetailEntry(key, value)) continue;
    const segment = formatDetailValue(key, value);
    if (segment) segments.push(segment);
  }

  appendValidationFallbacks(record, segments);
  return segments;
}

function isNoiseEvent(item: ActionLogItem, segments: DetailSegment[]): boolean {
  if (item.actionComment?.trim()) return false;
  if (segments.length > 0) return false;
  return NOISE_ACTION_TYPES.has(item.actionType.trim().toUpperCase());
}

function filterHistoryItems(items: ActionLogItem[]): Array<{ item: ActionLogItem; segments: DetailSegment[] }> {
  const enriched = items.map(item => ({
    item,
    segments: formatDetails(item.payload, item.actionType),
  }));

  return enriched.filter(entry => !isNoiseEvent(entry.item, entry.segments));
}

function HistoryDetailsCell({ segments }: { segments: DetailSegment[] }) {
  if (!segments.length) return <>-</>;

  return (
    <div className="history-detail-segments">
      {segments.map((segment, index) => (
        <div
          key={`${segment.kind}-${index}-${segment.text}`}
          className={`history-detail-segment history-detail-${segment.kind}`}
        >
          {segment.text}
        </div>
      ))}
    </div>
  );
}

export function ActionHistoryPanel({ items }: { items?: ActionLogItem[] }) {
  const history = items ?? [];
  const visibleHistory = useMemo(() => filterHistoryItems(history), [history]);

  return (
    <section className="card stack page-full-width history-panel" aria-label="Workflow History">
      <div className="between">
        <div>
          <div style={{ fontWeight: 700 }}>Workflow History</div>
          <div className="small">Audit trail of workflow and attachment actions</div>
        </div>
        <span className="badge badge-status">{visibleHistory.length} events</span>
      </div>

      {!visibleHistory.length && <div className="small muted">No history yet.</div>}

      {visibleHistory.length > 0 && (
        <div className="history-table-wrap">
          <table className="table history-table">
            <thead>
              <tr>
                <th>Time</th>
                <th>Action</th>
                <th>Actor</th>
                <th>Comment</th>
                <th>Details</th>
              </tr>
            </thead>
            <tbody>
              {visibleHistory.map(({ item, segments }) => (
                <tr key={item.id}>
                  <td className="history-time">{fmtTime(item.createdAt)}</td>
                  <td><span className="history-action">{formatActionName(item.actionType)}</span></td>
                  <td>{item.actor || '-'}</td>
                  <td>{item.actionComment || '-'}</td>
                  <td className="history-details">
                    <HistoryDetailsCell segments={segments} />
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </section>
  );
}
