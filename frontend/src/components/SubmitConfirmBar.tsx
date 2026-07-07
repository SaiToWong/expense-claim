import React from 'react';

export function SubmitConfirmBar({ dirty, saving, submitting, canSubmit, onSave, onSubmit }: {
  dirty?: boolean;
  saving?: boolean;
  submitting?: boolean;
  canSubmit?: boolean;
  onSave: () => Promise<void> | void;
  onSubmit: () => Promise<void> | void;
}) {
  return (
    <div className="sticky-bar card between">
      <div>
        <div style={{ fontWeight: 700 }}>Draft Actions</div>
        <div className="small">{dirty ? 'You have unsaved changes' : 'All changes saved or unchanged'}</div>
      </div>
      <div className="row">
        <button className="secondary" disabled={saving || submitting} onClick={() => void onSave()}>{saving ? 'Saving...' : 'Save Draft'}</button>
        <button className="primary" disabled={!canSubmit || saving || submitting} onClick={() => void onSubmit()}>{submitting ? 'Submitting...' : 'Submit Claim'}</button>
      </div>
    </div>
  );
}
