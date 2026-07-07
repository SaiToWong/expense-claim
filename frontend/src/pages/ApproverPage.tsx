import React, { useMemo, useState } from 'react';
import { approveClaim, getApproverClaim, listApproverClaims, returnClaim } from '../api/claimWorkflowApi';
import { toUserMessage } from '../api/httpClient';
import { ClaimWorkflowHistorySection } from '../components/ClaimWorkflowHistorySection';
import { DraftValidationSummary } from '../components/DraftValidationSummary';
import { FormErrorBanner, FormSuccessBanner } from '../components/FormErrorBanner';
import { useClaimQueue } from '../hooks/useClaimQueue';
import { fmtTime } from '../utils/format';

export function ApproverPage({ initialClaimId, onChanged }: { initialClaimId?: number; onChanged?: () => Promise<void> | void; }) {
  const {
    queue, selectedId, setSelectedId, detail, loading, detailLoading,
    error, detailError, setError, refreshAll, reloadDetail, beginDetailLoad,
  } = useClaimQueue({
    initialClaimId,
    listClaims: listApproverClaims,
    loadDetail: getApproverClaim,
    queueErrorMessage: 'Failed to load approver queue',
    detailErrorMessage: 'Failed to load claim detail',
  });

  const [acting, setActing] = useState(false);
  const [reason, setReason] = useState('');
  const [message, setMessage] = useState<string | null>(null);

  const summaryEntries = useMemo(
    () => detail ? Object.entries(detail.submittedSnapshot ?? {}) : [],
    [detail],
  );
  const approverActionable = detail?.permissions?.approverActionable ?? detail?.status === 'SUBMITTED';
  const validationHasErrors = detail?.snapshotValidation?.hasErrors ?? false;
  const readOnlyReview = !!detail && !approverActionable;

  const reviewStatusMessage = (() => {
    if (!detail) return null;
    switch (detail.status) {
      case 'APPROVED':
        return 'This claim has been approved and is no longer awaiting your action.';
      case 'COMPLETED':
        return 'This claim has been completed and is available for read-only review.';
      case 'RETURNED':
        return 'This claim was returned to the applicant and is no longer awaiting approval.';
      default:
        return 'This claim has already been processed.';
    }
  })();

  const handleApprove = async () => {
    if (!detail) return;
    setActing(true); setError(null); setMessage(null);
    beginDetailLoad();
    try {
      await approveClaim(detail.claimId, detail.version, reason || undefined);
      setMessage('Claim approved');
      setReason('');
      await refreshAll();
      await onChanged?.();
    } catch (e) {
      setError(toUserMessage(e, 'Failed to approve claim'));
      reloadDetail();
    } finally {
      setActing(false);
    }
  };

  const handleReturn = async () => {
    if (!detail) return;
    if (!reason.trim()) {
      setError('Return reason is required');
      return;
    }
    setActing(true); setError(null); setMessage(null);
    beginDetailLoad();
    try {
      await returnClaim(detail.claimId, detail.version, reason.trim());
      setMessage('Claim returned');
      setReason('');
      await refreshAll();
      await onChanged?.();
    } catch (e) {
      setError(toUserMessage(e, 'Failed to return claim'));
      reloadDetail();
    } finally {
      setActing(false);
    }
  };

  return (
    <div className="page-stack">
      <FormSuccessBanner message={message} />
      <FormErrorBanner message={error} />

      <div className="grid grid-master-detail">
        <div className="card stack">
          <div className="between">
            <div>
              <div style={{ fontWeight: 700 }}>Approver Queue</div>
              <div className="small">Submitted and processed claims for review</div>
            </div>
            <button type="button" className="secondary" onClick={() => void refreshAll()} disabled={loading}>Refresh</button>
          </div>
          {loading && <div className="small">Loading queue...</div>}
          {!loading && queue.length === 0 && (
            <div className="claim-list-empty">No claims available for review.</div>
          )}
          {!loading && queue.length > 0 && (
            <table className="table">
              <thead><tr><th>Claim</th><th>Applicant</th><th>Amount</th><th>Status</th></tr></thead>
              <tbody>
                {queue.map(item => (
                  <tr
                    key={item.claimId}
                    className={selectedId === item.claimId ? 'row-selected' : ''}
                    onClick={() => setSelectedId(item.claimId)}
                    style={{ cursor: 'pointer' }}
                  >
                    <td>{item.claimNo}<div className="small">{item.payeeName || '-'}</div></td>
                    <td>{item.applicantName || '-'}</td>
                    <td>{item.currency || ''} {item.amount ?? '-'}</td>
                    <td>{item.status}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
        </div>

        <div className="stack">
          {selectedId == null && (
            <div className="card detail-placeholder">
              <div>
                <div style={{ fontWeight: 600, marginBottom: 8 }}>Select a claim to review</div>
                <div className="small">Choose a submitted claim from the approver queue.</div>
              </div>
            </div>
          )}

          {selectedId != null && detailLoading && (
            <div className="card">Loading claim detail...</div>
          )}

          {selectedId != null && !detailLoading && !detail && (
            <div className="card stack">
              <div className="notice warn">
                {detailError ?? 'Claim data unavailable. The selected claim could not be loaded.'}
              </div>
            </div>
          )}

          {selectedId != null && !detailLoading && detail && (
            <div className="card stack">
              <div className="between">
                <div>
                  <div style={{ fontWeight: 700 }}>{detail.claimNo}</div>
                  <div className="small">Review submitted snapshot, not live applicant draft</div>
                </div>
                <span className="badge badge-status">{detail.status}</span>
              </div>
              <div className="small">Submitted: {fmtTime(detail.submittedAt)} · Approved: {fmtTime(detail.approvedAt)}</div>
              {readOnlyReview && reviewStatusMessage && (
                <div className="notice">{reviewStatusMessage}</div>
              )}
              {detail.returnComment && <div className="notice warn">Latest return reason: {detail.returnComment}</div>}
              <DraftValidationSummary errors={detail.snapshotValidation?.errors ?? []} warnings={detail.snapshotValidation?.warnings ?? []} />
              <div className="fields">
                {summaryEntries.map(([key, value]) => (
                  <div key={key} className="field">
                    <label>{key}</label>
                    <div className="readonly-box">{String(value ?? '') || '-'}</div>
                  </div>
                ))}
              </div>
              {!readOnlyReview && (
                <>
                  <div className="field">
                    <label>Approver Comment / Return Reason</label>
                    <textarea value={reason} onChange={e => setReason(e.target.value)} placeholder="Optional for approve, required for return" />
                  </div>
                  <div className="row">
                    <button type="button" className="primary" onClick={() => void handleApprove()} disabled={acting || validationHasErrors}>Approve</button>
                    <button type="button" className="danger" onClick={() => void handleReturn()} disabled={acting}>Return</button>
                  </div>
                  {validationHasErrors && (
                    <div className="notice warn">Approval is blocked until submitted snapshot validation errors are resolved by applicant.</div>
                  )}
                </>
              )}
            </div>
          )}
        </div>
      </div>

      <ClaimWorkflowHistorySection
        key={selectedId ?? 'none'}
        claimId={selectedId}
        loadedForClaimId={detail?.claimId}
        loading={detailLoading}
        loadError={detailError}
        items={detail?.actionHistory}
      />
    </div>
  );
}
