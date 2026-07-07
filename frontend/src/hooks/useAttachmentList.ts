import { useCallback, useEffect, useMemo, useState } from 'react';
import { deleteAttachment, listAttachments } from '../api/claimAnalysisApi';
import { toUserMessage } from '../api/httpClient';
import { AttachmentItemResponse } from '../types/claimAnalysis.types';

export function useAttachmentList(
  claimId?: number,
  onClaimVersionSynced?: (claimVersion: number) => void,
) {
  const [items, setItems] = useState<AttachmentItemResponse[]>([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const refresh = useCallback(async () => {
    if (!claimId) return;
    setLoading(true);
    setError(null);
    try {
      setItems(await listAttachments(claimId));
    } catch (e) {
      setError(toUserMessage(e, 'Failed to load attachments'));
      setItems([]);
    } finally {
      setLoading(false);
    }
  }, [claimId]);

  const remove = useCallback(async (attachmentId: number) => {
    if (!claimId) return;
    setError(null);
    try {
      const result = await deleteAttachment(claimId, attachmentId);
      if (result.claimVersion != null) {
        onClaimVersionSynced?.(result.claimVersion);
      }
      await refresh();
    } catch (e) {
      setError(toUserMessage(e, 'Failed to delete attachment'));
      throw e;
    }
  }, [claimId, refresh, onClaimVersionSynced]);

  useEffect(() => { void refresh(); }, [refresh]);

  return useMemo(() => ({ items, loading, error, refresh, remove }), [items, loading, error, refresh, remove]);
}
