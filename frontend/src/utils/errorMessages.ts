const FIELD_LABELS: Record<string, string> = {
  applicantName: 'Applicant Name',
  applicantEmail: 'Applicant Email',
  email: 'Email',
  payeeName: 'Payee Name',
  invoiceNo: 'Invoice No',
  currency: 'Currency',
  paymentCurrency: 'Payment Currency',
  amount: 'Amount',
  totalAmount: 'Total Amount',
  claimAmount: 'Claim Amount',
  purpose: 'Purpose',
  description: 'Description',
  voucherNo: 'Voucher No',
  postingDate: 'Posting Date',
  companyCode: 'Company Code',
  reference: 'Reference',
  accountCode: 'Account Code',
  costCenter: 'Cost Center',
  taxCode: 'Tax Code',
};

const EXACT_MESSAGES: Record<string, string> = {
  'You already have an active draft. Please submit it before creating a new one.':
    'You already have an active draft. Please submit it before creating a new one.',
  'draft payload is required': 'Draft content is missing. Please fill in the claim form.',
  'voucher payload is required': 'Voucher data is missing. Please complete the voucher form.',
  'At least one voucher line is required': 'Add at least one voucher line before saving.',
  'Voucher line total must equal approved claim amount':
    'The sum of voucher line amounts must match the approved claim amount.',
  'Return reason is required': 'Please enter a return reason before returning the claim.',
  'Authentication required': 'Your session has expired. Please sign in again.',
  'Access denied': 'You do not have permission to perform this action.',
};

function labelForField(fieldKey: string): string {
  return FIELD_LABELS[fieldKey] ?? fieldKey.replace(/([A-Z])/g, ' $1').replace(/^./, s => s.toUpperCase());
}

function translateRequiredField(message: string): string | null {
  const match = message.match(/^([A-Za-z0-9_/]+) is required$/);
  if (!match) return null;
  const rawKey = match[1].split('/')[0];
  return `${labelForField(rawKey)} is required.`;
}

function translateLineField(message: string): string | null {
  const match = message.match(/^Line (\d+): ([A-Za-z0-9_]+) is required$/);
  if (match) {
    return `Line ${match[1]}: ${labelForField(match[2])} is required.`;
  }
  const amountMatch = message.match(/^Line (\d+): amount must be a valid number$/);
  if (amountMatch) {
    return `Line ${amountMatch[1]}: Amount must be a valid number.`;
  }
  const gtZeroMatch = message.match(/^Line (\d+): amount must be greater than 0$/);
  if (gtZeroMatch) {
    return `Line ${gtZeroMatch[1]}: Amount must be greater than 0.`;
  }
  return null;
}

function translateVersionMismatch(message: string): string | null {
  if (!message.includes('Claim version mismatch')) return null;
  return 'This claim was updated elsewhere. Please refresh the page and try again.';
}

function translateSubmitValidation(message: string): string | null {
  if (!message.startsWith('Submit validation failed:')) return null;
  const detail = message.replace('Submit validation failed:', '').trim();
  const parts = detail.split(';').map(part => translateBackendMessage(part.trim(), 400));
  return `Cannot submit claim: ${parts.join(' ')}`;
}

function translateDraftFieldMessage(message: string): string | null {
  const mappings: Array<[RegExp, (m: RegExpMatchArray) => string]> = [
    [/^applicantEmail\/email is required$/, () => 'Applicant Email is required.'],
    [/^currency\/paymentCurrency is required$/, () => 'Currency is required.'],
    [/^amount\/totalAmount\/claimAmount must be a valid number$/, () => 'Amount must be a valid number.'],
    [/^purpose\/description is required$/, () => 'Purpose is required.'],
    [/^Applicant email format is invalid$/, () => 'Applicant Email format is invalid.'],
    [/^Claim amount must be greater than 0$/, () => 'Claim amount must be greater than 0.'],
  ];
  for (const [pattern, formatter] of mappings) {
    const match = message.match(pattern);
    if (match) return formatter(match);
  }
  return null;
}

export function translateBackendMessage(message: string, status?: number): string {
  const trimmed = message.trim();
  if (!trimmed) {
    return status === 409
      ? 'This record was updated elsewhere. Please refresh and try again.'
      : 'The request could not be completed. Please check your input and try again.';
  }

  if (EXACT_MESSAGES[trimmed]) return EXACT_MESSAGES[trimmed];

  const translators = [
    translateVersionMismatch,
    translateSubmitValidation,
    translateLineField,
    translateRequiredField,
    translateDraftFieldMessage,
  ];
  for (const translate of translators) {
    const translated = translate(trimmed);
    if (translated) return translated;
  }

  if (trimmed.startsWith('{') || trimmed.startsWith('[')) {
    return status === 409
      ? 'This record was updated elsewhere. Please refresh and try again.'
      : 'The request could not be completed. Please check your input and try again.';
  }

  return trimmed;
}

export function statusFallbackMessage(status?: number): string {
  switch (status) {
    case 400:
      return 'The request could not be completed. Please check your input and try again.';
    case 401:
      return 'Your session has expired. Please sign in again.';
    case 403:
      return 'You do not have permission to perform this action.';
    case 409:
      return 'This record was updated elsewhere. Please refresh and try again.';
    case 500:
      return 'A server error occurred. Please try again later.';
    default:
      return 'Something went wrong. Please try again.';
  }
}
