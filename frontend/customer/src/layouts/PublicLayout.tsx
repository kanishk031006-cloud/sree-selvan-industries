import { useEffect, useLayoutEffect, useRef, useState } from "react";
import { Link, NavLink, Outlet, useLocation } from "react-router-dom";
import {
  ChevronDown,
  Facebook,
  Instagram,
  LayoutDashboard,
  LogOut,
  Mail,
  MapPin,
  Menu,
  MessageCircle,
  Phone,
  ShieldCheck,
  Users,
  X,
  Youtube,
} from "lucide-react";
import { COMPANY_PROFILE } from "@/data/companyProfile";
import { BrandLogo } from "@shared/components/common/BrandLogo";
import { Button } from "@shared/components/ui/button";
import { useAuth } from "@shared/contexts/AuthContext";
import { PUBLIC_NAV_LINKS } from "@/routes/navigation";
import { cn } from "@shared/utils/cn";

const ACTION_PILL_CLASS =
  "rounded-full whitespace-nowrap transition-colors duration-200 hover:bg-[#F97316] hover:text-white hover:border-[#F97316]";

const ACTIVE_PILL_CLASS =
  "bg-[#F97316] text-white font-semibold shadow-sm hover:bg-[#EA580C] hover:text-white hover:border-[#EA580C] border-[#F97316]";

