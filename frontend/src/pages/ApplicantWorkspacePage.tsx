import React, { useCallback, useEffect, useMemo, useState } from 'react';
import { getClaim } from '../api/bootstrapApi';
import { createNewClaim, listApplicantClaims } from '../api/claimWorkflowApi';
import { toUserMessage } from '../api/httpClient';
import { FormErrorBanner, FormSuccessBanner } from '../components/FormErrorBanner';
import { ApplicantClaimPage } from './ApplicantClaimPage';
import { ClaimQueueItemResponse, ClaimViewResponse } from '../types/claimWorkflow.types';
import { fmtTime } from '../utils/format';

function formatAmount(currency?: string, amount?: unknown): string {
  const value = amount == null || amount === '' ? '-' : String(amount);
  return `${currency ?? ''} ${value}`.trim();
}

export function ApplicantWorkspacePage() {
  const [claims, setClaims] = useState<ClaimQueueItemResponse[]>([]);
  const [selectedId, setSelectedId] = useState<number | null>(null);
  const [selectedClaim, setSelectedClaim] = useState<ClaimViewResponse | null>(null);
  const [listLoading, setListLoading] = useState(true);
  const [detailLoading, setDetailLoading] = useState(false);
  const [creating, setCreating] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [message, setMessage] = useState<string | null>(null);

  const hasActiveDraft = useMemo(
    () => claims.some(item => String(item.status).toUpperCase() === 'DRAFT'),
    [claims],
  );

  const refreshList = useCallback(async () => {
    setListLoading(true);
    setError(null);
    try {
      const data = await listApplicantClaims();
      setClaims(data);
      return data;
    } catch (e) {
      setError(toUserMessage(e, 'Failed to load your claims'));
      setClaims([]);
      return [];
    } finally {
      setListLoading(false);
    }
  }, []);

  const loadDetail = useCallback(async (claimId: number) => {
    setDetailLoading(true);
    setError(null);
    try {
      const data = await getClaim(claimId);
      setSelectedClaim(data);
      return data;
    } catch (e) {
      setError(toUserMessage(e, 'Failed to load claim detail'));
      setSelectedClaim(null);
      return null;
    } finally {
      setDetailLoading(false);
    }
  }, []);

  useEffect(() => {
    void refreshList();
  }, [refreshList]);

  useEffect(() => {
    if (selectedId == null) {
      setSelectedClaim(null);
      return;
    }
    void loadDetail(selectedId);
  }, [selectedId, loadDetail]);

  const patchSelectedClaim = (patch: Partial<ClaimViewResponse>) => {
    setSelectedClaim(prev => (prev ? { ...prev, ...patch } : prev));
  };

  const handleCreateNewDraft = async () => {
    if (hasActiveDraft) return;
    setCreating(true);
    setError(null);
    setMessage(null);
    try {
      const created = await createNewClaim();
      await refreshList();
      setSelectedId(created.claimId);
      setSelectedClaim(created);
      setMessage('New draft created. You can start filling in the form.');
    } catch (e) {
      setError(toUserMessage(e, 'Failed to create new claim'));
    } finally {
      setCreating(false);
    }
  };

  const handleSubmitted = async () => {
    await refreshList();
    setSelectedId(null);
    setSelectedClaim(null);
    setMessage('Claim submitted successfully. Select another claim from the list or create a new draft.');
  };

  const handleClaimChanged = async () => {
    if (selectedId == null) return null;
    const latest = await loadDetail(selectedId);
    if (latest) await refreshList();
    return latest;
  };

  const createDraftDisabledReason = hasActiveDraft
    ? 'Please submit or delete the current draft first'
    : undefined;

  return (
    <div className="page-stack">
      <FormSuccessBanner message={message} />
      <FormErrorBanner message={error} />

      <div className="grid grid-master-detail">
        <div className="card stack">
          <div className="between">
            <div>
              <div style={{ fontWeight: 700 }}>My Claims</div>
              <div className="small">Your expense claims across all workflow stages</div>
            </div>
            <button
              type="button"
              className="secondary"
              onClick={() => void refreshList()}
              disabled={listLoading || creating}
            >
              Refresh
            </button>
          </div>

          <button
            type="button"
            className="primary"
            onClick={() => void handleCreateNewDraft()}
            disabled={creating || hasActiveDraft}
            title={createDraftDisabledReason}
          >
            {creating ? 'Creating...' : 'Create New Draft'}
          </button>

          {listLoading && <div className="small">Loading claims...</div>}
          {!listLoading && claims.length === 0 && (
            <div className="claim-list-empty">No claims yet. Create your first draft to get started.</div>
          )}

          {!listLoading && claims.length > 0 && (
            <table className="table">
              <thead>
                <tr>
                  <th>Claim No</th>
                  <th>Date</th>
                  <th>Amount</th>
                  <th>Status</th>
                </tr>
              </thead>
              <tbody>
                {claims.map(item => (
                  <tr
                    key={item.claimId}
                    className={selectedId === item.claimId ? 'row-selected' : ''}
                    onClick={() => {
                      setMessage(null);
                      setSelectedId(item.claimId);
                    }}
                    style={{ cursor: 'pointer' }}
                  >
                    <td>
                      <div>{item.claimNo}</div>
                      <div className="small">{item.purpose || item.payeeName || '-'}</div>
                    </td>
                    <td className="small">{fmtTime(item.updatedAt ?? item.submittedAt)}</td>
                    <td>{formatAmount(item.currency, item.amount)}</td>
                    <td><span className="badge badge-status">{item.status}</span></td>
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
                <div style={{ fontWeight: 600, marginBottom: 8 }}>Select a claim to view details</div>
                <div className="small">Choose an item from My Claims, or create a new draft to begin.</div>
              </div>
            </div>
          )}

          {selectedId != null && detailLoading && (
            <div className="card">Loading claim detail...</div>
          )}

          {selectedId != null && !detailLoading && selectedClaim && (
            <ApplicantClaimPage
              key={`${selectedClaim.claimId}-${selectedClaim.status}`}
              claim={selectedClaim}
              onClaimUpdated={patchSelectedClaim}
              onClaimChanged={handleClaimChanged}
              onSubmitted={() => void handleSubmitted()}
            />
          )}
        </div>
      </div>
    </div>
  );
}
