"use client";

import React, { createContext, useContext, useEffect, useState, useSyncExternalStore } from "react";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { ToastProvider } from "@/components/ui/toast";
import {
  ADMIN_AUTH_COOKIE,
  type AdminSession,
  clearAdminSession,
  getSessionSnapshot,
  saveAdminSession,
  subscribeSession,
} from "@/lib/auth";

type ThemeMode = "light" | "dark";

interface AdminContextValue {
  session: AdminSession | null;
  loginSession: (s: AdminSession) => void;
  logoutSession: () => void;
  theme: ThemeMode;
  toggleTheme: () => void;
}

const AdminContext = createContext<AdminContextValue | undefined>(undefined);

const THEME_KEY = "kqm-admin-theme";
const THEME_EVENT = "kqm-admin-theme-change";

function subscribeTheme(cb: () => void) {
  window.addEventListener("storage", cb);
  window.addEventListener(THEME_EVENT, cb);
  return () => {
    window.removeEventListener("storage", cb);
    window.removeEventListener(THEME_EVENT, cb);
  };
}

function getThemeSnapshot(): ThemeMode {
  return window.localStorage.getItem(THEME_KEY) === "dark" ? "dark" : "light";
}

export function AdminProviders({ children }: { children: React.ReactNode }) {
  const [queryClient] = useState(
    () =>
      new QueryClient({
        defaultOptions: { queries: { staleTime: 30_000, retry: 1 } },
      })
  );

  const session = useSyncExternalStore(subscribeSession, getSessionSnapshot, () => null);
  const theme = useSyncExternalStore(subscribeTheme, getThemeSnapshot, () => "light" as const);

  useEffect(() => {
    document.documentElement.classList.toggle("dark", theme === "dark");
  }, [theme]);

  useEffect(() => {
    if (!getSessionSnapshot() && document.cookie.includes(`${ADMIN_AUTH_COOKIE}=1`)) {
      clearAdminSession();
    }
  }, []);

  const toggleTheme = () => {
    const next: ThemeMode = theme === "light" ? "dark" : "light";
    window.localStorage.setItem(THEME_KEY, next);
    document.documentElement.classList.toggle("dark", next === "dark");
    window.dispatchEvent(new Event(THEME_EVENT));
  };

  return (
    <QueryClientProvider client={queryClient}>
      <AdminContext.Provider
        value={{
          session,
          loginSession: saveAdminSession,
          logoutSession: clearAdminSession,
          theme,
          toggleTheme,
        }}
      >
        <ToastProvider>{children}</ToastProvider>
      </AdminContext.Provider>
    </QueryClientProvider>
  );
}

export function useAdminAuth() {
  const ctx = useContext(AdminContext);
  if (!ctx) throw new Error("useAdminAuth must be used inside AdminProviders");
  return ctx;
}
