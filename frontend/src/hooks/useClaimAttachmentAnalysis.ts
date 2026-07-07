import { useCallback, useEffect, useMemo, useState } from 'react';
import { getLatestFieldSuggestions, triggerAttachmentAnalysis, uploadClaimAttachment } from '../api/claimAnalysisApi';
import { toUserMessage } from '../api/httpClient';
import { FieldSuggestionsResponse, TriggerAttachmentAnalysisResponse, UploadClaimAttachmentResponse } from '../types/claimAnalysis.types';
import { useAnalysisTaskPolling } from './useAnalysisTaskPolling';

export function useClaimAttachmentAnalysis(params: {
  claimId: number;
  expectedVersion?: number;
  onClaimVersionSynced?: (claimVersion: number) => void;
  onSuggestionsLoaded?: (data: FieldSuggestionsResponse) => void;
}) {
  const { claimId, expectedVersion, onClaimVersionSynced, onSuggestionsLoaded } = params;
  const [uploading, setUploading] = useState(false);
  const [analyzing, setAnalyzing] = useState(false);
  const [activeTaskId, setActiveTaskId] = useState<number | null>(null);
  const [suggestions, setSuggestions] = useState<FieldSuggestionsResponse | null>(null);
  const [actionError, setActionError] = useState<string | null>(null);

  const loadSuggestions = useCallback(async () => {
    try {
      const latest = await getLatestFieldSuggestions(claimId);
      setSuggestions(latest);
      onSuggestionsLoaded?.(latest);
      return latest;
    } catch (e) {
      setActionError(toUserMessage(e, 'Failed to load field suggestions'));
      throw e;
    }
  }, [claimId, onSuggestionsLoaded]);

  const polling = useAnalysisTaskPolling({
    taskId: activeTaskId,
    enabled: !!activeTaskId,
    onSucceeded: async () => { await loadSuggestions(); },
    onFailed: task => { setActionError(task.errorMessage || 'Analysis failed'); },
    onNetworkError: message => { setActionError(message); },
  });

  const syncVersionFromResult = useCallback((result: { claimVersion?: number | null }) => {
    if (result.claimVersion != null) {
      onClaimVersionSynced?.(result.claimVersion);
    }
  }, [onClaimVersionSynced]);

  const uploadAndAnalyze = useCallback(async (file: File, attachmentType?: string): Promise<UploadClaimAttachmentResponse> => {
    setUploading(true);
    setActionError(null);
    try {
      const result = await uploadClaimAttachment({ claimId, file, expectedVersion, attachmentType, kickoffAnalysis: true });
      syncVersionFromResult(result);
      if (result.analysisTaskId != null) {
        setActiveTaskId(result.analysisTaskId);
      }
      return result;
    } catch (e) {
      setActionError(toUserMessage(e, 'Failed to upload attachment'));
      throw e;
    } finally {
      setUploading(false);
    }
  }, [claimId, expectedVersion, syncVersionFromResult]);

  const triggerManualAnalysis = useCallback(async (attachmentIds: number[]): Promise<TriggerAttachmentAnalysisResponse | undefined> => {
    if (!attachmentIds.length) {
      setActionError('Select at least one attachment to analyze');
      return;
    }
    setAnalyzing(true);
    setActionError(null);
    try {
      const result = await triggerAttachmentAnalysis({ claimId, attachmentIds, expectedVersion });
      syncVersionFromResult(result);
      if (result.analysisTaskId != null) {
        setActiveTaskId(result.analysisTaskId);
      }
      return result;
    } catch (e) {
      setActionError(toUserMessage(e, 'Failed to start analysis'));
      throw e;
    } finally {
      setAnalyzing(false);
    }
  }, [claimId, expectedVersion, syncVersionFromResult]);

  useEffect(() => {
    if (polling.error) {
      setActionError(polling.error);
    }
  }, [polling.error]);

  return useMemo(() => ({
    uploading,
    analyzing,
    activeTaskId,
    suggestions,
    actionError,
    task: polling.task,
    taskStatus: polling.status,
    analysisLoading: polling.loading,
    uploadAndAnalyze,
    triggerManualAnalysis,
    loadSuggestions,
    clearTask: () => setActiveTaskId(null),
    clearError: () => setActionError(null),
  }), [
    uploading, analyzing, activeTaskId, suggestions, actionError,
    polling.task, polling.status, polling.loading,
    uploadAndAnalyze, triggerManualAnalysis, loadSuggestions,
  ]);
}
