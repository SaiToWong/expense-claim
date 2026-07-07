import {
  AccountsClaimDetailResponse,
  ApproverClaimDetailResponse,
  ApproveClaimResponse,
  ClaimDraftPayload,
  ClaimQueueItemResponse,
  ClaimViewResponse,
  CompleteClaimResponse,
  ReturnClaimResponse,
  SaveDraftResponse,
  SaveVoucherResponse,
  SubmitClaimResponse,
  VoucherLineInput
} from '../types/claimWorkflow.types';
import { apiFetch } from './httpClient';

export async function listApplicantClaims(): Promise<ClaimQueueItemResponse[]> {
  return apiFetch<ClaimQueueItemResponse[]>('/api/claims');
}

export async function createNewClaim(): Promise<ClaimViewResponse> {
  return apiFetch<ClaimViewResponse>('/api/claims', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
  });
}

export async function saveDraft(claimId: number, expectedVersion: number | undefined, draft: ClaimDraftPayload): Promise<SaveDraftResponse> {
  return apiFetch<SaveDraftResponse>(`/api/claims/${claimId}/draft`, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ expectedVersion, draft }),
  });
}

export async function submitClaim(claimId: number, expectedVersion: number | undefined): Promise<SubmitClaimResponse> {
  return apiFetch<SubmitClaimResponse>(`/api/claims/${claimId}/submit`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ expectedVersion }),
  });
}

export async function listApproverClaims(): Promise<ClaimQueueItemResponse[]> {
  return apiFetch<ClaimQueueItemResponse[]>('/api/approver/claims');
}

export async function getApproverClaim(claimId: number): Promise<ApproverClaimDetailResponse> {
  return apiFetch<ApproverClaimDetailResponse>(`/api/approver/claims/${claimId}`);
}

export async function approveClaim(claimId: number, expectedVersion: number | undefined, approverComment?: string): Promise<ApproveClaimResponse> {
  return apiFetch<ApproveClaimResponse>(`/api/approver/claims/${claimId}/approve`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ expectedVersion, approverComment }),
  });
}

export async function returnClaim(claimId: number, expectedVersion: number | undefined, reason: string): Promise<ReturnClaimResponse> {
  return apiFetch<ReturnClaimResponse>(`/api/approver/claims/${claimId}/return`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ expectedVersion, reason }),
  });
}

export async function listAccountsClaims(): Promise<ClaimQueueItemResponse[]> {
  return apiFetch<ClaimQueueItemResponse[]>('/api/accounts/claims');
}

export async function getAccountsClaim(claimId: number): Promise<AccountsClaimDetailResponse> {
  return apiFetch<AccountsClaimDetailResponse>(`/api/accounts/claims/${claimId}`);
}

export async function saveVoucher(claimId: number, expectedVersion: number | undefined, header: Record<string, unknown>, lines: VoucherLineInput[]): Promise<SaveVoucherResponse> {
  return apiFetch<SaveVoucherResponse>(`/api/accounts/claims/${claimId}/voucher`, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ expectedVersion, header, lines }),
  });
}

export async function completeClaim(claimId: number, expectedVersion: number | undefined): Promise<CompleteClaimResponse> {
  return apiFetch<CompleteClaimResponse>(`/api/accounts/claims/${claimId}/complete`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ expectedVersion }),
  });
}
