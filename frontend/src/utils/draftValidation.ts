import { ClaimDraftPayload } from '../types/claimWorkflow.types';

const trim = (v: unknown) => String(v ?? '').trim();

export function validateApplicantField(fieldKey: string, draft: ClaimDraftPayload): string | null {
  switch (fieldKey) {
    case 'applicantName':
      return trim(draft.applicantName) ? null : 'Applicant Name is required.';
    case 'applicantEmail':
    case 'email': {
      const email = trim(draft.applicantEmail ?? draft.email);
      if (!email) return 'Applicant Email is required.';
      if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) return 'Applicant Email format is invalid.';
      return null;
    }
    case 'payeeName':
      return trim(draft.payeeName) ? null : 'Payee Name is required.';
    case 'currency':
    case 'paymentCurrency':
      return trim(draft.currency ?? draft.paymentCurrency) ? null : 'Currency is required.';
    case 'amount':
    case 'totalAmount':
    case 'claimAmount': {
      const amountText = trim(draft.totalAmount ?? draft.claimAmount ?? draft.amount);
      const amount = Number(amountText);
      if (!amountText || Number.isNaN(amount)) return 'Amount must be a valid number.';
      if (amount <= 0) return 'Amount must be greater than 0.';
      return null;
    }
    case 'purpose':
    case 'description':
      return trim(draft.purpose ?? draft.description) ? null : 'Purpose is required.';
    default:
      return null;
  }
}

export function collectApplicantFieldErrors(draft: ClaimDraftPayload): Record<string, string> {
  const keys = ['applicantName', 'applicantEmail', 'payeeName', 'currency', 'amount', 'purpose'];
  const errors: Record<string, string> = {};
  for (const key of keys) {
    const message = validateApplicantField(key, draft);
    if (message) errors[key] = message;
  }
  return errors;
}

export function validateVoucherHeaderField(fieldKey: string, header: Record<string, unknown>): string | null {
  switch (fieldKey) {
    case 'voucherNo':
      return trim(header.voucherNo) ? null : 'Voucher No is required.';
    case 'postingDate':
      return trim(header.postingDate) ? null : 'Posting Date is required.';
    case 'companyCode':
      return trim(header.companyCode) ? null : 'Company Code is required.';
    case 'currency':
      return trim(header.currency) ? null : 'Currency is required.';
    default:
      return null;
  }
}
