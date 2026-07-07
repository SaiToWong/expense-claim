import React, { useEffect, useMemo, useState } from 'react';
import { applySuggestions } from '../api/claimAnalysisApi';
import { toUserMessage } from '../api/httpClient';
import { ClaimWorkflowHistorySection } from '../components/ClaimWorkflowHistorySection';
import { AttachmentListPanel } from '../components/AttachmentListPanel';
import { AttachmentUploadPanel } from '../components/AttachmentUploadPanel';
import { DraftField } from '../components/DraftField';
import { DraftValidationSummary } from '../components/DraftValidationSummary';
import { FieldSuggestionPanel } from '../components/FieldSuggestionPanel';
import { FormErrorBanner, FormSuccessBanner } from '../components/FormErrorBanner';
import { SubmitConfirmBar } from '../components/SubmitConfirmBar';
import { buildSuggestionMap, hasSuggestionForField } from '../components/suggestionUtils';
import { useAttachmentList } from '../hooks/useAttachmentList';
import { useClaimAttachmentAnalysis } from '../hooks/useClaimAttachmentAnalysis';
import { useClaimDraftActions } from '../hooks/useClaimDraftActions';
import { collectApplicantFieldErrors, validateApplicantField } from '../utils/draftValidation';
import { BootstrapClaimResponse, ClaimDraftPayload } from '../types/claimWorkflow.types';

