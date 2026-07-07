import React from 'react';

export function DraftField({
  label,
  hasSuggestion,
  error,
  children,
}: {
  label: string;
  hasSuggestion?: boolean;
  error?: string | null;
  children: React.ReactNode;
}) {
  return (
    <div className="field">
      <div className="row">
        <label>{label}</label>
        {hasSuggestion && <span className="badge badge-ai">AI</span>}
      </div>
      {children}
      {error && <div className="field-error" role="alert">{error}</div>}
    </div>
  );
}
