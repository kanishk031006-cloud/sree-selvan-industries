import React, { createContext, useContext, useState } from "react";

interface PortalUiContextValue {
  sidebarCollapsed: boolean;
  toggleSidebar: () => void;
  mobileMenuOpen: boolean;
  setMobileMenuOpen: (open: boolean) => void;
  globalSearch: string;
  setGlobalSearch: (query: string) => void;
}

const PortalUiContext = createContext<PortalUiContextValue | undefined>(
  undefined
);

export function PortalUiProvider({ children }: { children: React.ReactNode }) {
  const [sidebarCollapsed, setSidebarCollapsed] = useState(false);
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false);
  const [globalSearch, setGlobalSearch] = useState("");

  const toggleSidebar = () => setSidebarCollapsed((prev) => !prev);

  return (
    <PortalUiContext.Provider
      value={{
        sidebarCollapsed,
        toggleSidebar,
        mobileMenuOpen,
        setMobileMenuOpen,
        globalSearch,
        setGlobalSearch,
      }}
    >
      {children}
    </PortalUiContext.Provider>
  );
}

export function usePortalUi() {
  const ctx = useContext(PortalUiContext);
  if (!ctx) {
    throw new Error("usePortalUi must be used within PortalUiProvider");
  }
  return ctx;
}
