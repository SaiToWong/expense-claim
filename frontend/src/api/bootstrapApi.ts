import { BootstrapClaimResponse, ClaimViewResponse } from '../types/claimWorkflow.types';
import { apiFetch } from './httpClient';

export async function bootstrapDemoClaim(): Promise<BootstrapClaimResponse> {
  return apiFetch<BootstrapClaimResponse>('/api/dev/bootstrap/demo-claim');
}

export async function getClaim(claimId: number): Promise<ClaimViewResponse> {
  if (!claimId) {
    throw new Error('claimId is required');
  }
  return apiFetch<ClaimViewResponse>(`/api/claims/${claimId}`);
}
