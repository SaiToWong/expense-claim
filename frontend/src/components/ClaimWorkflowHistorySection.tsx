import React from 'react';
import { ActionHistoryPanel } from './ActionHistoryPanel';
import { ActionLogItem } from '../types/claimWorkflow.types';

type ClaimIdLike = number | string | null | undefined;

function sameClaimId(a: ClaimIdLike, b: ClaimIdLike): boolean {
  if (a == null || b == null) return false;
  return String(a) === String(b);
}

export function ClaimWorkflowHistorySection({
  claimId,
  items,
  loading,
  loadedForClaimId,
  loadError,
}: {
  claimId?: number | null;
  items?: ActionLogItem[];
  loading?: boolean;
  /** claimId that `items` belong to; must match `claimId` before rendering the table */
  loadedForClaimId?: number | string | null;
  loadError?: string | null;
}) {
  if (claimId == null) {
    return null;
  }

  if (loadError) {
    return (
      <section
        className="card stack page-full-width history-panel"
        aria-label="Workflow History"
      >
        <div style={{ fontWeight: 700 }}>Workflow History</div>
        <div className="notice warn">Claim data unavailable — {loadError}</div>
      </section>
    );
  }

  const historyReady = !loading && sameClaimId(loadedForClaimId, claimId);

  if (!historyReady) {
    return (
      <section
        className="card stack page-full-width history-panel"
        aria-label="Workflow History"
      >
        <div style={{ fontWeight: 700 }}>Workflow History</div>
        <div className="small muted">Loading audit trail...</div>
      </section>
    );
  }

  return (
    <ActionHistoryPanel key={claimId} items={items ?? []} />
  );
}
