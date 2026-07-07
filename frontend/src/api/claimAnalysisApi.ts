import {
  AnalysisTaskQueryResponse,
  ApplySuggestionsRequest,
  ApplySuggestionsResponse,
  AttachmentItemResponse,
  DeleteClaimAttachmentResponse,
  FieldSuggestionsResponse,
  TriggerAttachmentAnalysisResponse,
  UploadClaimAttachmentResponse,
} from '../types/claimAnalysis.types';
import { apiFetch } from './httpClient';

export async function uploadClaimAttachment(params: {
  claimId: number;
  file: File;
  expectedVersion?: number;
  attachmentType?: string;
  kickoffAnalysis?: boolean;
}): Promise<UploadClaimAttachmentResponse> {
  if (!params.file || params.file.size === 0) {
    throw new Error('File must not be empty');
  }
  const formData = new FormData();
  formData.append('file', params.file);
  if (params.expectedVersion !== undefined) formData.append('expectedVersion', String(params.expectedVersion));
  if (params.attachmentType) formData.append('attachmentType', params.attachmentType);
  formData.append('kickoffAnalysis', String(params.kickoffAnalysis ?? true));
  return apiFetch<UploadClaimAttachmentResponse>(`/api/claims/${params.claimId}/attachments`, {
    method: 'POST',
    body: formData,
  });
}

export async function listAttachments(claimId: number): Promise<AttachmentItemResponse[]> {
  return apiFetch<AttachmentItemResponse[]>(`/api/claims/${claimId}/attachments`);
}

export async function deleteAttachment(claimId: number, attachmentId: number): Promise<DeleteClaimAttachmentResponse> {
  return apiFetch<DeleteClaimAttachmentResponse>(`/api/claims/${claimId}/attachments/${attachmentId}`, {
    method: 'DELETE',
  });
}

export async function triggerAttachmentAnalysis(params: {
  claimId: number;
  attachmentIds: number[];
  expectedVersion?: number;
}): Promise<TriggerAttachmentAnalysisResponse> {
  if (!params.attachmentIds?.length) {
    throw new Error('At least one attachment is required for analysis');
  }
  return apiFetch<TriggerAttachmentAnalysisResponse>(`/api/claims/${params.claimId}/attachments/analysis`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ expectedVersion: params.expectedVersion, attachmentIds: params.attachmentIds }),
  });
}

export async function getAnalysisTask(taskId: number): Promise<AnalysisTaskQueryResponse> {
  return apiFetch<AnalysisTaskQueryResponse>(`/api/analysis-tasks/${taskId}`);
}

export async function getLatestFieldSuggestions(claimId: number): Promise<FieldSuggestionsResponse> {
  return apiFetch<FieldSuggestionsResponse>(`/api/claims/${claimId}/field-suggestions`);
}

export async function applySuggestions(params: {
  claimId: number;
  request: ApplySuggestionsRequest;
}): Promise<ApplySuggestionsResponse> {
  return apiFetch<ApplySuggestionsResponse>(`/api/claims/${params.claimId}/suggestions/apply`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(params.request),
  });
}
