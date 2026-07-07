export type AnalysisTaskStatus = 'PENDING' | 'RUNNING' | 'SUCCEEDED' | 'FAILED';

export interface UploadClaimAttachmentResponse {
  claimId: number;
  claimVersion: number;
  attachmentId: number;
  attachmentType: string;
  fileName: string;
  contentType: string;
  fileSize: number;
  analysisRequested: boolean;
  analysisTaskId?: number | null;
  analysisRequestId?: string | null;
  status: string;
}

export interface TriggerAttachmentAnalysisResponse {
  claimId: number;
  claimVersion: number;
  attachmentIds: number[];
  analysisRequested: boolean;
  analysisTaskId?: number | null;
  analysisRequestId?: string | null;
  status: string;
}

export interface AnalysisTaskQueryResponse {
  taskId: number;
  claimId: number;
  requestId: string;
  attachmentIds: number[];
  status: AnalysisTaskStatus;
  triggeredBy?: string | null;
  acceptedAt?: string | null;
  startedAt?: string | null;
  finishedAt?: string | null;
  analysisRunId?: number | null;
  resultSummary?: Record<string, unknown>;
  errorMessage?: string | null;
}

export interface FieldSuggestionResponse {
  suggestionId: number;
  claimId: number;
  analysisRunId: number;
  fieldKey: string;
  suggestedValue: unknown;
  sourceSnippet?: string | null;
  confidence?: number | null;
  sourceAttachmentId?: number | null;
  sourcePage?: number | null;
  createdBy?: string | null;
  createdAt?: string | null;
}

export interface FieldSuggestionsResponse {
  claimId: number;
  analysisRunId: number;
  suggestionCount: number;
  fieldSuggestions: FieldSuggestionResponse[];
}

export type SuggestionApplyMode = 'BLANK_ONLY' | 'MANUAL_ACCEPT' | 'FORCE_REPLACE';

export interface ApplySuggestionsRequest {
  expectedVersion?: number;
  applyMode: SuggestionApplyMode;
  acceptedFieldKeys?: string[];
}

export interface ApplySuggestionsResponse {
  draft: Record<string, unknown>;
  nextVersion: number;
  applied: Array<Record<string, unknown>>;
  skipped: Array<Record<string, unknown>>;
}

export interface AttachmentItemResponse {
  attachmentId: number;
  claimId: number;
  attachmentType: string;
  fileName: string;
  contentType: string;
  fileSize: number;
  pageCount?: number | null;
  uploadedBy?: string | null;
  uploadedAt?: string | null;
}

export interface DeleteClaimAttachmentResponse {
  claimId: number;
  claimVersion: number;
  attachmentId: number;
  deleted: boolean;
  status: string;
}
