import { useQuery } from "@tanstack/react-query";
import { useEffect, useRef, useState } from "react";
import { Link, NavLink, Outlet, useLocation, useNavigate } from "react-router-dom";
import { notificationsApi } from "@shared/api/erpApi";
import { useAuth } from "@shared/contexts/AuthContext";
import {
  Bell,
  ChevronLeft,
  ChevronRight,
  ExternalLink,
  LogIn,
  LogOut,
  Menu,
  Search,
  UserCircle2,
  X,
} from "lucide-react";
import { BrandLogo } from "@shared/components/common/BrandLogo";
import { Button } from "@shared/components/ui/button";
import { Input } from "@shared/components/ui/input";
import { usePortalUi } from "@shared/contexts/PortalUiContext";
import type { NavItem } from "@shared/types/navigation";
import { cn } from "@shared/utils/cn";

interface PortalSwitchLink {
  label: string;
  to: string;
  external?: boolean;
}

interface PortalLayoutProps {
  portalTitle: string;
  portalSubtitle: string;
  navItems: NavItem[];
  roleLabel: string;
  signInPath?: string;
  signInLabel?: string;
  notificationPath?: string;
  publicWebsiteHref?: string;
  publicWebsiteExternal?: boolean;
  publicWebsiteLabel?: string;
  portalSwitchLinks?: PortalSwitchLink[];
}

