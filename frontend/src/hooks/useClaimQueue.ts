import { useCallback, useEffect, useRef, useState } from 'react';
import { toUserMessage } from '../api/httpClient';
import { ClaimQueueItemResponse } from '../types/claimWorkflow.types';

type UseClaimQueueOptions<TDetail> = {
  initialClaimId?: number;
  listClaims: () => Promise<ClaimQueueItemResponse[]>;
  loadDetail: (claimId: number) => Promise<TDetail>;
  onDetailLoaded?: (detail: TDetail) => void;
  queueErrorMessage?: string;
  detailErrorMessage?: string;
};

export function useClaimQueue<TDetail extends { claimId?: number }>(options: UseClaimQueueOptions<TDetail>) {
  const {
    initialClaimId,
    listClaims,
    loadDetail,
    onDetailLoaded,
    queueErrorMessage = 'Failed to load queue',
    detailErrorMessage = 'Failed to load claim detail',
  } = options;

  const [queue, setQueue] = useState<ClaimQueueItemResponse[]>([]);
  const [selectedId, setSelectedIdState] = useState<number | null>(initialClaimId ?? null);
  const [detail, setDetail] = useState<TDetail | null>(null);
  const [loading, setLoading] = useState(false);
  const [detailLoading, setDetailLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [detailError, setDetailError] = useState<string | null>(null);
  const [detailRevision, setDetailRevision] = useState(0);
  const onDetailLoadedRef = useRef(onDetailLoaded);
  const selectedIdRef = useRef<number | null>(initialClaimId ?? null);
  const detailRequestIdRef = useRef(0);
  onDetailLoadedRef.current = onDetailLoaded;
  selectedIdRef.current = selectedId;

  const beginDetailLoad = useCallback(() => {
    detailRequestIdRef.current += 1;
    setDetail(null);
    setDetailLoading(true);
    setDetailError(null);
  }, []);

  const setSelectedId = useCallback((claimId: number | null) => {
    if (claimId == null) {
      selectedIdRef.current = null;
      setSelectedIdState(null);
      detailRequestIdRef.current += 1;
      setDetail(null);
      setDetailLoading(false);
      setDetailError(null);
      return;
    }

    const isReselect = selectedIdRef.current === claimId;
    selectedIdRef.current = claimId;
    setSelectedIdState(claimId);

    if (isReselect) {
      setDetailRevision(prev => prev + 1);
      return;
    }

    beginDetailLoad();
  }, [beginDetailLoad]);

  const refreshQueue = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const data = await listClaims();
      setQueue(data);
      if (data.length === 0) {
        selectedIdRef.current = null;
        setSelectedIdState(null);
        detailRequestIdRef.current += 1;
        setDetail(null);
        setDetailLoading(false);
        setDetailError(null);
        return;
      }
      const currentId = selectedIdRef.current;
      if (currentId != null && data.some(item => item.claimId === currentId)) {
        return;
      }
      setSelectedId(data[0].claimId);
    } catch (e) {
      setError(toUserMessage(e, queueErrorMessage));
    } finally {
      setLoading(false);
    }
  }, [listClaims, queueErrorMessage, setSelectedId]);

  useEffect(() => {
    void refreshQueue();
  }, []); // eslint-disable-line react-hooks/exhaustive-deps

  useEffect(() => {
    if (selectedId == null) {
      setDetail(null);
      setDetailLoading(false);
      setDetailError(null);
      return;
    }

    const requestId = ++detailRequestIdRef.current;
    setDetail(null);
    setDetailLoading(true);
    setDetailError(null);

    void (async () => {
      try {
        const data = await loadDetail(selectedId);
        if (requestId !== detailRequestIdRef.current) return;
        setDetail(data);
        onDetailLoadedRef.current?.(data);
      } catch (e) {
        if (requestId !== detailRequestIdRef.current) return;
        setDetailError(toUserMessage(e, detailErrorMessage));
        setDetail(null);
      } finally {
        if (requestId === detailRequestIdRef.current) {
          setDetailLoading(false);
        }
      }
    })();
  }, [selectedId, detailRevision, loadDetail, detailErrorMessage]);

  const refreshAll = useCallback(async () => {
    if (selectedIdRef.current != null) {
      beginDetailLoad();
    }
    await refreshQueue();
    setDetailRevision(prev => prev + 1);
  }, [refreshQueue, beginDetailLoad]);

  const reloadDetail = useCallback(() => {
    if (selectedIdRef.current == null) {
      detailRequestIdRef.current += 1;
      setDetail(null);
      setDetailLoading(false);
      setDetailError(null);
      return;
    }
    beginDetailLoad();
    setDetailRevision(prev => prev + 1);
  }, [beginDetailLoad]);

  return {
    queue,
    selectedId,
    setSelectedId,
    detail,
    loading,
    detailLoading,
    error,
    detailError,
    setError,
    setDetailError,
    refreshQueue,
    reloadDetail,
    refreshAll,
    beginDetailLoad,
  };
}
