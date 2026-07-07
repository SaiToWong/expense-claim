import React, { useMemo, useState } from 'react';
import { SuggestionApplyMode, FieldSuggestionResponse } from '../types/claimAnalysis.types';

export function FieldSuggestionPanel({ suggestions, applying, onApply, disabled }: {
  suggestions: FieldSuggestionResponse[];
  applying?: boolean;
  disabled?: boolean;
  onApply: (params: { applyMode: SuggestionApplyMode; acceptedFieldKeys: string[] }) => Promise<void>;
}) {
  const [applyMode, setApplyMode] = useState<SuggestionApplyMode>('MANUAL_ACCEPT');
  const [selected, setSelected] = useState<Record<string, boolean>>({});
  const selectedFieldKeys = useMemo(() => Object.entries(selected).filter(([, v]) => v).map(([k]) => k), [selected]);

  const toggle = (fieldKey: string) => setSelected(prev => ({ ...prev, [fieldKey]: !prev[fieldKey] }));
  const selectAll = () => setSelected(Object.fromEntries(suggestions.map(item => [item.fieldKey, true])));
  const clearAll = () => setSelected({});

  return (
    <div className="card stack">
      <div className="between">
        <div>
          <div style={{ fontWeight: 700 }}>AI Suggestions</div>
          <div className="small">Review extracted values before applying to draft.</div>
        </div>
        <div className="row">
          <button className="secondary" onClick={selectAll} disabled={disabled}>Select all</button>
          <button className="secondary" onClick={clearAll} disabled={disabled}>Clear</button>
        </div>
      </div>

      <div className="field">
        <label>Apply mode</label>
        <select value={applyMode} onChange={e => setApplyMode(e.target.value as SuggestionApplyMode)} disabled={disabled}>
          <option value="BLANK_ONLY">BLANK_ONLY</option>
          <option value="MANUAL_ACCEPT">MANUAL_ACCEPT</option>
          <option value="FORCE_REPLACE">FORCE_REPLACE</option>
        </select>
      </div>

      {disabled && <div className="notice warn">Suggestion application is locked for the current claim status.</div>}
      {suggestions.length === 0 && <div className="small">No suggestions available yet.</div>}

      {suggestions.map(item => (
        <div className="suggestion stack" key={item.suggestionId}>
          <div className="between">
            <label className="row" style={{ alignItems: 'flex-start' }}>
              <input type="checkbox" checked={!!selected[item.fieldKey]} onChange={() => toggle(item.fieldKey)} disabled={disabled} />
              <div>
                <div style={{ fontWeight: 600 }}>{item.fieldKey}</div>
                <div>{String(item.suggestedValue ?? '')}</div>
              </div>
            </label>
            <div className="small" style={{ textAlign: 'right' }}>
              <div>Confidence: {item.confidence ?? '-'}</div>
              <div>Attachment: {item.sourceAttachmentId ?? '-'}</div>
              <div>Page: {item.sourcePage ?? '-'}</div>
            </div>
          </div>
          {item.sourceSnippet && <div className="snippet">{item.sourceSnippet}</div>}
        </div>
      ))}

      <div className="between">
        <div className="small">Selected: {selectedFieldKeys.length} / {suggestions.length}</div>
        <button className="primary" disabled={applying || disabled} onClick={() => void onApply({ applyMode, acceptedFieldKeys: selectedFieldKeys })}>{applying ? 'Applying...' : 'Apply selected suggestions'}</button>
      </div>
    </div>
  );
}
