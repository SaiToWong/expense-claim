import React from 'react';

export function FormErrorBanner({ message, title }: { message?: string | null; title?: string }) {
  if (!message) return null;
  return (
    <div className="notice err" role="alert" aria-live="assertive">
      {title ? <strong>{title}: </strong> : null}
      {message}
    </div>
  );
}

export function FormSuccessBanner({ message }: { message?: string | null }) {
  if (!message) return null;
  return (
    <div className="notice ok" role="status" aria-live="polite">
      {message}
    </div>
  );
}