export function ApplicantClaimPage({ claim, onClaimUpdated, onClaimChanged, onSubmitted }: {
  claim: BootstrapClaimResponse;
  onClaimUpdated?: (patch: Partial<BootstrapClaimResponse>) => void;
  onClaimChanged?: () => Promise<BootstrapClaimResponse | null | void>;
  onSubmitted?: () => void | Promise<void>;
}) {
  const {
    claimId,
    version,
    status,
    draft: initialDraft,
    returnComment,
    validationSummary: initialValidationSummary,
    permissions,
    actionHistory,
  } = claim;

  const [draft, setDraft] = useState<ClaimDraftPayload>(initialDraft);
  const [dirty, setDirty] = useState(false);
  const [applyLoading, setApplyLoading] = useState(false);
  const [pageError, setPageError] = useState<string | null>(null);
  const [pageMessage, setPageMessage] = useState<string | null>(null);
  const [validationErrors, setValidationErrors] = useState<string[]>(initialValidationSummary?.errors ?? []);
  const [validationWarnings, setValidationWarnings] = useState<string[]>(initialValidationSummary?.warnings ?? []);
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});

  const draftActions = useClaimDraftActions({ claimId, initialVersion: version, initialStatus: status });

  const syncClaimVersion = (nextVersion: number, nextStatus?: string) => {
    draftActions.setVersion(nextVersion);
    if (nextStatus) draftActions.setStatus(nextStatus);
    onClaimUpdated?.({ version: nextVersion, ...(nextStatus ? { status: nextStatus } : {}) });
  };

  const attachments = useAttachmentList(claimId, syncClaimVersion);
  const analysis = useClaimAttachmentAnalysis({
    claimId,
    expectedVersion: draftActions.version,
    onClaimVersionSynced: syncClaimVersion,
    onSuggestionsLoaded: data => { setPageMessage(`Loaded ${data.suggestionCount} suggestions`); }
  });

  const suggestionMap = useMemo(() => buildSuggestionMap(analysis.suggestions?.fieldSuggestions), [analysis.suggestions]);
  const applicantEditable = permissions?.applicantEditable ?? !['SUBMITTED', 'APPROVED', 'COMPLETED'].includes(String(draftActions.status ?? status).toUpperCase());
  const attachmentsEditable = permissions?.attachmentsEditable ?? applicantEditable;
  const suggestionsApplicable = permissions?.suggestionsApplicable ?? applicantEditable;

  useEffect(() => { if (draftActions.error) setPageError(draftActions.error); }, [draftActions.error]);
  useEffect(() => { if (draftActions.message) setPageMessage(draftActions.message); }, [draftActions.message]);
  useEffect(() => { void attachments.refresh(); }, [analysis.taskStatus]);
  useEffect(() => {
    setDraft(initialDraft);
    setValidationErrors(initialValidationSummary?.errors ?? []);
    setValidationWarnings(initialValidationSummary?.warnings ?? []);
    setFieldErrors({});
  }, [claimId, initialDraft, initialValidationSummary]);

  const syncFieldError = (fieldKey: string, nextDraft: ClaimDraftPayload) => {
    const message = validateApplicantField(fieldKey, nextDraft);
    setFieldErrors(prev => {
      const next = { ...prev };
      if (message) next[fieldKey] = message;
      else delete next[fieldKey];
      return next;
    });
  };

  const updateDraftFields = (patch: Partial<ClaimDraftPayload>, validateKeys?: string[]) => {
    setDraft(prev => {
      const next = { ...prev, ...patch };
      if (validateKeys?.some(key => fieldErrors[key])) {
        window.queueMicrotask(() => validateKeys.forEach(key => syncFieldError(key, next)));
      }
      return next;
    });
    setDirty(true);
  };

  const updateField = (fieldKey: string, value: unknown) => {
    updateDraftFields({ [fieldKey]: value }, [fieldKey]);
  };

  const handleFieldBlur = (fieldKey: string, linkedKeys?: string[]) => {
    syncFieldError(fieldKey, draft);
    linkedKeys?.forEach(key => syncFieldError(key, draft));
  };

  const validate = () => {
    const inlineErrors = collectApplicantFieldErrors(draft);
    setFieldErrors(inlineErrors);
    const errors = Object.values(inlineErrors);
    const warnings: string[] = [];
    const s = (v: unknown) => String(v ?? '').trim();
    if (!s(draft.invoiceNo)) warnings.push('Invoice No is blank');
    if (analysis.suggestions?.fieldSuggestions?.length) warnings.push('AI suggestions are available for review');
    setValidationErrors(errors);
    setValidationWarnings(warnings);
    return { errors, warnings };
  };

  const handleUpload = async (file: File) => {
    setPageError(null); setPageMessage(null);
    try {
      const result = await analysis.uploadAndAnalyze(file, 'SUPPORTING_DOCUMENT');
      if (result.claimVersion != null) {
        syncClaimVersion(result.claimVersion);
      }
      await attachments.refresh();
      await onClaimChanged?.();
      setPageMessage(`Uploaded ${file.name}, analysis started`);
    } catch (e) {
      setPageError(toUserMessage(e, 'Failed to upload attachment'));
    }
  };

  const handleApplySuggestions = async ({ applyMode, acceptedFieldKeys }: { applyMode: 'BLANK_ONLY' | 'MANUAL_ACCEPT' | 'FORCE_REPLACE'; acceptedFieldKeys: string[] }) => {
    try {
      setApplyLoading(true); setPageError(null); setPageMessage(null);
      const result = await applySuggestions({ claimId, request: { expectedVersion: draftActions.version, applyMode, acceptedFieldKeys } });
      setDraft(result.draft as ClaimDraftPayload);
      syncClaimVersion(result.nextVersion);
      onClaimUpdated?.({ draft: result.draft as ClaimDraftPayload, version: result.nextVersion });
      setDirty(true);
      await onClaimChanged?.();
      setPageMessage(`Applied ${result.applied.length} suggestions`);
    } catch (e) {
      setPageError(toUserMessage(e, 'Failed to apply suggestions'));
    } finally {
      setApplyLoading(false);
    }
  };

  const handleSaveDraft = async () => {
    setPageError(null); setPageMessage(null);
    const result = validate();
    if (result.errors.length > 0) {
      setPageError('Please fix the validation errors below before saving the draft.');
      return;
    }
    try {
      const res = await draftActions.saveDraft(draft);
      setDraft(res.draft);
      setDirty(false);
      syncClaimVersion(res.version, res.status);
      onClaimUpdated?.({
        version: res.version,
        status: res.status,
        draft: res.draft,
        validationSummary: res.validationSummary,
      });
      setValidationErrors(res.validationSummary?.errors ?? []);
      setValidationWarnings(res.validationSummary?.warnings ?? []);
    } catch {
      setPageError(draftActions.error ?? 'Failed to save draft');
    }
  };

  const handleSubmit = async () => {
    setPageError(null); setPageMessage(null);
    const result = validate();
    if (result.errors.length > 0) {
      setPageError('Please resolve validation errors before submission');
      return;
    }
    if (!window.confirm('Submit this claim now? After submission, applicant editing will be locked.')) return;
    let versionForSubmit = draftActions.version;
    if (dirty) {
      try {
        const saveRes = await draftActions.saveDraft(draft);
        setDraft(saveRes.draft);
        setDirty(false);
        syncClaimVersion(saveRes.version, saveRes.status);
        versionForSubmit = saveRes.version;
        onClaimUpdated?.({
          version: saveRes.version,
          status: saveRes.status,
          draft: saveRes.draft,
          validationSummary: saveRes.validationSummary,
        });
        setValidationErrors(saveRes.validationSummary?.errors ?? []);
        setValidationWarnings(saveRes.validationSummary?.warnings ?? []);
        if (saveRes.validationSummary?.hasErrors) {
          setPageError('Please resolve server validation errors before submission');
          return;
        }
      } catch {
        setPageError(draftActions.error ?? 'Failed to save draft before submission');
        return;
      }
    }
    try {
      const res = await draftActions.submitClaim(versionForSubmit);
      syncClaimVersion(res.version, res.status);
      onClaimUpdated?.({
        version: res.version,
        status: res.status,
        validationSummary: res.validationSummary,
      });
      await onClaimChanged?.();
      setValidationErrors(res.validationSummary?.errors ?? []);
      setValidationWarnings(res.validationSummary?.warnings ?? []);
      setDirty(false);
      await onSubmitted?.();
    } catch {
      setPageError(draftActions.error ?? 'Failed to submit claim');
    }
  };

  return (
    <div className="page-stack">
      <div className="between">
        <div>
          <div style={{ fontWeight: 700 }}>{claim.claimNo}</div>
          <div className="small">Claim {claimId} · {draftActions.status ?? status} · Version {draftActions.version ?? version}</div>
        </div>
        <span className="badge badge-status">{status}</span>
      </div>

      {returnComment && <div className="notice warn"><strong>Returned by approver:</strong> {returnComment}</div>}
      <FormSuccessBanner message={pageMessage} />
      <FormErrorBanner message={pageError || analysis.actionError || attachments.error} />

      <div className="grid grid-2">
        <div className="stack">
          <AttachmentUploadPanel uploading={analysis.uploading} taskStatus={analysis.taskStatus} onUpload={handleUpload} disabled={!attachmentsEditable} />
          <AttachmentListPanel attachments={attachments.items} loading={attachments.loading} disabled={!attachmentsEditable} onRefresh={attachments.refresh} onDelete={attachments.remove} onReanalyze={async ids => {
            const result = await analysis.triggerManualAnalysis(ids);
            if (result?.claimVersion != null) syncClaimVersion(result.claimVersion);
            await onClaimChanged?.();
          }} />
          <DraftValidationSummary errors={validationErrors} warnings={validationWarnings} />

          <div className="card stack">
            <div className="between">
              <div>
                <div style={{ fontWeight: 700 }}>Applicant Draft</div>
                <div className="small">Submitted / Approved / Completed claims are read-only.</div>
              </div>
              {!applicantEditable && <span className="badge badge-status">Locked</span>}
            </div>
            <div className="fields">
              <DraftField label="Applicant Name" hasSuggestion={hasSuggestionForField('applicantName', suggestionMap)} error={fieldErrors.applicantName}>
                <input className={fieldErrors.applicantName ? 'field-invalid' : undefined} value={String(draft.applicantName ?? '')} onChange={e => updateField('applicantName', e.target.value)} onBlur={() => handleFieldBlur('applicantName')} disabled={!applicantEditable} />
              </DraftField>
              <DraftField label="Applicant Email" hasSuggestion={hasSuggestionForField('applicantEmail', suggestionMap) || hasSuggestionForField('email', suggestionMap)} error={fieldErrors.applicantEmail}>
                <input className={fieldErrors.applicantEmail ? 'field-invalid' : undefined} value={String(draft.applicantEmail ?? draft.email ?? '')} onChange={e => updateDraftFields({ applicantEmail: e.target.value, email: e.target.value }, ['applicantEmail'])} onBlur={() => handleFieldBlur('applicantEmail', ['email'])} disabled={!applicantEditable} />
              </DraftField>
              <DraftField label="Payee Name" hasSuggestion={hasSuggestionForField('payeeName', suggestionMap)} error={fieldErrors.payeeName}>
                <input className={fieldErrors.payeeName ? 'field-invalid' : undefined} value={String(draft.payeeName ?? '')} onChange={e => updateField('payeeName', e.target.value)} onBlur={() => handleFieldBlur('payeeName')} disabled={!applicantEditable} />
              </DraftField>
              <DraftField label="Invoice No" hasSuggestion={hasSuggestionForField('invoiceNo', suggestionMap)}>
                <input value={String(draft.invoiceNo ?? '')} onChange={e => updateField('invoiceNo', e.target.value)} disabled={!applicantEditable} />
              </DraftField>
              <DraftField label="Currency" hasSuggestion={hasSuggestionForField('currency', suggestionMap)} error={fieldErrors.currency}>
                <input className={fieldErrors.currency ? 'field-invalid' : undefined} value={String(draft.currency ?? draft.paymentCurrency ?? '')} onChange={e => updateDraftFields({ currency: e.target.value, paymentCurrency: e.target.value }, ['currency'])} onBlur={() => handleFieldBlur('currency', ['paymentCurrency'])} disabled={!applicantEditable} />
              </DraftField>
              <DraftField label="Amount" hasSuggestion={hasSuggestionForField('amount', suggestionMap)} error={fieldErrors.amount}>
                <input className={fieldErrors.amount ? 'field-invalid' : undefined} value={String(draft.totalAmount ?? draft.claimAmount ?? draft.amount ?? '')} onChange={e => updateDraftFields({ amount: e.target.value, totalAmount: e.target.value, claimAmount: e.target.value }, ['amount'])} onBlur={() => handleFieldBlur('amount', ['totalAmount', 'claimAmount'])} disabled={!applicantEditable} />
              </DraftField>
            </div>
            <DraftField label="Purpose" hasSuggestion={hasSuggestionForField('purpose', suggestionMap)} error={fieldErrors.purpose}>
              <textarea className={fieldErrors.purpose ? 'field-invalid' : undefined} value={String(draft.purpose ?? draft.description ?? '')} onChange={e => updateDraftFields({ purpose: e.target.value, description: e.target.value }, ['purpose'])} onBlur={() => handleFieldBlur('purpose', ['description'])} disabled={!applicantEditable} />
            </DraftField>
          </div>
        </div>

        <div className="stack">
          <FieldSuggestionPanel suggestions={analysis.suggestions?.fieldSuggestions ?? []} applying={applyLoading} disabled={!suggestionsApplicable} onApply={handleApplySuggestions} />
          <div className="card stack">
            <div style={{ fontWeight: 700 }}>Live Status</div>
            <div className="small">Current task: {analysis.activeTaskId ?? '-'}</div>
            <div className="small">Task status: {analysis.taskStatus ?? 'IDLE'}</div>
            <div className="small">Dirty: {dirty ? 'YES' : 'NO'}</div>
            <div className="small">Attachments: {attachments.items.length}</div>
          </div>
        </div>
      </div>

      <SubmitConfirmBar dirty={dirty} saving={draftActions.saving} submitting={draftActions.submitting} canSubmit={applicantEditable} onSave={handleSaveDraft} onSubmit={handleSubmit} />
      <ClaimWorkflowHistorySection claimId={claimId} loadedForClaimId={claimId} items={actionHistory} />
    </div>
  );
}
