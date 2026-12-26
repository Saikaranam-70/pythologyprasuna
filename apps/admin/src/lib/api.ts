import { getSessionSnapshot, clearAdminSession } from "./auth";

const PROD_FALLBACK_API = "https://api.pathologyprasuna.com/api/v1";

export const API_BASE =
  process.env.NEXT_PUBLIC_API_URL?.replace(/\/$/, "") ||
  (process.env.NODE_ENV === "production" ? PROD_FALLBACK_API : "http://localhost:8080/api/v1");

export interface ApiEnvelope<T> {
  success: boolean;
  data: T | null;
  error?: { code?: string; message?: string } | null;
}

export async function adminFetch<T>(
  path: string,
  init?: RequestInit
): Promise<ApiEnvelope<T>> {
  const session = typeof window !== "undefined" ? getSessionSnapshot() : null;
  const headers: Record<string, string> = {
    "Content-Type": "application/json",
    ...(init?.headers as Record<string, string> | undefined),
  };
  if (session?.accessToken) {
    headers.Authorization = `Bearer ${session.accessToken}`;
  }

  try {
    const res = await fetch(`${API_BASE}${path}`, { ...init, headers });
    if (res.status === 401 && typeof window !== "undefined") {
      clearAdminSession();
    }
    if (!res.ok) {
      const errBody = await res.json().catch(() => null);
      return {
        success: false,
        data: null,
        error: {
          code: errBody?.error?.code ?? `HTTP_${res.status}`,
          message: errBody?.error?.message ?? `Request failed (${res.status})`,
        },
      };
    }
    return (await res.json()) as ApiEnvelope<T>;
  } catch {
    return {
      success: false,
      data: null,
      error: {
        code: "BACKEND_OFFLINE",
        message: "Spring Boot Admin API is currently offline.",
      },
    };
  }
}

export async function adminUpload<T>(
  path: string,
  formData: FormData
): Promise<ApiEnvelope<T>> {
  const session = typeof window !== "undefined" ? getSessionSnapshot() : null;
  const headers: Record<string, string> = {};
  if (session?.accessToken) {
    headers.Authorization = `Bearer ${session.accessToken}`;
  }

  try {
    const res = await fetch(`${API_BASE}${path}`, {
      method: "POST",
      headers,
      body: formData,
    });
    if (res.status === 401 && typeof window !== "undefined") {
      clearAdminSession();
    }
    if (!res.ok) {
      const errBody = await res.json().catch(() => null);
      return {
        success: false,
        data: null,
        error: {
          code: errBody?.error?.code ?? `HTTP_${res.status}`,
          message: errBody?.error?.message ?? `Upload failed (${res.status})`,
        },
      };
    }
    return (await res.json()) as ApiEnvelope<T>;
  } catch {
    return {
      success: false,
      data: null,
      error: {
        code: "BACKEND_OFFLINE",
        message: "Spring Boot Admin API is currently offline.",
      },
    };
  }
}
