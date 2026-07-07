export interface ValidationSummary {
  hasErrors: boolean;
  errors: string[];
  warnings?: string[];
}

export interface WorkflowPermissions {
  applicantEditable: boolean;
  attachmentsEditable: boolean;
  suggestionsApplicable: boolean;
  approverActionable: boolean;
  accountsEditable: boolean;
  completedLocked: boolean;
}

export interface ActionLogItem {
  id: number;
  actionType: string;
  actor?: string | null;
  actionComment?: string | null;
  payload?: unknown;
  createdAt?: string | null;
}

export interface ClaimDraftPayload {
  applicantName?: string;
  applicantEmail?: string;
  email?: string;
  payeeName?: string;
  invoiceNo?: string;
  currency?: string;
  paymentCurrency?: string;
  amount?: string | number;
  totalAmount?: string | number;
  claimAmount?: string | number;
  purpose?: string;
  description?: string;
  [key: string]: unknown;
}

export interface ClaimViewResponse {
  claimId: number;
  claimNo: string;
  status: string;
  version: number;
  draft: ClaimDraftPayload;
  returnComment?: string | null;
  validationSummary?: ValidationSummary;
  permissions?: WorkflowPermissions;
  actionHistory?: ActionLogItem[];
}

export interface BootstrapClaimResponse extends ClaimViewResponse {}

export interface SaveDraftResponse {
  claimId: number;
  claimNo: string;
  status: string;
  version: number;
  draft: ClaimDraftPayload;
  validationSummary?: ValidationSummary;
}

export interface SubmitClaimResponse {
  claimId: number;
  claimNo?: string | null;
  status: string;
  version: number;
  submittedSnapshotId?: number | null;
  submittedAt?: string | null;
  validationSummary?: ValidationSummary;
}

export interface ClaimQueueItemResponse {
  claimId: number;
  claimNo: string;
  status: string;
  version: number;
  applicantName?: string;
  payeeName?: string;
  currency?: string;
  amount?: string | number | null;
  purpose?: string;
  submittedAt?: string | null;
  approvedAt?: string | null;
  updatedAt?: string | null;
}

export interface ApproverClaimDetailResponse {
  claimId: number;
  claimNo: string;
  status: string;
  version: number;
  submittedSnapshot: ClaimDraftPayload;
  returnComment?: string | null;
  submittedAt?: string | null;
  approvedAt?: string | null;
  snapshotValidation?: ValidationSummary;
  permissions?: WorkflowPermissions;
  actionHistory?: ActionLogItem[];
}

export interface ApproveClaimResponse {
  claimId: number;
  claimNo: string;
  status: string;
  version: number;
  approvedAt?: string | null;
  approvedSnapshot: ClaimDraftPayload;
}

export interface ReturnClaimResponse {
  claimId: number;
  claimNo: string;
  status: string;
  version: number;
  returnComment?: string | null;
}

export interface VoucherLineInput {
  accountCode?: string;
  costCenter?: string;
  taxCode?: string;
  description?: string;
  amount?: string | number | null;
}

export interface VoucherPayload {
  header: Record<string, unknown>;
  lines: VoucherLineInput[];
}

export interface AccountsClaimDetailResponse {
  claimId: number;
  claimNo: string;
  status: string;
  version: number;
  approvedSnapshot: ClaimDraftPayload;
  voucher: VoucherPayload;
  approvedAt?: string | null;
  completedAt?: string | null;
  voucherValidation?: ValidationSummary;
  permissions?: WorkflowPermissions;
  actionHistory?: ActionLogItem[];
}

export interface SaveVoucherResponse {
  claimId: number;
  claimNo: string;
  status: string;
  version: number;
  voucher: VoucherPayload;
  validationSummary?: ValidationSummary;
}

export interface CompleteClaimResponse {
  claimId: number;
  claimNo: string;
  status: string;
  version: number;
  completedAt?: string | null;
}