export function PortalLayout({
  portalTitle,
  portalSubtitle,
  navItems,
  roleLabel,
  signInPath = "/portal",
  signInLabel = "Sign In / Register",
  notificationPath = "/notifications",
  publicWebsiteHref = "/",
  publicWebsiteExternal = false,
  publicWebsiteLabel = "Public Website",
  portalSwitchLinks = [],
}: PortalLayoutProps) {
  const {
    sidebarCollapsed,
    toggleSidebar,
    mobileMenuOpen,
    setMobileMenuOpen,
    globalSearch,
    setGlobalSearch,
  } = usePortalUi();

  const navigate = useNavigate();
  const location = useLocation();
  const { user, logout } = useAuth();
  const [notifOpen, setNotifOpen] = useState(false);
  const [accountOpen, setAccountOpen] = useState(false);
  const notifContainerRef = useRef<HTMLDivElement>(null);
  const accountContainerRef = useRef<HTMLDivElement>(null);

  const notifQuery = useQuery({
    queryKey: ["portal-header-notifications", user?.userId],
    queryFn: () => notificationsApi.list(),
    enabled: Boolean(user),
    refetchInterval: 30000,
  });

  useEffect(() => {
    setNotifOpen(false);
    setAccountOpen(false);
  }, [location.pathname]);

  useEffect(() => {
    if (!notifOpen && !accountOpen) return;

    const handlePointerDown = (event: MouseEvent | TouchEvent) => {
      const target = event.target as Node | null;
      if (!target) return;
      if (notifOpen && notifContainerRef.current && !notifContainerRef.current.contains(target)) {
        setNotifOpen(false);
      }
      if (accountOpen && accountContainerRef.current && !accountContainerRef.current.contains(target)) {
        setAccountOpen(false);
      }
    };

    const handleKeyDown = (event: KeyboardEvent) => {
      if (event.key === "Escape") {
        setNotifOpen(false);
        setAccountOpen(false);
      }
    };

    document.addEventListener("mousedown", handlePointerDown);
    document.addEventListener("touchstart", handlePointerDown);
    document.addEventListener("keydown", handleKeyDown);
    return () => {
      document.removeEventListener("mousedown", handlePointerDown);
      document.removeEventListener("touchstart", handlePointerDown);
      document.removeEventListener("keydown", handleKeyDown);
    };
  }, [notifOpen, accountOpen]);

  const handleSignOut = async () => {
    setMobileMenuOpen(false);
    await logout();
    navigate(signInPath);
  };

  const notifTargetRoute = notificationPath;

  useEffect(() => {
    document.title = `${portalTitle} | Business Management System`;
    return () => {
      document.title = "Sree Selvan Industries | Business Management System";
    };
  }, [portalTitle]);

  const filteredItems = globalSearch.trim()
    ? navItems.filter((item) =>
        item.label.toLowerCase().includes(globalSearch.toLowerCase())
      )
    : navItems;

  return (
    <div className="flex min-h-screen bg-[#F8FAFC] text-[#171717]">
      {/* Desktop Sidebar (fixed on viewport while scrolling page content) */}
      <aside
        className={cn(
          "hidden lg:fixed lg:inset-y-0 lg:left-0 lg:z-40 lg:flex lg:flex-col lg:border-r lg:border-slate-800 lg:bg-[#1E293B] lg:text-slate-100 transition-all duration-200",
          sidebarCollapsed ? "lg:w-20" : "lg:w-64"
        )}
      >
        <div className="flex h-16 items-center justify-between border-b border-slate-700/70 px-4">
          <BrandLogo compact={sidebarCollapsed} darkSurface />
          <button
            type="button"
            onClick={toggleSidebar}
            className="rounded-md p-1.5 text-slate-300 hover:bg-slate-700 hover:text-white"
            aria-label={sidebarCollapsed ? "Expand sidebar" : "Collapse sidebar"}
          >
            {sidebarCollapsed ? (
              <ChevronRight className="h-4 w-4" />
            ) : (
              <ChevronLeft className="h-4 w-4" />
            )}
          </button>
        </div>

        {!sidebarCollapsed && (
          <div className="border-b border-slate-700/70 px-4 py-3">
            <p className="text-[11px] font-semibold uppercase tracking-wider text-orange-400">
              {portalSubtitle}
            </p>
            <p className="mt-0.5 text-xs text-slate-300 truncate">
              {portalTitle}
            </p>
          </div>
        )}

        <nav className="sidebar-scroll flex-1 space-y-1 overflow-y-auto px-3 py-4" aria-label="Sidebar navigation">
          {filteredItems.map((item) => {
            const Icon = item.icon;
            return (
              <NavLink
                key={item.to}
                to={item.to}
                title={sidebarCollapsed ? item.label : undefined}
                className={({ isActive }) =>
                  cn(
                    "group flex items-center justify-between rounded-lg px-3 py-2 text-sm font-medium transition-colors",
                    isActive
                      ? "bg-[#F97316] text-white shadow-sm"
                      : "text-slate-300 hover:bg-slate-800 hover:text-white"
                  )
                }
              >
                <span className="flex items-center gap-3 min-w-0">
                  <Icon className="h-4 w-4 shrink-0" />
                  {!sidebarCollapsed && (
                    <span className="truncate">{item.label}</span>
                  )}
                </span>
              </NavLink>
            );
          })}
        </nav>

        <div className="space-y-1.5 border-t border-slate-700/70 p-3">
          {user ? (
            <button
              type="button"
              onClick={() => void handleSignOut()}
              className="flex w-full items-center justify-center gap-2 rounded-lg border border-red-500/40 bg-red-500/10 px-3 py-2 text-xs font-medium text-red-200 hover:bg-red-500/20 hover:text-white"
            >
              <LogOut className="h-3.5 w-3.5 shrink-0" />
              {!sidebarCollapsed && <span>Sign Out</span>}
            </button>
          ) : (
            <Link
              to={signInPath}
              className="flex items-center justify-center gap-2 rounded-lg border border-orange-500/50 bg-orange-500/15 px-3 py-2 text-xs font-medium text-orange-200 hover:bg-orange-500/25 hover:text-white"
            >
              <LogIn className="h-3.5 w-3.5 shrink-0" />
              {!sidebarCollapsed && <span>{signInLabel}</span>}
            </Link>
          )}
          {publicWebsiteExternal ? (
            <a
              href={publicWebsiteHref}
              className="flex items-center justify-center gap-2 rounded-lg border border-slate-700 px-3 py-2 text-xs font-medium text-slate-300 hover:bg-slate-800 hover:text-white"
            >
              <ExternalLink className="h-3.5 w-3.5 shrink-0" />
              {!sidebarCollapsed && <span>{publicWebsiteLabel}</span>}
            </a>
          ) : (
            <Link
              to={publicWebsiteHref}
              className="flex items-center justify-center gap-2 rounded-lg border border-slate-700 px-3 py-2 text-xs font-medium text-slate-300 hover:bg-slate-800 hover:text-white"
            >
              <ExternalLink className="h-3.5 w-3.5 shrink-0" />
              {!sidebarCollapsed && <span>{publicWebsiteLabel}</span>}
            </Link>
          )}
        </div>
      </aside>

      {/* Mobile Drawer */}
      {mobileMenuOpen && (
        <div className="fixed inset-0 z-50 flex lg:hidden">
          <div
            className="fixed inset-0 bg-slate-950/60"
            onClick={() => setMobileMenuOpen(false)}
          />
          <aside className="relative z-10 flex h-dvh w-72 max-w-[85vw] flex-col bg-[#1E293B] text-slate-100">
            <div className="flex h-16 items-center justify-between border-b border-slate-700 px-4">
              <BrandLogo darkSurface />
              <button
                type="button"
                onClick={() => setMobileMenuOpen(false)}
                className="inline-flex h-10 w-10 items-center justify-center rounded-md text-slate-300 hover:bg-slate-700"
                aria-label="Close sidebar"
              >
                <X className="h-5 w-5" />
              </button>
            </div>
            <nav className="sidebar-scroll flex-1 space-y-1 overflow-y-auto overscroll-contain px-3 py-4">
              {navItems.map((item) => {
                const Icon = item.icon;
                return (
                  <NavLink
                    key={item.to}
                    to={item.to}
                    onClick={() => setMobileMenuOpen(false)}
                    className={({ isActive }) =>
                      cn(
                        "flex items-center justify-between rounded-lg px-3 py-3 text-sm font-medium",
                        isActive
                          ? "bg-[#F97316] text-white"
                          : "text-slate-300 hover:bg-slate-800"
                      )
                    }
                  >
                    <span className="flex items-center gap-3">
                      <Icon className="h-4 w-4" />
                      <span>{item.label}</span>
                    </span>
                  </NavLink>
                );
              })}
            </nav>
            <div className="space-y-1.5 border-t border-slate-700 p-3">
              {user ? (
                <button
                  type="button"
                  onClick={() => void handleSignOut()}
                  className="flex w-full items-center justify-center gap-2 rounded-lg border border-red-500/40 bg-red-500/10 px-3 py-2 text-xs font-medium text-red-200 hover:bg-red-500/20"
                >
                  <LogOut className="h-3.5 w-3.5" />
                  <span>Sign Out</span>
                </button>
              ) : (
                <Link
                  to={signInPath}
                  onClick={() => setMobileMenuOpen(false)}
                  className="flex items-center justify-center gap-2 rounded-lg border border-orange-500/50 bg-orange-500/15 px-3 py-2 text-xs font-medium text-orange-200"
                >
                  <LogIn className="h-3.5 w-3.5" />
                  <span>{signInLabel}</span>
                </Link>
              )}
            </div>
          </aside>
        </div>
      )}

      {/* Main Content Shell */}
      <div
        className={cn(
          "flex min-w-0 flex-1 flex-col transition-all duration-200",
          sidebarCollapsed ? "lg:pl-20" : "lg:pl-64"
        )}
      >
        <header className="sticky top-0 z-30 flex h-14 items-center justify-between gap-2 border-b border-slate-200 bg-white px-3 sm:h-16 sm:gap-4 sm:px-6">
          <div className="flex items-center gap-2 sm:gap-3 flex-1 min-w-0">
            <button
              type="button"
              onClick={() => setMobileMenuOpen(true)}
              className="inline-flex h-10 w-10 shrink-0 items-center justify-center rounded-md border border-slate-200 text-[#1E293B] lg:hidden"
              aria-label="Open sidebar navigation"
            >
              <Menu className="h-5 w-5" />
            </button>

            <div className="relative w-full max-w-sm">
              <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400" />
              <Input
                value={globalSearch}
                onChange={(e) => setGlobalSearch(e.target.value)}
                placeholder="Search modules or navigation..."
                className="h-9 pl-9 bg-slate-50 border-slate-200"
                aria-label="Global module search"
              />
            </div>
          </div>

          <div className="flex shrink-0 items-center gap-2">
            <div className="relative" ref={notifContainerRef}>
              <Button
                type="button"
                variant="ghost"
                size="icon"
                aria-label="Notification centre"
                aria-expanded={notifOpen}
                aria-haspopup="menu"
                onClick={() => {
                  setAccountOpen(false);
                  setNotifOpen((prev) => !prev);
                }}
                className="relative"
              >
                <Bell className="h-5 w-5 text-[#475569]" />
                {(notifQuery.data?.unreadCount ?? 0) > 0 && (
                  <span className="absolute -right-0.5 -top-0.5 flex h-4 min-w-[1rem] items-center justify-center rounded-full bg-[#F97316] px-1 text-[10px] font-bold text-white">
                    {notifQuery.data!.unreadCount}
                  </span>
                )}
              </Button>
              {notifOpen && (
                <div
                  role="menu"
                  aria-label="Notifications"
                  className="fixed left-4 right-4 top-[3.75rem] z-50 overflow-hidden rounded-lg border border-slate-200 bg-white p-1.5 text-[#171717] shadow-elevated sm:absolute sm:left-auto sm:right-0 sm:top-full sm:mt-2 sm:w-80"
                >
                  <div className="flex items-center justify-between px-2.5 py-1.5 text-xs font-semibold text-[#475569]">
                    <span>Notifications</span>
                    <span className="text-[11px] font-normal text-[#64748B]">
                      {notifQuery.data?.unreadCount ?? 0} unread
                    </span>
                  </div>
                  <div className="-mx-1 my-1 h-px bg-slate-200" />
                  {(notifQuery.data?.items ?? []).length === 0 ? (
                    <div className="px-3 py-4 text-xs text-[#475569]">
                      No alerts yet. Quotation, order, production, payment, and dispatch events appear here.
                    </div>
                  ) : (
                    <div className="max-h-64 overflow-y-auto divide-y divide-slate-100">
                      {notifQuery.data!.items.slice(0, 5).map((n) => (
                        <div key={n.id} className="px-3 py-2 text-xs">
                          <p className="font-medium text-[#0F172A]">{n.title}</p>
                          <p className="text-[#64748B] line-clamp-2">{n.message}</p>
                        </div>
                      ))}
                    </div>
                  )}
                  <div className="-mx-1 my-1 h-px bg-slate-200" />
                  <Link
                    role="menuitem"
                    to={notifTargetRoute}
                    onClick={() => setNotifOpen(false)}
                    className="flex cursor-pointer items-center justify-center rounded-md px-2.5 py-2 text-sm font-medium text-[#F97316] transition-colors hover:bg-slate-100"
                  >
                    Open Notification Center
                  </Link>
                </div>
              )}
            </div>

            <div className="relative" ref={accountContainerRef}>
              <Button
                type="button"
                variant="outline"
                size="sm"
                aria-expanded={accountOpen}
                aria-haspopup="menu"
                onClick={() => {
                  setNotifOpen(false);
                  setAccountOpen((prev) => !prev);
                }}
                className="gap-2"
              >
                <UserCircle2 className="h-4 w-4 text-[#F97316]" />
                <span className="hidden sm:inline">{user ? user.fullName : roleLabel}</span>
              </Button>
              {accountOpen && (
                <div
                  role="menu"
                  aria-label="Account and navigation"
                  className="fixed right-4 top-[3.75rem] z-50 min-w-[12rem] overflow-hidden rounded-lg border border-slate-200 bg-white p-1.5 text-[#171717] shadow-elevated sm:absolute sm:right-0 sm:top-full sm:mt-2"
                >
                  <div className="px-2.5 py-1.5 text-xs font-semibold text-[#475569]">
                    Account &amp; Navigation
                  </div>
                  {portalSwitchLinks.length > 0 && (
                    <>
                      <div className="-mx-1 my-1 h-px bg-slate-200" />
                      {portalSwitchLinks.map((link) =>
                        link.external ? (
                          <a
                            key={link.to}
                            role="menuitem"
                            href={link.to}
                            onClick={() => setAccountOpen(false)}
                            className="flex cursor-pointer items-center rounded-md px-2.5 py-2 text-sm transition-colors hover:bg-slate-100"
                          >
                            {link.label}
                          </a>
                        ) : (
                          <Link
                            key={link.to}
                            role="menuitem"
                            to={link.to}
                            onClick={() => setAccountOpen(false)}
                            className="flex cursor-pointer items-center rounded-md px-2.5 py-2 text-sm transition-colors hover:bg-slate-100"
                          >
                            {link.label}
                          </Link>
                        )
                      )}
                    </>
                  )}
                  <div className="-mx-1 my-1 h-px bg-slate-200" />
                  {user ? (
                    <button
                      type="button"
                      role="menuitem"
                      onClick={() => {
                        setAccountOpen(false);
                        void handleSignOut();
                      }}
                      className="flex w-full cursor-pointer items-center rounded-md px-2.5 py-2 text-left text-sm text-red-600 transition-colors hover:bg-red-50 hover:text-red-700"
                    >
                      Sign Out ({user.fullName})
                    </button>
                  ) : (
                    <Link
                      role="menuitem"
                      to={signInPath}
                      onClick={() => setAccountOpen(false)}
                      className="flex cursor-pointer items-center rounded-md px-2.5 py-2 text-sm transition-colors hover:bg-slate-100"
                    >
                      {signInLabel}
                    </Link>
                  )}
                  {publicWebsiteExternal ? (
                    <a
                      role="menuitem"
                      href={publicWebsiteHref}
                      onClick={() => setAccountOpen(false)}
                      className="flex cursor-pointer items-center rounded-md px-2.5 py-2 text-sm transition-colors hover:bg-slate-100"
                    >
                      {publicWebsiteLabel}
                    </a>
                  ) : (
                    <Link
                      role="menuitem"
                      to={publicWebsiteHref}
                      onClick={() => setAccountOpen(false)}
                      className="flex cursor-pointer items-center rounded-md px-2.5 py-2 text-sm transition-colors hover:bg-slate-100"
                    >
                      {publicWebsiteLabel}
                    </Link>
                  )}
                </div>
              )}
            </div>
          </div>
        </header>

        <main className="flex-1 p-3.5 sm:p-6 lg:p-8">
          <Outlet />
        </main>
      </div>
    </div>
  );
}
