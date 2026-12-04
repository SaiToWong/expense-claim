import { clearAuthSession, getAuthToken } from './authStorage';
import { statusFallbackMessage, translateBackendMessage } from '../utils/errorMessages';

export class ApiError extends Error {
  readonly status?: number;
  readonly isNetworkError: boolean;
  readonly rawMessage?: string;

  constructor(message: string, options?: { status?: number; isNetworkError?: boolean; cause?: unknown; rawMessage?: string }) {
    super(message);
    this.name = 'ApiError';
    this.status = options?.status;
    this.isNetworkError = options?.isNetworkError ?? false;
    this.rawMessage = options?.rawMessage;
    if (options?.cause !== undefined) {
      Object.defineProperty(this, 'cause', { configurable: true, writable: true, value: options.cause });
    }
  }
}

function isAbortError(error: unknown): boolean {
  return error instanceof DOMException && error.name === 'AbortError';
}

function isNetworkFailure(error: unknown): boolean {
  if (error instanceof TypeError) return true;
  if (error instanceof ApiError) return error.isNetworkError;
  return false;
}

function mergeHeaders(init?: RequestInit): Headers {
  const headers = new Headers(init?.headers ?? undefined);
  const token = getAuthToken();
  if (token) {
    headers.set('Authorization', `Bearer ${token}`);
  }
  return headers;
}

interface ApiErrorBody {
  message?: string;
  error?: string;
}

function extractServerMessage(rawText: string): string | undefined {
  const trimmed = rawText.trim();
  if (!trimmed) return undefined;
  try {
    const body = JSON.parse(trimmed) as ApiErrorBody;
    const message = body.message?.trim() || body.error?.trim();
    return message || undefined;
  } catch {
    if (trimmed.startsWith('{') || trimmed.startsWith('[')) return undefined;
    return trimmed;
  }
}

function buildApiError(status: number, rawText: string): ApiError {
  const serverMessage = extractServerMessage(rawText);
  const rawMessage = serverMessage ?? rawText.trim();
  const friendlyMessage = serverMessage
    ? translateBackendMessage(serverMessage, status)
    : statusFallbackMessage(status);

  if (status === 401) {
    clearAuthSession();
  }

  return new ApiError(friendlyMessage, { status, rawMessage: rawMessage || undefined });
}

async function parseJsonSafe<T>(res: Response): Promise<T> {
  const text = await res.text();
  if (!res.ok) {
    throw buildApiError(res.status, text);
  }
  if (!text.trim()) {
    throw new ApiError('Empty response from server', { status: res.status });
  }
  try {
    return JSON.parse(text) as T;
  } catch (cause) {
    throw new ApiError('Invalid JSON response from server', { status: res.status, cause });
  }
}

/**
 * Company deploy serves the built UI from the API process.
 * A production build always uses the page's own host, so http://<server-ip>/ calls /api there.
 * It does not call localhost:8080. Dev may prepend VITE_API_BASE_URL; leave that empty to use the Vite proxy.
 */
export function resolveApiUrl(input: RequestInfo | URL): RequestInfo | URL {
  if (typeof input !== 'string' || !input.startsWith('/')) {
    return input;
  }
  if (import.meta.env.PROD) {
    return input;
  }
  const base = (import.meta.env.VITE_API_BASE_URL ?? '').trim().replace(/\/$/, '');
  if (!base) {
    return input;
  }
  return base + input;
}

export async function apiFetch<T>(input: RequestInfo | URL, init?: RequestInit): Promise<T> {
  try {
    const res = await fetch(resolveApiUrl(input), { credentials: 'include', ...init, headers: mergeHeaders(init) });
    return await parseJsonSafe<T>(res);
  } catch (error) {
    if (error instanceof ApiError) throw error;
    if (isAbortError(error)) {
      throw new ApiError('Request was cancelled', { isNetworkError: true, cause: error });
    }
    if (isNetworkFailure(error)) {
      throw new ApiError('Network error — please check your connection and try again', {
        isNetworkError: true,
        cause: error,
      });
    }
    throw new ApiError(error instanceof Error ? error.message : 'Unexpected request failure', { cause: error });
  }
}

export function toUserMessage(error: unknown, fallback: string): string {
  if (error instanceof ApiError) {
    return error.message || statusFallbackMessage(error.status) || fallback;
  }
  if (error instanceof Error && error.message.trim()) {
    return translateBackendMessage(error.message);
  }
  return fallback;
}
