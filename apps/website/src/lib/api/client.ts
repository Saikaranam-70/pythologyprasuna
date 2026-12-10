const PUBLIC_API_URL =
  process.env.NEXT_PUBLIC_API_URL?.replace(/\/$/, "") || "http://localhost:8080/api/v1";

const SERVER_API_URL =
  process.env.BACKEND_INTERNAL_URL?.replace(/\/$/, "") || PUBLIC_API_URL;

const READER_SESSION_KEY = "kqm_reader_session";

export interface ReaderSession {
  accessToken: string;
  refreshToken: string;
  userId: string;
  email: string;
}

export interface ApiEnvelope<T> {
  success: boolean;
  data: T | null;
  error?: {
    code?: string;
    message?: string;
  } | null;
}

export function getReaderSession(): ReaderSession | null {
  if (typeof window === "undefined") return null;
  try {
    const raw = window.sessionStorage.getItem(READER_SESSION_KEY);
    if (!raw) return null;
    return JSON.parse(raw) as ReaderSession;
  } catch {
    return null;
  }
}

export function saveReaderSession(session: ReaderSession): void {
  if (typeof window === "undefined") return;
  try {
    window.sessionStorage.setItem(READER_SESSION_KEY, JSON.stringify(session));
  } catch {
    // Ignore storage quota errors
  }
}

export function clearReaderSession(): void {
  if (typeof window === "undefined") return;
  try {
    window.sessionStorage.removeItem(READER_SESSION_KEY);
  } catch {
    // Ignore storage errors
  }
}

export function getApiBaseUrl(): string {
  return typeof window === "undefined" ? SERVER_API_URL : PUBLIC_API_URL;
}

export async function apiFetch<T>(
  path: string,
  init?: RequestInit & { timeoutMs?: number }
): Promise<ApiEnvelope<T>> {
  const baseUrl = getApiBaseUrl();
  const controller = new AbortController();
  const timeout = setTimeout(() => controller.abort(), init?.timeoutMs ?? 12000);

  const session = typeof window !== "undefined" ? getReaderSession() : null;
  const authHeader: Record<string, string> = session?.accessToken
    ? { Authorization: `Bearer ${session.accessToken}` }
    : {};

  try {
    const res = await fetch(`${baseUrl}${path}`, {
      ...init,
      headers: {
        "Content-Type": "application/json",
        ...authHeader,
        ...(init?.headers ?? {}),
      },
      signal: controller.signal,
    });

    if (res.status === 401 && typeof window !== "undefined") {
      clearReaderSession();
    }

    if (!res.ok) {
      const errorBody = await res.json().catch(() => null);
      return {
        success: false,
        data: null,
        error: {
          code: errorBody?.error?.code ?? `HTTP_${res.status}`,
          message: errorBody?.error?.message ?? `Request failed (${res.status})`,
        },
      };
    }

    const payload = (await res.json()) as ApiEnvelope<T>;
    return payload;
  } catch {
    return {
      success: false,
      data: null,
      error: {
        code: "BACKEND_UNAVAILABLE",
        message: "Publishing API service is not connected yet.",
      },
    };
  } finally {
    clearTimeout(timeout);
  }
}
