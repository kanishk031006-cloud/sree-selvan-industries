import { useEffect, useLayoutEffect, useRef, useState } from "react";
import { Link, NavLink, Outlet, useLocation } from "react-router-dom";
import { ChevronDown, LayoutDashboard, LogOut, MapPin, Menu, ShieldCheck, Users, X } from "lucide-react";
import weldButtonBg from "@/assets/weld-button-bg.jpg";
import { BrandLogo } from "@/components/common/BrandLogo";
import { Button } from "@/components/ui/button";
import { useAuth } from "@/contexts/AuthContext";
import { PUBLIC_NAV_LINKS } from "@/routes/navigation";
import { cn } from "@/utils/cn";

const WELD_ACTION_PILL_CLASS =
  "group/navbtn relative overflow-hidden rounded-full whitespace-nowrap transition-all duration-700 ease-out hover:-translate-y-0.5 hover:scale-[1.06] hover:bg-transparent hover:text-white hover:shadow-[0_6px_20px_-2px_rgba(249,115,22,0.55)] active:scale-[0.97]";

const WELD_ACTIVE_PILL_CLASS =
  "bg-transparent text-white font-semibold shadow-[0_6px_20px_-2px_rgba(249,115,22,0.55)]";

const WELD_LABEL_CLASS =
  "relative z-20 inline-flex items-center gap-1.5 transition-colors duration-500 group-hover/navbtn:text-white group-hover/navbtn:drop-shadow-[0_1px_2px_rgba(0,0,0,0.95)]";

const WELD_ACTIVE_LABEL_CLASS = "text-white drop-shadow-[0_1px_2px_rgba(0,0,0,0.95)]";

