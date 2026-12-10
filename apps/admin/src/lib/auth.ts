export type AdminRole =
  | "SUPER_ADMIN"
  | "ADMINISTRATOR"
  | "BOOK_MANAGER"
  | "CONTENT_MANAGER"
  | "ORDER_MANAGER"
  | "CUSTOMER_SUPPORT"
  | "FINANCE_MANAGER"
  | "READ_ONLY_ANALYST";

export interface AdminSession {
  accessToken: string;
  refreshToken: string;
  userId: string;
  email: string;
  roles: AdminRole[];
}

const SESSION_KEY = "kqm-admin-session-v1";
const SESSION_EVENT = "kqm-admin-session-event";
export const ADMIN_AUTH_COOKIE = "kqm_admin_auth";

let cachedRaw: string | null = null;
let cachedSession: AdminSession | null = null;

export function isJwtExpired(token: string): boolean {
  try {
    const payload = JSON.parse(atob(token.split(".")[1]));
    if (typeof payload.exp !== "number") return false;
    return payload.exp * 1000 <= Date.now() + 10_000;
  } catch {
    return true;
  }
}

export function subscribeSession(cb: () => void) {
  window.addEventListener("storage", cb);
  window.addEventListener(SESSION_EVENT, cb);
  return () => {
    window.removeEventListener("storage", cb);
    window.removeEventListener(SESSION_EVENT, cb);
  };
}

export function getSessionSnapshot(): AdminSession | null {
  try {
    const raw = window.localStorage.getItem(SESSION_KEY);
    if (raw !== cachedRaw) {
      cachedRaw = raw;
      cachedSession = raw ? (JSON.parse(raw) as AdminSession) : null;
    }
    if (cachedSession && (!cachedSession.accessToken || isJwtExpired(cachedSession.accessToken))) {
      return null;
    }
    return cachedSession;
  } catch {
    return null;
  }
}

export function saveAdminSession(session: AdminSession) {
  const raw = JSON.stringify(session);
  cachedRaw = raw;
  cachedSession = session;
  window.localStorage.setItem(SESSION_KEY, raw);
  document.cookie = `${ADMIN_AUTH_COOKIE}=1; path=/; SameSite=Lax`;
  window.dispatchEvent(new Event(SESSION_EVENT));
}

export function clearAdminSession() {
  cachedRaw = null;
  cachedSession = null;
  window.localStorage.removeItem(SESSION_KEY);
  document.cookie = `${ADMIN_AUTH_COOKIE}=; path=/; Max-Age=0; SameSite=Lax`;
  window.dispatchEvent(new Event(SESSION_EVENT));
}

export function parseRolesFromJwt(token: string): AdminRole[] {
  try {
    const payload = JSON.parse(atob(token.split(".")[1]));
    const auths: string[] = payload.authorities || [];
    return auths.map((a) => a.replace(/^ROLE_/, "") as AdminRole);
  } catch {
    return [];
  }
}
