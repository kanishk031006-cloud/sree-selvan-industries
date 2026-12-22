import { useQuery } from "@tanstack/react-query";
import { useEffect } from "react";
import { Link, NavLink, Outlet, useNavigate } from "react-router-dom";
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
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuLabel,
  DropdownMenuSeparator,
  DropdownMenuTrigger,
} from "@shared/components/ui/dropdown-menu";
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
  const { user, logout } = useAuth();
  const notifQuery = useQuery({
    queryKey: ["portal-header-notifications", user?.userId],
    queryFn: () => notificationsApi.list(),
    enabled: Boolean(user),
    refetchInterval: 30000,
  });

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

          <div className="flex items-center gap-2">
            <DropdownMenu>
              <DropdownMenuTrigger asChild>
                <Button
                  variant="ghost"
                  size="icon"
                  aria-label="Notification centre"
                  className="relative"
                >
                  <Bell className="h-5 w-5 text-[#475569]" />
                  {(notifQuery.data?.unreadCount ?? 0) > 0 && (
                    <span className="absolute -right-0.5 -top-0.5 flex h-4 min-w-[1rem] items-center justify-center rounded-full bg-[#F97316] px-1 text-[10px] font-bold text-white">
                      {notifQuery.data!.unreadCount}
                    </span>
                  )}
                </Button>
              </DropdownMenuTrigger>
              <DropdownMenuContent align="end" className="w-[calc(100vw-2rem)] sm:w-80">
                <DropdownMenuLabel className="flex items-center justify-between">
                  <span>Notifications</span>
                  <span className="text-[11px] font-normal text-[#64748B]">
                    {notifQuery.data?.unreadCount ?? 0} unread
                  </span>
                </DropdownMenuLabel>
                <DropdownMenuSeparator />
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
                <DropdownMenuSeparator />
                <DropdownMenuItem asChild>
                  <Link to={notifTargetRoute} className="justify-center font-medium text-[#F97316]">
                    Open Notification Center
                  </Link>
                </DropdownMenuItem>
              </DropdownMenuContent>
            </DropdownMenu>

            <DropdownMenu>
              <DropdownMenuTrigger asChild>
                <Button variant="outline" size="sm" className="gap-2">
                  <UserCircle2 className="h-4 w-4 text-[#F97316]" />
                  <span className="hidden sm:inline">{user ? user.fullName : roleLabel}</span>
                </Button>
              </DropdownMenuTrigger>
              <DropdownMenuContent align="end">
                <DropdownMenuLabel>Account &amp; Navigation</DropdownMenuLabel>
                {portalSwitchLinks.length > 0 && (
                  <>
                    <DropdownMenuSeparator />
                    {portalSwitchLinks.map((link) => (
                      <DropdownMenuItem key={link.to} asChild>
                        {link.external ? (
                          <a href={link.to}>{link.label}</a>
                        ) : (
                          <Link to={link.to}>{link.label}</Link>
                        )}
                      </DropdownMenuItem>
                    ))}
                  </>
                )}
                <DropdownMenuSeparator />
                {user ? (
                  <DropdownMenuItem
                    onClick={() => void handleSignOut()}
                    className="cursor-pointer text-red-600 focus:text-red-700"
                  >
                    Sign Out ({user.fullName})
                  </DropdownMenuItem>
                ) : (
                  <DropdownMenuItem asChild>
                    <Link to={signInPath}>{signInLabel}</Link>
                  </DropdownMenuItem>
                )}
                <DropdownMenuItem asChild>
                  {publicWebsiteExternal ? (
                    <a href={publicWebsiteHref}>{publicWebsiteLabel}</a>
                  ) : (
                    <Link to={publicWebsiteHref}>{publicWebsiteLabel}</Link>
                  )}
                </DropdownMenuItem>
              </DropdownMenuContent>
            </DropdownMenu>
          </div>
        </header>

        <main className="flex-1 p-3.5 sm:p-6 lg:p-8">
          <Outlet />
        </main>
      </div>
    </div>
  );
}
