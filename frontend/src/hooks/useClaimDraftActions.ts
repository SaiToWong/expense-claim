import { useCallback, useEffect, useMemo, useState } from 'react';
import { saveDraft, submitClaim } from '../api/claimWorkflowApi';
import { toUserMessage } from '../api/httpClient';
import { ClaimDraftPayload } from '../types/claimWorkflow.types';

export function useClaimDraftActions(params: { claimId: number; initialVersion?: number; initialStatus?: string; }) {
  const { claimId, initialVersion, initialStatus } = params;
  const [version, setVersion] = useState<number | undefined>(initialVersion);
  const [status, setStatus] = useState<string | undefined>(initialStatus);
  const [saving, setSaving] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [message, setMessage] = useState<string | null>(null);

  useEffect(() => {
    setVersion(initialVersion);
    setStatus(initialStatus);
  }, [claimId, initialVersion, initialStatus]);

  const doSaveDraft = useCallback(async (draft: ClaimDraftPayload, expectedVersionOverride?: number) => {
    setSaving(true); setError(null); setMessage(null);
    const versionToUse = expectedVersionOverride ?? version;
    try {
      const res = await saveDraft(claimId, versionToUse, draft);
      setVersion(res.version); setStatus(res.status); setMessage('Draft saved');
      return res;
    } catch (e) {
      setError(toUserMessage(e, 'Failed to save draft'));
      throw e;
    } finally {
      setSaving(false);
    }
  }, [claimId, version]);

  const doSubmit = useCallback(async (expectedVersionOverride?: number) => {
    setSubmitting(true); setError(null); setMessage(null);
    const versionToUse = expectedVersionOverride ?? version;
    try {
      const res = await submitClaim(claimId, versionToUse);
      setVersion(res.version); setStatus(res.status); setMessage('Claim submitted');
      return res;
    } catch (e) {
      setError(toUserMessage(e, 'Failed to submit claim'));
      throw e;
    } finally {
      setSubmitting(false);
    }
  }, [claimId, version]);

  return useMemo(() => ({
    version, status, saving, submitting, error, message,
    saveDraft: doSaveDraft, submitClaim: doSubmit, setVersion, setStatus,
  }), [version, status, saving, submitting, error, message, doSaveDraft, doSubmit]);
}
