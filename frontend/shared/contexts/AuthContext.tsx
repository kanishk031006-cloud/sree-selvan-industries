import React, { createContext, useCallback, useContext, useEffect, useState } from "react";
import {
  AUTH_ACCESS_KEY,
  AUTH_EXPIRED_EVENT,
  AUTH_LOGOUT_EVENT,
  AUTH_SESSION_EVENT,
  clearAuthTokens,
  getStoredAccessToken,
  getStoredRefreshToken,
  saveAuthTokens,
} from "@shared/api/client";
import { authApi } from "@shared/api/phase2Api";
import type { AuthResponse, UserProfileSummary } from "@shared/types/api";

const ADMIN_GATE_KEY = "ssi_admin_gate";

interface AuthContextValue {
  user: UserProfileSummary | null;
  isAuthenticated: boolean;
  isAdminAuthenticated: boolean;
  isLoading: boolean;
  applyAuthSession: (auth: AuthResponse) => void;
  adminLogin: (username: string, password: string, rememberMe?: boolean) => boolean;
  lockAdminGate: () => void;
  refreshProfile: () => Promise<void>;
  logout: () => Promise<void>;
}

const DEFAULT_VALUE: AuthContextValue = {
  user: null,
  isAuthenticated: false,
  isAdminAuthenticated: false,
  isLoading: false,
  applyAuthSession: () => {},
  adminLogin: () => false,
  lockAdminGate: () => {},
  refreshProfile: async () => {},
  logout: async () => {},
};

const AuthContext = createContext<AuthContextValue>(DEFAULT_VALUE);

export function AuthProvider({ children }: { children: React.ReactNode }) {
  const [user, setUser] = useState<UserProfileSummary | null>(null);
  const [isAdminAuthenticated, setIsAdminAuthenticated] = useState<boolean>(false);
  const [isLoading, setIsLoading] = useState<boolean>(() => Boolean(getStoredAccessToken()));

  const refreshProfile = useCallback(async () => {
    const token = getStoredAccessToken();
    if (!token) {
      setUser(null);
      setIsLoading(false);
      return;
    }
    try {
      const profile = await authApi.me();
      setUser(profile);
    } catch {
      clearAuthTokens();
      setUser(null);
    } finally {
      setIsLoading(false);
    }
  }, []);

  useEffect(() => {
    void refreshProfile();
  }, [refreshProfile]);

  useEffect(() => {
    const handleAuthExpired = () => {
      setUser(null);
      setIsLoading(false);
    };
    const handleAuthSession = (event: Event) => {
      const authEvent = event as CustomEvent<AuthResponse>;
      if (authEvent.detail?.user) {
        setUser((prev) => (prev === authEvent.detail.user ? prev : authEvent.detail.user));
        setIsLoading(false);
      }
    };
    const handleStorage = (event: StorageEvent) => {
      if (event.key === AUTH_ACCESS_KEY) {
        void refreshProfile();
      }
    };
    window.addEventListener(AUTH_EXPIRED_EVENT, handleAuthExpired);
    window.addEventListener(AUTH_SESSION_EVENT, handleAuthSession);
    window.addEventListener("storage", handleStorage);
    return () => {
      window.removeEventListener(AUTH_EXPIRED_EVENT, handleAuthExpired);
      window.removeEventListener(AUTH_SESSION_EVENT, handleAuthSession);
      window.removeEventListener("storage", handleStorage);
    };
  }, [refreshProfile]);

  const applyAuthSession = useCallback((auth: AuthResponse) => {
    saveAuthTokens(auth.accessToken, auth.refreshToken);
    setUser(auth.user);
    setIsLoading(false);
    window.dispatchEvent(new CustomEvent(AUTH_SESSION_EVENT, { detail: auth }));
  }, []);

  const adminLogin = useCallback((username: string, password: string, _rememberMe = false) => {
    if (username.trim() === "admin@123" && password === "admin@123") {
      setIsAdminAuthenticated(true);
      return true;
    }
    return false;
  }, []);

  const lockAdminGate = useCallback(() => {
    sessionStorage.removeItem(ADMIN_GATE_KEY);
    localStorage.removeItem(ADMIN_GATE_KEY);
    setIsAdminAuthenticated(false);
  }, []);

  const logout = useCallback(async () => {
    const refreshToken = getStoredRefreshToken();
    try {
      if (getStoredAccessToken()) {
        await authApi.logout(refreshToken);
      }
    } catch {
      // Ignore logout network errors on client clear
    } finally {
      clearAuthTokens();
      sessionStorage.removeItem(ADMIN_GATE_KEY);
      localStorage.removeItem(ADMIN_GATE_KEY);
      setIsAdminAuthenticated(false);
      setUser(null);
      window.dispatchEvent(new Event(AUTH_LOGOUT_EVENT));
    }
  }, []);

  return (
    <AuthContext.Provider
      value={{
        user,
        isAuthenticated: Boolean(user),
        isAdminAuthenticated,
        isLoading,
        applyAuthSession,
        adminLogin,
        lockAdminGate,
        refreshProfile,
        logout,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  return useContext(AuthContext);
}