export function PublicLayout() {
  const { pathname } = useLocation();
  const { user, logout } = useAuth();
  const [mobileOpen, setMobileOpen] = useState(false);
  const [dashboardMenuOpen, setDashboardMenuOpen] = useState(false);
  const [scrolled, setScrolled] = useState(false);
  const [isOverflowCompact, setIsOverflowCompact] = useState(false);
  const headerRef = useRef<HTMLElement>(null);
  const dashboardMenuRef = useRef<HTMLDivElement>(null);
  const pillContainerRef = useRef<HTMLDivElement>(null);
  const navRef = useRef<HTMLElement>(null);
  const desktopActionsRef = useRef<HTMLDivElement>(null);
  const minFitWidthRef = useRef<number>(0);

  const isDashboardActive =
    dashboardMenuOpen || pathname.startsWith("/portal") || pathname.startsWith("/customer");
  const isSignInActive = pathname === "/login" || pathname === "/register";
  const isPortalActive = pathname.startsWith("/portal");

  useEffect(() => {
    setMobileOpen(false);
    setDashboardMenuOpen(false);
  }, [pathname]);

  useEffect(() => {
    const handleClickOutside = (event: MouseEvent) => {
      const target = event.target as Node;
      if (dashboardMenuRef.current && !dashboardMenuRef.current.contains(target)) {
        setDashboardMenuOpen(false);
      }
      if (headerRef.current && !headerRef.current.contains(target)) {
        setMobileOpen(false);
      }
    };
    const handleKeyDown = (event: KeyboardEvent) => {
      if (event.key === "Escape") {
        setMobileOpen(false);
        setDashboardMenuOpen(false);
      }
    };
    const handleScroll = () => {
      setScrolled(window.scrollY > 12);
    };
    handleScroll();
    document.addEventListener("mousedown", handleClickOutside);
    document.addEventListener("keydown", handleKeyDown);
    window.addEventListener("scroll", handleScroll, { passive: true });
    return () => {
      document.removeEventListener("mousedown", handleClickOutside);
      document.removeEventListener("keydown", handleKeyDown);
      window.removeEventListener("scroll", handleScroll);
    };
  }, []);

  // Reset overflow fallback when auth state changes so Sign In / Sign Out width is re-evaluated.
  useEffect(() => {
    minFitWidthRef.current = 0;
    setIsOverflowCompact(false);
  }, [user?.userId]);

  // Collapse to hamburger menu automatically if zoom, OS text scaling, or viewport size prevents a clean pill fit.
  useLayoutEffect(() => {
    const pillEl = pillContainerRef.current;
    if (!pillEl) return;

    let cancelled = false;

    const evaluateFit = () => {
      if (cancelled) return;
      const pillWidth = pillEl.clientWidth;
      if (pillWidth === 0) return;

      const navEl = navRef.current;
      const actionsEl = desktopActionsRef.current;
      const brandEl = pillEl.firstElementChild as HTMLElement | null;

      if (isOverflowCompact) {
        if (window.innerWidth < 1120) {
          minFitWidthRef.current = 0;
          setIsOverflowCompact(false);
          return;
        }
        if (minFitWidthRef.current > 0 && pillWidth >= minFitWidthRef.current) {
          minFitWidthRef.current = 0;
          setIsOverflowCompact(false);
        }
        return;
      }

      if (!navEl || !actionsEl) return;
      const navRect = navEl.getBoundingClientRect();
      const actionsRect = actionsEl.getBoundingClientRect();
      if (navRect.width === 0 || actionsRect.width === 0) {
        return;
      }

      const pillRect = pillEl.getBoundingClientRect();
      const brandRect = brandEl?.getBoundingClientRect();
      const style = getComputedStyle(pillEl);
      const padLeft = Number.parseFloat(style.paddingLeft) || 12;
      const padRight = Number.parseFloat(style.paddingRight) || 12;

      const overflowsPill =
        pillEl.scrollWidth > pillEl.clientWidth + 1 ||
        actionsRect.right > pillRect.right - 2;
      const collidesWithNeighbor =
        (brandRect ? brandRect.right > navRect.left + 1 : false) ||
        navRect.right > actionsRect.left + 1;

      if (overflowsPill || collidesWithNeighbor) {
        const brandWidth = brandRect?.width ?? 200;
        const requiredWidth = Math.ceil(
          brandWidth + navRect.width + actionsRect.width + padLeft + padRight + 64
        );
        minFitWidthRef.current = Math.max(
          minFitWidthRef.current,
          requiredWidth,
          pillWidth + 64
        );
        setDashboardMenuOpen(false);
        setIsOverflowCompact(true);
      }
    };

    evaluateFit();

    const observer =
      typeof ResizeObserver !== "undefined"
        ? new ResizeObserver(() => evaluateFit())
        : null;
    observer?.observe(pillEl);
    window.addEventListener("resize", evaluateFit);
    void document.fonts?.ready.then(evaluateFit);

    return () => {
      cancelled = true;
      observer?.disconnect();
      window.removeEventListener("resize", evaluateFit);
    };
  }, [isOverflowCompact, pathname, user?.userId]);

  return (
    <div className="flex min-h-screen flex-col bg-[#F8FAFC] text-[#171717]">
      <header
        ref={headerRef}
        className="pointer-events-none fixed inset-x-0 top-0 z-40 px-2.5 pt-2.5 sm:px-4 sm:pt-4 min-[1440px]:px-6"
      >
        <div
          ref={pillContainerRef}
          className={cn(
            "pointer-events-auto mx-auto flex h-14 sm:h-[60px] w-full max-w-[84rem] items-center justify-between gap-1.5 min-[1260px]:gap-2.5 min-[1440px]:gap-4 rounded-2xl sm:rounded-full border px-2.5 sm:px-3.5 min-[1440px]:px-4 backdrop-blur-2xl backdrop-saturate-150 transition-all duration-300",
            scrolled
              ? "border-slate-200/90 bg-white/90 shadow-[0_16px_40px_-12px_rgba(15,23,42,0.28),0_2px_8px_-2px_rgba(15,23,42,0.08)] ring-1 ring-white/80"
              : "border-white/70 bg-white/80 shadow-[0_12px_34px_-10px_rgba(15,23,42,0.22),0_2px_6px_-2px_rgba(15,23,42,0.06)] ring-1 ring-slate-900/5"
          )}
        >
          <BrandLogo singleLine className="transition-transform duration-200 hover:scale-[1.02]" />

          <nav
            ref={navRef}
            className={cn(
              "hidden items-center gap-0.5 rounded-full bg-slate-100/80 p-1 ring-1 ring-slate-200/70",
              !isOverflowCompact && "min-[1120px]:flex"
            )}
            aria-label="Primary"
          >
            {PUBLIC_NAV_LINKS.map((item) => (
              <NavLink
                key={item.to}
                to={item.to}
                end={item.to === "/"}
                className={({ isActive }) =>
                  cn(
                    "inline-flex items-center whitespace-nowrap rounded-full px-2 min-[1260px]:px-2.5 min-[1440px]:px-3.5 py-1.5 text-[11.5px] min-[1260px]:text-xs min-[1440px]:text-[13px] font-medium transition-colors duration-200",
                    isActive
                      ? ACTIVE_PILL_CLASS
                      : "text-[#475569] hover:bg-[#F97316] hover:text-white"
                  )
                }
              >
                {item.label}
              </NavLink>
            ))}
          </nav>

          <div
            ref={desktopActionsRef}
            className={cn(
              "hidden shrink-0 items-center gap-1 min-[1260px]:gap-1.5 min-[1440px]:gap-2",
              !isOverflowCompact && "min-[1120px]:flex"
            )}
          >
            <div className="relative" ref={dashboardMenuRef}>
              <Button
                type="button"
                variant="outline"
                size="sm"
                className={cn(
                  ACTION_PILL_CLASS,
                  "border-slate-200/90 bg-white/85 px-2.5 min-[1440px]:px-3 text-[11.5px] min-[1260px]:text-xs min-[1440px]:text-[13px]",
                  isDashboardActive && ACTIVE_PILL_CLASS
                )}
                aria-expanded={dashboardMenuOpen}
                aria-haspopup="menu"
                onClick={() => setDashboardMenuOpen((prev) => !prev)}
              >
                <span className="inline-flex items-center gap-1.5">
                  <LayoutDashboard className="h-3.5 w-3.5" />
                  Dashboard
                  <ChevronDown className="h-3.5 w-3.5 opacity-70" />
                </span>
              </Button>
              {dashboardMenuOpen && (
                <div
                  role="menu"
                  className="absolute right-0 z-50 mt-2.5 w-60 rounded-2xl border border-white/70 bg-white/95 p-1.5 shadow-[0_18px_40px_-12px_rgba(15,23,42,0.28)] ring-1 ring-slate-900/5 backdrop-blur-2xl"
                >
                  <Link
                    role="menuitem"
                    to="/portal"
                    onClick={() => setDashboardMenuOpen(false)}
                    className="flex items-center gap-2.5 rounded-xl px-3 py-2 text-xs font-medium text-[#171717] transition hover:bg-orange-50 hover:text-[#F97316]"
                  >
                    <Users className="h-4 w-4 text-[#2563EB]" />
                    <span>Customer Portal</span>
                  </Link>
                  <Link
                    role="menuitem"
                    to="/customer/dashboard"
                    onClick={() => setDashboardMenuOpen(false)}
                    className="flex items-center gap-2.5 rounded-xl px-3 py-2 text-xs font-medium text-[#171717] transition hover:bg-orange-50 hover:text-[#F97316]"
                  >
                    <ShieldCheck className="h-4 w-4 text-[#F97316]" />
                    <span>My Dashboard</span>
                  </Link>
                </div>
              )}
            </div>
            {user ? (
              <Button
                type="button"
                variant="ghost"
                size="sm"
                onClick={() => void logout()}
                className={cn(
                  ACTION_PILL_CLASS,
                  "px-2 min-[1260px]:px-2.5 min-[1440px]:px-3.5 text-[11.5px] min-[1260px]:text-xs min-[1440px]:text-[13px]"
                )}
              >
                <span className="inline-flex items-center gap-1.5">
                  <LogOut className="h-3.5 w-3.5" />
                  Sign Out
                </span>
              </Button>
            ) : (
              <Button
                variant="ghost"
                size="sm"
                className={cn(
                  ACTION_PILL_CLASS,
                  "px-2 min-[1260px]:px-2.5 min-[1440px]:px-3.5 text-[11.5px] min-[1260px]:text-xs min-[1440px]:text-[13px]",
                  isSignInActive && ACTIVE_PILL_CLASS
                )}
                asChild
              >
                <Link to="/login">Sign In</Link>
              </Button>
            )}
            <Button
              size="sm"
              className="rounded-full px-2.5 min-[1260px]:px-3 min-[1440px]:px-4 text-[11.5px] min-[1260px]:text-xs min-[1440px]:text-[13px] whitespace-nowrap shadow-sm transition-transform duration-200 hover:-translate-y-0.5 hover:scale-[1.03]"
              asChild
            >
              <Link to="/ai-quotation">Request Quote</Link>
            </Button>
          </div>

          <div
            className={cn(
              "flex shrink-0 items-center gap-2",
              !isOverflowCompact && "min-[1120px]:hidden"
            )}
          >
            <Button
              size="sm"
              className="hidden h-9 rounded-full px-3.5 text-xs whitespace-nowrap shadow-sm min-[520px]:inline-flex"
              asChild
            >
              <Link to="/ai-quotation">Request Quote</Link>
            </Button>
            <button
              type="button"
              className="inline-flex h-10 w-10 shrink-0 items-center justify-center rounded-full border border-slate-200/80 bg-white/85 text-[#1E293B] shadow-sm transition hover:bg-white active:scale-95"
              onClick={() => setMobileOpen((prev) => !prev)}
              aria-label={mobileOpen ? "Close navigation menu" : "Open navigation menu"}
              aria-expanded={mobileOpen}
            >
              {mobileOpen ? <X className="h-4 w-4" /> : <Menu className="h-4 w-4" />}
            </button>
          </div>
        </div>

        {mobileOpen && (
          <div
            className={cn(
              "pointer-events-auto mx-auto mt-2.5 max-h-[calc(100dvh-5.5rem)] max-w-[84rem] overflow-y-auto overscroll-contain rounded-2xl border border-white/70 bg-white/95 p-3.5 shadow-[0_18px_40px_-12px_rgba(15,23,42,0.28)] ring-1 ring-slate-900/5 backdrop-blur-2xl",
              !isOverflowCompact && "min-[1120px]:hidden"
            )}
          >
            <nav className="flex flex-col space-y-1" aria-label="Mobile navigation">
              {PUBLIC_NAV_LINKS.map((item) => (
                <NavLink
                  key={item.to}
                  to={item.to}
                  end={item.to === "/"}
                  onClick={() => setMobileOpen(false)}
                  className={({ isActive }) =>
                    cn(
                      "rounded-xl px-3.5 py-2.5 text-sm font-medium transition-colors duration-200",
                      isActive
                        ? "bg-[#F97316] font-semibold text-white shadow-sm hover:bg-[#EA580C]"
                        : "text-[#475569] hover:bg-[#F97316] hover:text-white"
                    )
                  }
                >
                  {item.label}
                </NavLink>
              ))}
              <div className="mt-3 grid grid-cols-2 gap-2 border-t border-slate-200/80 pt-3">
                {user ? (
                  <Button
                    type="button"
                    variant="outline"
                    size="sm"
                    onClick={() => {
                      setMobileOpen(false);
                      void logout();
                    }}
                    className={cn(ACTION_PILL_CLASS, "h-10")}
                  >
                    <span className="inline-flex items-center gap-1.5">
                      <LogOut className="h-3.5 w-3.5" />
                      Sign Out
                    </span>
                  </Button>
                ) : (
                  <Button
                    variant="outline"
                    size="sm"
                    className={cn(ACTION_PILL_CLASS, "h-10", isSignInActive && ACTIVE_PILL_CLASS)}
                    asChild
                  >
                    <Link to="/login" onClick={() => setMobileOpen(false)}>
                      Sign In
                    </Link>
                  </Button>
                )}
                <Button
                  variant="outline"
                  size="sm"
                  className={cn(ACTION_PILL_CLASS, "h-10", isPortalActive && ACTIVE_PILL_CLASS)}
                  asChild
                >
                  <Link to="/portal" onClick={() => setMobileOpen(false)}>
                    Customer Portal
                  </Link>
                </Button>
                <Button size="sm" className="h-10 rounded-full" asChild>
                  <Link to="/ai-quotation" onClick={() => setMobileOpen(false)}>
                    Request Quote
                  </Link>
                </Button>
              </div>
            </nav>
          </div>
        )}
      </header>

      <main className="flex-1 pt-[84px]">
        <Outlet />
      </main>

      <footer className="border-t border-slate-800 bg-[#171717] text-slate-300">
        <div className="mx-auto max-w-7xl px-4 py-8 sm:px-6 sm:py-12 lg:px-8">
          <div className="grid grid-cols-1 gap-8 md:grid-cols-3">
            <div className="space-y-3">
              <BrandLogo darkSurface />
              <p className="text-[11px] font-semibold uppercase tracking-[0.16em] text-orange-300">
                {COMPANY_PROFILE.brochureTagline}
              </p>
              <p className="text-sm leading-relaxed text-slate-400">
                Over 25 years of trusted metal fabrication in Erode.{" "}
                {COMPANY_PROFILE.mission}
              </p>
              <div className="flex flex-wrap items-center gap-2 pt-1">
                {COMPANY_PROFILE.contact.socialChannels.map((ch) => {
                  const Icon =
                    ch.name === "WhatsApp"
                      ? MessageCircle
                      : ch.name === "Facebook"
                        ? Facebook
                        : ch.name === "Instagram"
                          ? Instagram
                          : Youtube;
                  return (
                    <a
                      key={ch.name}
                      href={ch.href}
                      target="_blank"
                      rel="noreferrer"
                      aria-label={`${ch.name} — ${COMPANY_PROFILE.contact.socialHandle}`}
                      className="inline-flex h-8 w-8 items-center justify-center rounded-full border border-slate-700 bg-slate-800/80 text-slate-300 transition hover:border-[#F97316] hover:bg-[#F97316] hover:text-white"
                    >
                      <Icon className="h-4 w-4" />
                    </a>
                  );
                })}
                <span className="ml-1 text-xs font-medium text-slate-400">
                  {COMPANY_PROFILE.contact.socialHandle}
                </span>
              </div>
            </div>

            <div className="space-y-2.5 text-sm">
              <h4 className="font-display text-sm font-bold uppercase tracking-wider text-white">
                Workshop &amp; Office
              </h4>
              <p className="flex items-start gap-2 text-slate-400">
                <MapPin className="mt-0.5 h-4 w-4 shrink-0 text-[#F97316]" />
                <span>{COMPANY_PROFILE.contact.fullAddress}</span>
              </p>
              <p className="flex items-center gap-2 text-slate-300">
                <Phone className="h-4 w-4 shrink-0 text-[#F97316]" />
                <span>
                  <a
                    href={`tel:${COMPANY_PROFILE.contact.phones[0].tel}`}
                    className="hover:text-[#F97316]"
                  >
                    {COMPANY_PROFILE.contact.phones[0].display}
                  </a>{" "}
                  |{" "}
                  <a
                    href={`tel:${COMPANY_PROFILE.contact.phones[1].tel}`}
                    className="hover:text-[#F97316]"
                  >
                    {COMPANY_PROFILE.contact.phones[1].display}
                  </a>
                </span>
              </p>
              <p className="flex items-center gap-2 text-slate-300">
                <Mail className="h-4 w-4 shrink-0 text-[#F97316]" />
                <a
                  href={`mailto:${COMPANY_PROFILE.contact.email}`}
                  className="break-all hover:text-[#F97316]"
                >
                  {COMPANY_PROFILE.contact.email}
                </a>
              </p>
            </div>

            <div className="space-y-2.5 text-sm">
              <h4 className="font-display text-sm font-bold uppercase tracking-wider text-white">
                Quick Links
              </h4>
              <ul className="grid grid-cols-2 gap-x-4 gap-y-1.5 text-slate-400">
                <li>
                  <Link to="/about" className="hover:text-[#F97316]">
                    About Us
                  </Link>
                </li>
                <li>
                  <Link to="/services" className="hover:text-[#F97316]">
                    Our Services
                  </Link>
                </li>
                <li>
                  <Link to="/products" className="hover:text-[#F97316]">
                    Product Catalog
                  </Link>
                </li>
                <li>
                  <Link to="/gallery" className="hover:text-[#F97316]">
                    Project Gallery
                  </Link>
                </li>
                <li>
                  <Link to="/projects" className="hover:text-[#F97316]">
                    Completed Projects
                  </Link>
                </li>
                <li>
                  <Link to="/ai-quotation" className="hover:text-[#F97316]">
                    AI Quotation
                  </Link>
                </li>
                <li>
                  <Link to="/customer/dashboard" className="hover:text-[#F97316]">
                    Customer Portal
                  </Link>
                </li>
                <li>
                  <Link to="/contact" className="hover:text-[#F97316]">
                    Contact Us
                  </Link>
                </li>
              </ul>
            </div>
          </div>

          <div className="mt-10 flex flex-col items-start justify-between gap-4 border-t border-slate-800 pt-6 text-xs text-slate-400 sm:flex-row sm:items-center">
            <p>
              &copy; {new Date().getFullYear()} Sree Selvan Industries. All rights
              reserved.
            </p>
            <p className="inline-flex items-center gap-1.5 text-slate-400">
              <ShieldCheck className="h-4 w-4 text-[#16A34A]" />
              {COMPANY_PROFILE.designSlogan} &middot; GST Compliant
            </p>
          </div>
        </div>
      </footer>
    </div>
  );
}