/** Slowly reveals or sustains the welded-steel spark pill background on hover and active route match. */
function WeldHoverLayer({
  active = false,
  roundedClass = "rounded-full",
}: {
  active?: boolean;
  roundedClass?: string;
}) {
  return (
    <span
      aria-hidden="true"
      className={cn(
        "pointer-events-none absolute inset-0 z-10 overflow-hidden transition-opacity ease-in-out",
        active ? "opacity-100" : "opacity-0 group-hover/navbtn:opacity-100",
        roundedClass
      )}
      style={{ transitionDuration: "850ms" }}
    >
      <span
        className={cn(
          "absolute inset-0 bg-center transition-transform ease-out",
          active ? "scale-100" : "scale-110 group-hover/navbtn:scale-100"
        )}
        style={{
          backgroundImage: `url(${weldButtonBg})`,
          backgroundSize: "100% 100%",
          transitionDuration: "950ms",
        }}
      />
      <span className="absolute inset-0 bg-gradient-to-r from-black/35 via-black/45 to-black/25" />
      <span className={cn("absolute inset-0 ring-1 ring-inset ring-orange-400/85", roundedClass)} />
      <span className="absolute inset-y-0 left-0 w-1/2 -translate-x-[150%] -skew-x-12 bg-gradient-to-r from-transparent via-orange-300/30 to-transparent transition-transform duration-1000 ease-in-out group-hover/navbtn:translate-x-[280%]" />
    </span>
  );
}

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
    dashboardMenuOpen || pathname.startsWith("/portal") || pathname.startsWith("/dashboard");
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
                    "group/navbtn relative inline-flex items-center overflow-hidden whitespace-nowrap rounded-full px-2 min-[1260px]:px-2.5 min-[1440px]:px-3.5 py-1.5 text-[11.5px] min-[1260px]:text-xs min-[1440px]:text-[13px] font-medium transition-all duration-700 ease-out hover:-translate-y-0.5 hover:scale-[1.06] hover:shadow-[0_6px_20px_-2px_rgba(249,115,22,0.55)] active:scale-[0.97]",
                    isActive ? WELD_ACTIVE_PILL_CLASS : "text-[#475569] hover:text-white"
                  )
                }
              >
                {({ isActive }) => (
                  <>
                    <WeldHoverLayer active={isActive} />
                    <span className={cn(WELD_LABEL_CLASS, isActive && WELD_ACTIVE_LABEL_CLASS)}>
                      {item.label}
                    </span>
                  </>
                )}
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
                  WELD_ACTION_PILL_CLASS,
                  "border-slate-200/90 bg-white/85 px-2.5 min-[1440px]:px-3 text-[11.5px] min-[1260px]:text-xs min-[1440px]:text-[13px] hover:border-orange-400/90",
                  isDashboardActive && cn(WELD_ACTIVE_PILL_CLASS, "border-orange-400/90")
                )}
                aria-expanded={dashboardMenuOpen}
                aria-haspopup="menu"
                onClick={() => setDashboardMenuOpen((prev) => !prev)}
              >
                <WeldHoverLayer active={isDashboardActive} />
                <span className={cn(WELD_LABEL_CLASS, isDashboardActive && WELD_ACTIVE_LABEL_CLASS)}>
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
                    to="/dashboard"
                    onClick={() => setDashboardMenuOpen(false)}
                    className="flex items-center gap-2.5 rounded-xl px-3 py-2 text-xs font-medium text-[#171717] transition hover:bg-orange-50 hover:text-[#F97316]"
                  >
                    <ShieldCheck className="h-4 w-4 text-[#F97316]" />
                    <span>Admin Portal</span>
                  </Link>
                  <Link
                    role="menuitem"
                    to="/portal"
                    onClick={() => setDashboardMenuOpen(false)}
                    className="flex items-center gap-2.5 rounded-xl px-3 py-2 text-xs font-medium text-[#171717] transition hover:bg-orange-50 hover:text-[#F97316]"
                  >
                    <Users className="h-4 w-4 text-[#2563EB]" />
                    <span>Customer Portal</span>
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
                  WELD_ACTION_PILL_CLASS,
                  "px-2 min-[1260px]:px-2.5 min-[1440px]:px-3.5 text-[11.5px] min-[1260px]:text-xs min-[1440px]:text-[13px]"
                )}
              >
                <WeldHoverLayer />
                <span className={WELD_LABEL_CLASS}>
                  <LogOut className="h-3.5 w-3.5" />
                  Sign Out
                </span>
              </Button>
            ) : (
              <Button
                variant="ghost"
                size="sm"
                className={cn(
                  WELD_ACTION_PILL_CLASS,
                  "px-2 min-[1260px]:px-2.5 min-[1440px]:px-3.5 text-[11.5px] min-[1260px]:text-xs min-[1440px]:text-[13px]",
                  isSignInActive && WELD_ACTIVE_PILL_CLASS
                )}
                asChild
              >
                <Link to="/login">
                  <WeldHoverLayer active={isSignInActive} />
                  <span className={cn(WELD_LABEL_CLASS, isSignInActive && WELD_ACTIVE_LABEL_CLASS)}>
                    Sign In
                  </span>
                </Link>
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
                      "group/navbtn relative overflow-hidden rounded-xl px-3.5 py-2.5 text-sm font-medium transition-colors duration-500",
                      isActive ? WELD_ACTIVE_PILL_CLASS : "text-[#475569] hover:text-white"
                    )
                  }
                >
                  {({ isActive }) => (
                    <>
                      <WeldHoverLayer active={isActive} roundedClass="rounded-xl" />
                      <span className={cn(WELD_LABEL_CLASS, isActive && WELD_ACTIVE_LABEL_CLASS)}>
                        {item.label}
                      </span>
                    </>
                  )}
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
                    className={cn(WELD_ACTION_PILL_CLASS, "h-10")}
                  >
                    <WeldHoverLayer />
                    <span className={WELD_LABEL_CLASS}>
                      <LogOut className="h-3.5 w-3.5" />
                      Sign Out
                    </span>
                  </Button>
                ) : (
                  <Button
                    variant="outline"
                    size="sm"
                    className={cn(WELD_ACTION_PILL_CLASS, "h-10", isSignInActive && WELD_ACTIVE_PILL_CLASS)}
                    asChild
                  >
                    <Link to="/login" onClick={() => setMobileOpen(false)}>
                      <WeldHoverLayer active={isSignInActive} />
                      <span className={cn(WELD_LABEL_CLASS, isSignInActive && WELD_ACTIVE_LABEL_CLASS)}>
                        Sign In
                      </span>
                    </Link>
                  </Button>
                )}
                <Button
                  variant="outline"
                  size="sm"
                  className={cn(WELD_ACTION_PILL_CLASS, "h-10", isPortalActive && WELD_ACTIVE_PILL_CLASS)}
                  asChild
                >
                  <Link to="/portal" onClick={() => setMobileOpen(false)}>
                    <WeldHoverLayer active={isPortalActive} />
                    <span className={cn(WELD_LABEL_CLASS, isPortalActive && WELD_ACTIVE_LABEL_CLASS)}>
                      User / Staff Portal
                    </span>
                  </Link>
                </Button>
                <Button size="sm" className="h-10 rounded-full" asChild>
                  <Link to="/dashboard" onClick={() => setMobileOpen(false)}>
                    Admin Portal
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
              <p className="text-sm leading-relaxed text-slate-400">
                Smart Steel Fabrication &amp; Business Management platform
                connecting enquiries, transparent quotations, inventory,
                production, billing, and deliveries.
              </p>
            </div>

            <div className="space-y-2.5 text-sm">
              <h4 className="font-display text-sm font-bold uppercase tracking-wider text-white">
                Workshop &amp; Office
              </h4>
              <p className="flex items-start gap-2 text-slate-400">
                <MapPin className="mt-0.5 h-4 w-4 shrink-0 text-[#F97316]" />
                <span>
                  324, Nasiyanur Road, Narayanavalasu, Erode, Tamil Nadu
                  638011, India.
                </span>
              </p>
            </div>

            <div className="space-y-2.5 text-sm">
              <h4 className="font-display text-sm font-bold uppercase tracking-wider text-white">
                Portals &amp; Documentation
              </h4>
              <ul className="space-y-1.5 text-slate-400">
                <li>
                  <Link to="/dashboard" className="hover:text-[#F97316]">
                    Sree Selvan Industries Dashboard
                  </Link>
                </li>
                <li>
                  <Link to="/customer/dashboard" className="hover:text-[#F97316]">
                    Customer Portal
                  </Link>
                </li>
                <li>
                  <Link to="/enquiry" className="hover:text-[#F97316]">
                    Custom Fabrication Enquiry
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
              Transparent pricing, quality materials &amp; GST compliance
            </p>
          </div>
        </div>
      </footer>
    </div>
  );
}
