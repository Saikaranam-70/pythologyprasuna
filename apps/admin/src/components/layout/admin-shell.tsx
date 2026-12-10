"use client";

import React, { useEffect, useState, useSyncExternalStore } from "react";
import Link from "next/link";
import Image from "next/image";
import { usePathname, useRouter } from "next/navigation";
import {
  LayoutDashboard,
  BookOpen,
  Users,
  Layers,
  ShoppingCart,
  Smartphone,
  MessageSquare,
  FileText,
  Settings,
  ShieldCheck,
  UserCheck,
  LogOut,
  Sun,
  Moon,
  Menu,
  X,
} from "lucide-react";
import { useAdminAuth } from "@/components/providers/admin-providers";
import { Badge, Button } from "@/components/ui/primitives";
import { useToast } from "@/components/ui/toast";
import { adminFetch } from "@/lib/api";
import { cn } from "@/lib/utils";
import type { AdminRole } from "@/lib/auth";

interface NavItem {
  href: string;
  label: string;
  icon: React.ComponentType<{ className?: string }>;
  roles?: AdminRole[];
}

const NAV_ITEMS: NavItem[] = [
  { href: "/", label: "Dashboard", icon: LayoutDashboard },
  {
    href: "/books",
    label: "Books & Uploads",
    icon: BookOpen,
    roles: ["SUPER_ADMIN", "ADMINISTRATOR", "BOOK_MANAGER", "READ_ONLY_ANALYST"],
  },
  {
    href: "/authors",
    label: "Authors",
    icon: UserCheck,
    roles: ["SUPER_ADMIN", "ADMINISTRATOR", "BOOK_MANAGER"],
  },
  {
    href: "/categories",
    label: "Categories",
    icon: Layers,
    roles: ["SUPER_ADMIN", "ADMINISTRATOR", "BOOK_MANAGER", "CONTENT_MANAGER"],
  },
  {
    href: "/orders",
    label: "Orders & Payments",
    icon: ShoppingCart,
    roles: ["SUPER_ADMIN", "ADMINISTRATOR", "ORDER_MANAGER", "FINANCE_MANAGER", "READ_ONLY_ANALYST"],
  },
  {
    href: "/customers",
    label: "Customers",
    icon: Users,
    roles: ["SUPER_ADMIN", "ADMINISTRATOR", "CUSTOMER_SUPPORT"],
  },
  {
    href: "/device-requests",
    label: "Device Requests",
    icon: Smartphone,
    roles: ["SUPER_ADMIN", "ADMINISTRATOR", "CUSTOMER_SUPPORT"],
  },
  {
    href: "/reviews",
    label: "Reviews",
    icon: MessageSquare,
    roles: ["SUPER_ADMIN", "ADMINISTRATOR", "CUSTOMER_SUPPORT", "CONTENT_MANAGER"],
  },
  {
    href: "/cms",
    label: "Website CMS",
    icon: FileText,
    roles: ["SUPER_ADMIN", "ADMINISTRATOR", "CONTENT_MANAGER"],
  },
  {
    href: "/settings",
    label: "System Settings",
    icon: Settings,
    roles: ["SUPER_ADMIN", "ADMINISTRATOR"],
  },
  {
    href: "/audit-logs",
    label: "Audit Logs",
    icon: ShieldCheck,
    roles: ["SUPER_ADMIN", "ADMINISTRATOR", "FINANCE_MANAGER", "READ_ONLY_ANALYST"],
  },
];

const emptySubscribe = () => () => {};

