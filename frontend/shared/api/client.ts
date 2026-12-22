import axios, { type InternalAxiosRequestConfig } from "axios";

export const AUTH_ACCESS_KEY = "ssi_access_token";
export const AUTH_REFRESH_KEY = "ssi_refresh_token";
export const AUTH_EXPIRED_EVENT = "ssi:auth-expired";
export const AUTH_LOGOUT_EVENT = "ssi:auth-logout";
export const AUTH_SESSION_EVENT = "ssi:auth-session";

export function getStoredAccessToken(): string | null {
  return localStorage.getItem(AUTH_ACCESS_KEY) ?? sessionStorage.getItem(AUTH_ACCESS_KEY);
}

export function getStoredRefreshToken(): string | null {
  return localStorage.getItem(AUTH_REFRESH_KEY) ?? sessionStorage.getItem(AUTH_REFRESH_KEY);
}

export function saveAuthTokens(accessToken: string, refreshToken: string): void {
  localStorage.setItem(AUTH_ACCESS_KEY, accessToken);
  localStorage.setItem(AUTH_REFRESH_KEY, refreshToken);
  sessionStorage.setItem(AUTH_ACCESS_KEY, accessToken);
  sessionStorage.setItem(AUTH_REFRESH_KEY, refreshToken);
}

export function clearAuthTokens(): void {
  localStorage.removeItem(AUTH_ACCESS_KEY);
  localStorage.removeItem(AUTH_REFRESH_KEY);
  sessionStorage.removeItem(AUTH_ACCESS_KEY);
  sessionStorage.removeItem(AUTH_REFRESH_KEY);
}

const API_BASE_URL =
  import.meta.env.VITE_API_BASE_URL ??
  (import.meta.env.DEV ? "/api/v1" : "http://localhost:8080/api/v1");

const AUTH_SKIP_REFRESH_PATHS = [
  "/auth/login",
  "/auth/register",
  "/auth/refresh",
  "/auth/bootstrap-owner",
];

interface RetryableRequestConfig extends InternalAxiosRequestConfig {
  _retry?: boolean;
}

export const apiClient = axios.create({
  baseURL: API_BASE_URL,
  timeout: 15000,
  headers: {
    "Content-Type": "application/json",
  },
});

let refreshPromise: Promise<string | null> | null = null;

async function tryRefreshAccessToken(): Promise<string | null> {
  if (refreshPromise) {
    return refreshPromise;
  }
  const refreshToken = getStoredRefreshToken();
  if (!refreshToken) {
    return null;
  }

  refreshPromise = (async () => {
    try {
      const res = await axios.post(`${API_BASE_URL}/auth/refresh`, {
        refreshToken,
      });
      const authData = res?.data?.data;
      if (authData?.accessToken && authData?.refreshToken) {
        saveAuthTokens(authData.accessToken, authData.refreshToken);
        window.dispatchEvent(new CustomEvent(AUTH_SESSION_EVENT, { detail: authData }));
        return authData.accessToken as string;
      }
      return null;
    } catch {
      return null;
    } finally {
      refreshPromise = null;
    }
  })();

  return refreshPromise;
}

apiClient.interceptors.request.use((config) => {
  const accessToken = getStoredAccessToken();
  if (accessToken) {
    config.headers.Authorization = `Bearer ${accessToken}`;
  }
  return config;
});

apiClient.interceptors.response.use(
  (response) => response,
  async (error) => {
    const status = error?.response?.status;
    const originalConfig = error?.config as RetryableRequestConfig | undefined;
    const requestUrl = originalConfig?.url ?? "";
    const isAuthEndpoint = AUTH_SKIP_REFRESH_PATHS.some((path) => requestUrl.includes(path));

    if (status === 401 && originalConfig && !originalConfig._retry && !isAuthEndpoint) {
      originalConfig._retry = true;
      const freshToken = await tryRefreshAccessToken();
      if (freshToken) {
        if (typeof originalConfig.headers?.set === "function") {
          originalConfig.headers.set("Authorization", `Bearer ${freshToken}`);
        } else {
          originalConfig.headers = originalConfig.headers ?? ({} as RetryableRequestConfig["headers"]);
          originalConfig.headers.Authorization = `Bearer ${freshToken}`;
        }
        return apiClient(originalConfig);
      }

      clearAuthTokens();
      window.dispatchEvent(new Event(AUTH_EXPIRED_EVENT));
      return Promise.reject(
        new Error(
          "Your customer session expired or requires sign-in. Please sign in or register below to complete your order."
        )
      );
    }

    const message =
      error?.response?.data?.message ||
      error?.message ||
      "Unable to connect right now. Please try again in a moment.";
    return Promise.reject(new Error(message));
  }
);
