import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { AnalysisTaskQueryResponse, AnalysisTaskStatus } from '../types/claimAnalysis.types';
import { getAnalysisTask } from '../api/claimAnalysisApi';
import { ApiError, toUserMessage } from '../api/httpClient';

const MAX_NETWORK_RETRIES = 3;

export function useAnalysisTaskPolling(params: {
  taskId?: number | null;
  enabled?: boolean;
  intervalMs?: number;
  onSucceeded?: (task: AnalysisTaskQueryResponse) => void | Promise<void>;
  onFailed?: (task: AnalysisTaskQueryResponse) => void;
  onNetworkError?: (message: string) => void;
}) {
  const { taskId, enabled = true, intervalMs = 1500, onSucceeded, onFailed, onNetworkError } = params;
  const [task, setTask] = useState<AnalysisTaskQueryResponse | null>(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const timerRef = useRef<number | null>(null);
  const successHandledRef = useRef<string | null>(null);
  const failedHandledRef = useRef<string | null>(null);
  const networkRetryRef = useRef(0);
  const callbacksRef = useRef({ onSucceeded, onFailed, onNetworkError });
  callbacksRef.current = { onSucceeded, onFailed, onNetworkError };

  const stop = useCallback(() => {
    if (timerRef.current) {
      window.clearTimeout(timerRef.current);
      timerRef.current = null;
    }
  }, []);

  const pollOnce = useCallback(async () => {
    if (!taskId || !enabled) return;
    try {
      setLoading(true);
      const data = await getAnalysisTask(taskId);
      networkRetryRef.current = 0;
      setTask(data);
      setError(null);

      if (data.status === 'SUCCEEDED') {
        stop();
        if (successHandledRef.current !== data.requestId) {
          successHandledRef.current = data.requestId;
          await callbacksRef.current.onSucceeded?.(data);
        }
        return;
      }
      if (data.status === 'FAILED') {
        stop();
        if (failedHandledRef.current !== data.requestId) {
          failedHandledRef.current = data.requestId;
          callbacksRef.current.onFailed?.(data);
        }
        return;
      }
      timerRef.current = window.setTimeout(() => { void pollOnce(); }, intervalMs);
    } catch (e) {
      const message = toUserMessage(e, 'Polling failed');
      const isNetwork = e instanceof ApiError && e.isNetworkError;
      if (isNetwork && networkRetryRef.current < MAX_NETWORK_RETRIES) {
        networkRetryRef.current += 1;
        timerRef.current = window.setTimeout(() => { void pollOnce(); }, intervalMs * networkRetryRef.current);
        return;
      }
      setError(message);
      callbacksRef.current.onNetworkError?.(message);
      stop();
    } finally {
      setLoading(false);
    }
  }, [taskId, enabled, intervalMs, stop]);

  useEffect(() => {
    successHandledRef.current = null;
    failedHandledRef.current = null;
    networkRetryRef.current = 0;
    setTask(null);
    setError(null);
    stop();
    if (taskId && enabled) void pollOnce();
    return () => stop();
  }, [taskId, enabled, pollOnce, stop]);

  const status: AnalysisTaskStatus | null = task?.status ?? null;
  return useMemo(() => ({
    task,
    status,
    loading,
    error,
    refresh: pollOnce,
    stop,
    isSucceeded: status === 'SUCCEEDED',
    isFailed: status === 'FAILED',
    isTerminal: status === 'SUCCEEDED' || status === 'FAILED',
  }), [task, status, loading, error, pollOnce, stop]);
}
