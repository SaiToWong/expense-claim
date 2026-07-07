import React, { useMemo, useState } from 'react';
import { completeClaim, getAccountsClaim, listAccountsClaims, saveVoucher } from '../api/claimWorkflowApi';
import { toUserMessage } from '../api/httpClient';
import { ClaimWorkflowHistorySection } from '../components/ClaimWorkflowHistorySection';
import { DraftField } from '../components/DraftField';
import { DraftValidationSummary } from '../components/DraftValidationSummary';
import { FormErrorBanner, FormSuccessBanner } from '../components/FormErrorBanner';
import { useClaimQueue } from '../hooks/useClaimQueue';
import { ValidationSummary, VoucherLineInput } from '../types/claimWorkflow.types';
import { fmtTime } from '../utils/format';
import { validateVoucherHeaderField } from '../utils/draftValidation';

export function AccountsPage({ initialClaimId, onChanged }: { initialClaimId?: number; onChanged?: () => Promise<void> | void; }) {
  const [voucherHeader, setVoucherHeader] = useState<Record<string, unknown>>({});
  const [lines, setLines] = useState<VoucherLineInput[]>([]);
  const [voucherValidation, setVoucherValidation] = useState<ValidationSummary | undefined>(undefined);
  const [acting, setActing] = useState(false);
  const [message, setMessage] = useState<string | null>(null);
  const [headerFieldErrors, setHeaderFieldErrors] = useState<Record<string, string>>({});

  const {
    queue, selectedId, setSelectedId, detail,
    loading, detailLoading, error, detailError, setError, refreshAll, reloadDetail, beginDetailLoad,
  } = useClaimQueue({
    initialClaimId,
    listClaims: listAccountsClaims,
    loadDetail: getAccountsClaim,
    queueErrorMessage: 'Failed to load accounts queue',
    detailErrorMessage: 'Failed to load accounts detail',
    onDetailLoaded: data => {
      setVoucherHeader(data.voucher?.header ?? {});
      setLines(data.voucher?.lines?.length
        ? data.voucher.lines
        : [{ accountCode: '', costCenter: '', taxCode: '', description: '', amount: '' }]);
      setVoucherValidation(data.voucherValidation);
      setHeaderFieldErrors({});
    },
  });

  const snapshotEntries = useMemo(
    () => detail ? Object.entries(detail.approvedSnapshot ?? {}) : [],
    [detail],
  );
  const accountsEditable = detail?.permissions?.accountsEditable ?? detail?.status === 'APPROVED';
  const readOnlyReview = !!detail && !accountsEditable;

  const reviewStatusMessage = (() => {
    if (!detail) return null;
    if (detail.status === 'COMPLETED' || detail.permissions?.completedLocked) {
      return 'This claim has been completed and is available for read-only review.';
    }
    return 'Voucher editing is locked for this claim.';
  })();

  const syncHeaderFieldError = (fieldKey: string, header: Record<string, unknown>) => {
    const message = validateVoucherHeaderField(fieldKey, header);
    setHeaderFieldErrors(prev => {
      const next = { ...prev };
      if (message) next[fieldKey] = message;
      else delete next[fieldKey];
      return next;
    });
  };

  const updateHeader = (key: string, value: unknown) => {
    setVoucherHeader(prev => {
      const next = { ...prev, [key]: value };
      if (headerFieldErrors[key]) {
        window.queueMicrotask(() => syncHeaderFieldError(key, next));
      }
      return next;
    });
  };

  const validateVoucherHeaderBeforeSave = () => {
    const keys = ['voucherNo', 'postingDate'];
    const errors: Record<string, string> = {};
    for (const key of keys) {
      const message = validateVoucherHeaderField(key, voucherHeader);
      if (message) errors[key] = message;
    }
    setHeaderFieldErrors(errors);
    return Object.values(errors);
  };

  const updateLine = (index: number, key: keyof VoucherLineInput, value: unknown) =>
    setLines(prev => prev.map((line, i) => i === index ? { ...line, [key]: value } : line));
  const addLine = (e: React.MouseEvent) => {
    e.preventDefault();
    setLines(prev => [...prev, { accountCode: '', costCenter: '', taxCode: '', description: '', amount: '' }]);
  };
  const removeLine = (index: number, e: React.MouseEvent) => {
    e.preventDefault();
    setLines(prev => prev.filter((_, i) => i !== index));
  };

  const handleSaveVoucher = async () => {
    if (!detail) return;
    const headerErrors = validateVoucherHeaderBeforeSave();
    if (headerErrors.length > 0) {
      setError(headerErrors.join(' '));
      setMessage(null);
      return;
    }
    setActing(true); setError(null); setMessage(null);
    beginDetailLoad();
    try {
      await saveVoucher(detail.claimId, detail.version, voucherHeader, lines);
      setMessage('Voucher saved');
      await refreshAll();
      await onChanged?.();
    } catch (e) {
      setError(toUserMessage(e, 'Failed to save voucher'));
      reloadDetail();
    } finally {
      setActing(false);
    }
  };

  const handleComplete = async () => {
    if (!detail) return;
    const headerErrors = validateVoucherHeaderBeforeSave();
    if (headerErrors.length > 0) {
      setError(headerErrors.join(' '));
      setMessage(null);
      return;
    }
    setActing(true); setError(null); setMessage(null);
    beginDetailLoad();
    try {
      const saveRes = await saveVoucher(detail.claimId, detail.version, voucherHeader, lines);
      if (saveRes.validationSummary?.hasErrors) {
        setError('Cannot complete claim until voucher validation errors are resolved.');
        await refreshAll();
        return;
      }
      await completeClaim(detail.claimId, saveRes.version);
      setMessage('Claim completed');
      await refreshAll();
      await onChanged?.();
    } catch (e) {
      setError(toUserMessage(e, 'Failed to complete claim'));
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
              <div style={{ fontWeight: 700 }}>Accounts Queue</div>
              <div className="small">Approved and completed claims</div>
            </div>
            <button type="button" className="secondary" onClick={() => void refreshAll()} disabled={loading}>Refresh</button>
          </div>
          {loading && <div className="small">Loading queue...</div>}
          {!loading && queue.length === 0 && (
            <div className="claim-list-empty">No approved claims in accounts queue.</div>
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
                    <td>{item.claimNo}<div className="small">Approved: {fmtTime(item.approvedAt)}</div></td>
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
                <div style={{ fontWeight: 600, marginBottom: 8 }}>Select a claim to process</div>
                <div className="small">Choose an approved claim from the accounts queue.</div>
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
                  <div className="small">Work from approved snapshot, not applicant live form</div>
                </div>
                <span className="badge badge-status">{detail.status}</span>
              </div>
              <div className="small">Approved: {fmtTime(detail.approvedAt)} · Completed: {fmtTime(detail.completedAt)}</div>
              {readOnlyReview && reviewStatusMessage && (
                <div className="notice">{reviewStatusMessage}</div>
              )}
              <DraftValidationSummary errors={voucherValidation?.errors ?? []} warnings={voucherValidation?.warnings ?? []} />
              <div className="card stack">
                <div style={{ fontWeight: 700 }}>Approved Snapshot</div>
                <div className="fields">
                  {snapshotEntries.map(([key, value]) => (
                    <div key={key} className="field">
                      <label>{key}</label>
                      <div className="readonly-box">{String(value ?? '') || '-'}</div>
                    </div>
                  ))}
                </div>
              </div>
              <div className="card stack">
                <div style={{ fontWeight: 700 }}>Voucher Header</div>
                <div className="fields">
                  <DraftField label="Voucher No" error={headerFieldErrors.voucherNo}>
                    <input className={headerFieldErrors.voucherNo ? 'field-invalid' : undefined} value={String(voucherHeader.voucherNo ?? '')} onChange={e => updateHeader('voucherNo', e.target.value)} onBlur={() => syncHeaderFieldError('voucherNo', voucherHeader)} disabled={!accountsEditable} />
                  </DraftField>
                  <DraftField label="Posting Date" error={headerFieldErrors.postingDate}>
                    <input className={headerFieldErrors.postingDate ? 'field-invalid' : undefined} value={String(voucherHeader.postingDate ?? '')} onChange={e => updateHeader('postingDate', e.target.value)} onBlur={() => syncHeaderFieldError('postingDate', voucherHeader)} disabled={!accountsEditable} />
                  </DraftField>
                  <div className="field"><label>Company Code</label><input value={String(voucherHeader.companyCode ?? '')} onChange={e => updateHeader('companyCode', e.target.value)} disabled={!accountsEditable} /></div>
                  <div className="field"><label>Currency</label><input value={String(voucherHeader.currency ?? '')} onChange={e => updateHeader('currency', e.target.value)} disabled={!accountsEditable} /></div>
                  <div className="field"><label>Reference</label><input value={String(voucherHeader.reference ?? '')} onChange={e => updateHeader('reference', e.target.value)} disabled={!accountsEditable} /></div>
                </div>
              </div>
              <div className="card stack">
                <div className="between">
                  <div style={{ fontWeight: 700 }}>Voucher Lines</div>
                  <button type="button" className="secondary" onClick={addLine} disabled={!accountsEditable}>Add Line</button>
                </div>
                {lines.map((line, index) => (
                  <div key={index} className="voucher-line">
                    <div className="fields">
                      <div className="field"><label>Account Code</label><input value={String(line.accountCode ?? '')} onChange={e => updateLine(index, 'accountCode', e.target.value)} disabled={!accountsEditable} /></div>
                      <div className="field"><label>Cost Center</label><input value={String(line.costCenter ?? '')} onChange={e => updateLine(index, 'costCenter', e.target.value)} disabled={!accountsEditable} /></div>
                      <div className="field"><label>Tax Code</label><input value={String(line.taxCode ?? '')} onChange={e => updateLine(index, 'taxCode', e.target.value)} disabled={!accountsEditable} /></div>
                      <div className="field"><label>Amount</label><input value={String(line.amount ?? '')} onChange={e => updateLine(index, 'amount', e.target.value)} disabled={!accountsEditable} /></div>
                    </div>
                    <div className="field">
                      <label>Description</label>
                      <textarea value={String(line.description ?? '')} onChange={e => updateLine(index, 'description', e.target.value)} disabled={!accountsEditable} />
                    </div>
                    <button type="button" className="danger" onClick={e => removeLine(index, e)} disabled={lines.length <= 1 || !accountsEditable}>Remove Line</button>
                  </div>
                ))}
              </div>
              {!readOnlyReview && (
                <div className="row">
                  <button type="button" className="primary" onClick={() => void handleSaveVoucher()} disabled={acting}>Save Voucher</button>
                  <button type="button" className="secondary" onClick={() => void handleComplete()} disabled={acting || !!voucherValidation?.hasErrors}>Complete Claim</button>
                </div>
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
