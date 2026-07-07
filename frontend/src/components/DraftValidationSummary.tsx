import React from 'react';
import { translateBackendMessage } from '../utils/errorMessages';

export function DraftValidationSummary({ errors = [], warnings = [] }: { errors?: string[]; warnings?: string[]; }) {
  if (!errors.length && !warnings.length) return null;
  const friendlyErrors = errors.map(item => translateBackendMessage(item, 400));
  const friendlyWarnings = warnings.map(item => translateBackendMessage(item, 400));
  return (
    <div className="card stack">
      <div style={{ fontWeight: 700 }}>Validation Summary</div>
      {!!friendlyErrors.length && <div className="notice err"><strong>Errors</strong><ul>{friendlyErrors.map((item, idx) => <li key={`${item}-${idx}`}>{item}</li>)}</ul></div>}
      {!!friendlyWarnings.length && <div className="notice warn"><strong>Warnings</strong><ul>{friendlyWarnings.map((item, idx) => <li key={`${item}-${idx}`}>{item}</li>)}</ul></div>}
    </div>
  );
}