export function AdminShell({ children }: { children: React.ReactNode }) {
  const pathname = usePathname();
  const router = useRouter();
  const toast = useToast();
  const { session, logoutSession, theme, toggleTheme } = useAdminAuth();
  const [sidebarOpen, setSidebarOpen] = useState(false);
  const [loggingOut, setLoggingOut] = useState(false);
  const mounted = useSyncExternalStore(
    emptySubscribe,
    () => true,
    () => false
  );

  const isLoginRoute = pathname === "/login";

  useEffect(() => {
    if (!mounted) return;
    if (!isLoginRoute && !session) {
      const target =
        pathname && pathname !== "/" ? `/login?next=${encodeURIComponent(pathname)}` : "/login";
      router.replace(target);
    }
  }, [mounted, isLoginRoute, session, pathname, router]);

  if (isLoginRoute) {
    return <>{children}</>;
  }

  if (!mounted || !session) {
    return (
      <div className="min-h-screen flex items-center justify-center bg-canvas px-4 text-ink">
        <div className="w-full max-w-sm rounded-xl border border-line bg-surface p-6 text-center space-y-3 shadow-sm">
          <div className="mx-auto flex h-11 w-11 items-center justify-center rounded-full bg-crimson/10 text-crimson">
            <ShieldCheck className="h-5 w-5" />
          </div>
          <p className="font-serif text-lg font-bold text-ink">Administrator Sign In Required</p>
          <p className="text-xs text-ink-muted">
            Redirecting to the KQM Admin authentication console...
          </p>
          <Link href="/login" className="inline-block pt-1">
            <Button variant="primary" size="sm">
              Go to Admin Sign In
            </Button>
          </Link>
        </div>
      </div>
    );
  }

  const userRoles = session.roles ?? [];
  const visibleItems = NAV_ITEMS.filter(
    (item) => !item.roles || item.roles.some((r) => userRoles.includes(r))
  );
  const matchedNav = NAV_ITEMS.find((item) =>
    item.href === "/" ? pathname === "/" : pathname.startsWith(item.href)
  );
  const hasRouteAccess =
    !matchedNav?.roles || matchedNav.roles.some((r) => userRoles.includes(r));

  const handleLogout = async () => {
    setLoggingOut(true);
    try {
      if (session?.refreshToken) {
        await adminFetch("/auth/logout", {
          method: "POST",
          body: JSON.stringify({ refreshToken: session.refreshToken }),
        });
      }
      logoutSession();
      toast.info("Signed out of Admin Console");
      router.push("/login");
    } finally {
      setLoggingOut(false);
    }
  };

  return (
    <div className="min-h-screen flex bg-canvas text-ink">
      {/* Desktop Sidebar */}
      <aside className="hidden lg:flex w-64 shrink-0 flex-col border-r border-line bg-surface">
        <div className="flex items-center gap-3 border-b border-line px-5 py-4">
          <div className="relative h-10 w-10 shrink-0 overflow-hidden rounded-full border border-gold/50 bg-white">
            <Image
              src="/images/brand/kqm-logo-192.png"
              alt="Knowledge of Quantum Medicine"
              fill
              sizes="40px"
              className="object-contain p-0.5"
            />
          </div>
          <div className="min-w-0">
            <p className="font-serif text-sm font-bold leading-tight text-ink truncate">
              KQM Admin
            </p>
            <p className="text-[11px] text-ink-muted truncate">Publishing Console</p>
          </div>
        </div>

        <nav className="flex-1 overflow-y-auto px-3 py-4 space-y-1">
          {visibleItems.map((item) => {
            const Icon = item.icon;
            const active =
              item.href === "/" ? pathname === "/" : pathname.startsWith(item.href);
            return (
              <Link
                key={item.href}
                href={item.href}
                className={cn(
                  "flex items-center gap-3 rounded-lg px-3 py-2.5 text-sm font-medium transition-colors",
                  active
                    ? "bg-crimson text-white shadow-sm"
                    : "text-ink-secondary hover:bg-subtle hover:text-ink"
                )}
              >
                <Icon className="h-4 w-4 shrink-0" />
                <span>{item.label}</span>
              </Link>
            );
          })}
        </nav>

        <div className="border-t border-line p-4 space-y-3">
          <div className="space-y-2">
            <p className="text-xs font-medium text-ink truncate">{session.email}</p>
            <div className="flex flex-wrap gap-1">
              {session.roles.map((r) => (
                <Badge key={r} variant="gold" className="text-[10px]">
                  {r}
                </Badge>
              ))}
            </div>
            <Button
              variant="outline"
              size="sm"
              className="w-full"
              loading={loggingOut}
              loadingText="Signing Out..."
              onClick={handleLogout}
            >
              <LogOut className="h-3.5 w-3.5" /> Sign Out
            </Button>
          </div>
        </div>
      </aside>

      {/* Main Content Area */}
      <div className="flex-1 flex flex-col min-w-0">
        <header className="sticky top-0 z-30 flex items-center justify-between border-b border-line bg-surface/95 px-4 py-3 backdrop-blur sm:px-6">
          <div className="flex items-center gap-3">
            <button
              type="button"
              onClick={() => setSidebarOpen((p) => !p)}
              aria-label="Toggle sidebar"
              className="lg:hidden rounded-md border border-line p-2 text-ink cursor-pointer"
            >
              {sidebarOpen ? <X className="h-4 w-4" /> : <Menu className="h-4 w-4" />}
            </button>
            <div>
              <span className="text-xs font-semibold uppercase tracking-widest text-crimson">
                Knowledge of Quantum Medicine
              </span>
              <span className="hidden sm:inline text-xs text-ink-muted ml-2">
                &bull; pathologyprasunna.com &bull; JSS Ecosystem
              </span>
            </div>
          </div>

          <div className="flex items-center gap-2">
            <button
              type="button"
              onClick={toggleTheme}
              aria-label="Toggle theme"
              className="inline-flex h-9 w-9 items-center justify-center rounded-md border border-line bg-canvas text-ink-secondary hover:text-crimson cursor-pointer"
            >
              {theme === "light" ? <Moon className="h-4 w-4" /> : <Sun className="h-4 w-4 text-gold" />}
            </button>
          </div>
        </header>

        {sidebarOpen && (
          <nav className="lg:hidden border-b border-line bg-surface p-3 space-y-1">
            {visibleItems.map((item) => {
              const Icon = item.icon;
              return (
                <Link
                  key={item.href}
                  href={item.href}
                  onClick={() => setSidebarOpen(false)}
                  className="flex items-center gap-3 rounded-md px-3 py-2 text-sm text-ink-secondary hover:bg-subtle"
                >
                  <Icon className="h-4 w-4" />
                  <span>{item.label}</span>
                </Link>
              );
            })}
          </nav>
        )}

        <main className="flex-1 p-4 sm:p-6 lg:p-8 max-w-7xl w-full mx-auto">
          {hasRouteAccess ? (
            children
          ) : (
            <div className="rounded-xl border border-line bg-surface p-8 text-center space-y-2">
              <ShieldCheck className="h-7 w-7 text-crimson mx-auto" />
              <p className="font-serif text-lg font-bold text-ink">Access Restricted</p>
              <p className="text-sm text-ink-muted">
                Your assigned role does not grant permission to view this section.
              </p>
            </div>
          )}
        </main>
      </div>
    </div>
  );
}
