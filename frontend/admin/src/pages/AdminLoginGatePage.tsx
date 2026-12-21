import { useState } from "react";
import { useNavigate } from "react-router-dom";
import { Eye, EyeOff, Lock, LogIn, ShieldCheck, User } from "lucide-react";
import { apiClient } from "@shared/api/client";
import { BrandLogo } from "@shared/components/common/BrandLogo";
import { useAuth } from "@shared/contexts/AuthContext";

const CUSTOMER_APP_URL =
  import.meta.env.VITE_CUSTOMER_APP_URL ?? "http://localhost:5173";

export function AdminLoginGatePage() {
  const navigate = useNavigate();
  const { adminLogin } = useAuth();
  const [username, setUsername] = useState("");
  const [password, setPassword] = useState("");
  const [showPassword, setShowPassword] = useState(false);
  const [rememberMe, setRememberMe] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [forgotHint, setForgotHint] = useState(false);

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    const ok = adminLogin(username, password, rememberMe);
    if (!ok) {
      setError("Invalid username or password");
      return;
    }
    void apiClient.post("/auth/admin-login-alert").catch(() => {
      // Do not block portal entry if SMS/backend is unreachable
    });
    navigate("/dashboard");
  };

  return (
    <div className="flex min-h-screen flex-col bg-[#F8FAFC] text-[#252525]">
      {/* Clean White Navigation Bar */}
      <header className="border-b border-[#E5E7EB] bg-[#FFFFFF]">
        <div className="mx-auto flex h-16 max-w-7xl items-center justify-between px-4 sm:px-6 lg:px-8">
          <BrandLogo />
          <a href={CUSTOMER_APP_URL} className="text-sm font-medium text-[#2563EB] hover:underline">
            &larr; Back to Customer Website
          </a>
        </div>
      </header>

      {/* Centered Clean Rounded Login Card */}
      <main className="flex flex-1 items-center justify-center px-4 py-8 sm:py-12">
        <div className="w-full max-w-md rounded-xl border border-[#E5E7EB] bg-[#FFFFFF] p-5 shadow-sm sm:p-8">
          <div className="mb-5 space-y-2">
            <span className="inline-block rounded-full border border-[#E5E7EB] bg-[#F8FAFC] px-3 py-0.5 text-xs font-medium text-[#252525]">
              Admin Portal
            </span>
            <h1 className="flex items-center gap-2 text-xl font-bold text-[#252525]">
              <ShieldCheck className="h-5 w-5 text-[#2563EB]" />
              <span>Admin Login</span>
            </h1>
            <p className="text-sm text-[#64748B]">
              Sign in with your administrator credentials to continue.
            </p>
          </div>

          <form onSubmit={handleSubmit} className="space-y-4">
            <div className="space-y-1.5">
              <label htmlFor="admin-username" className="block text-xs font-semibold text-[#252525]">
                Username
              </label>
              <div className="relative">
                <User className="pointer-events-none absolute left-3 top-2.5 h-4 w-4 text-[#2563EB]" />
                <input
                  id="admin-username"
                  aria-label="Username"
                  type="text"
                  value={username}
                  onChange={(e) => setUsername(e.target.value)}
                  placeholder="Username"
                  autoComplete="username"
                  required
                  className="h-10 w-full rounded-lg border border-[#E5E7EB] bg-[#FFFFFF] pl-9 pr-3 text-base sm:text-sm text-[#252525] placeholder:text-slate-400 focus:border-[#2563EB] focus:outline-none"
                />
              </div>
            </div>

            <div className="space-y-1.5">
              <label htmlFor="admin-password" className="block text-xs font-semibold text-[#252525]">
                Password
              </label>
              <div className="relative">
                <Lock className="pointer-events-none absolute left-3 top-2.5 h-4 w-4 text-[#2563EB]" />
                <input
                  id="admin-password"
                  aria-label="Password"
                  type={showPassword ? "text" : "password"}
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  placeholder="Password"
                  autoComplete="current-password"
                  required
                  className="h-10 w-full rounded-lg border border-[#E5E7EB] bg-[#FFFFFF] pl-9 pr-10 text-base sm:text-sm text-[#252525] placeholder:text-slate-400 focus:border-[#2563EB] focus:outline-none"
                />
                <button
                  type="button"
                  onClick={() => setShowPassword((v) => !v)}
                  aria-label={showPassword ? "Hide password" : "Show password"}
                  className="absolute right-3 top-2.5 text-[#2563EB] hover:opacity-80"
                >
                  {showPassword ? <EyeOff className="h-4 w-4" /> : <Eye className="h-4 w-4" />}
                </button>
              </div>
            </div>

            {error && (
              <p className="rounded-md border border-rose-200 bg-rose-50 px-3 py-2 text-center text-xs font-medium text-rose-600" role="alert">
                {error}
              </p>
            )}

            <div className="flex items-center justify-between text-xs">
              <label className="flex cursor-pointer items-center gap-2 text-[#252525] select-none">
                <input
                  type="checkbox"
                  checked={rememberMe}
                  onChange={(e) => setRememberMe(e.target.checked)}
                  className="h-3.5 w-3.5 rounded accent-[#FF790E]"
                />
                <span>Remember Me</span>
              </label>
              <button
                type="button"
                onClick={() => setForgotHint((v) => !v)}
                className="font-medium text-[#2563EB] hover:underline"
              >
                Forgot Password?
              </button>
            </div>

            {forgotHint && (
              <p className="text-center text-[11px] text-[#64748B]">
                Use administrator credentials configured for Sree Selvan Industries.
              </p>
            )}

            <button
              type="submit"
              className="flex h-10 w-full items-center justify-center gap-2 rounded-lg bg-[#FF790E] text-sm font-semibold text-white shadow-sm transition hover:bg-[#EA6A05] active:scale-[0.99]"
            >
              <LogIn className="h-4 w-4" />
              <span>Login</span>
            </button>

            <div className="border-t border-[#E5E7EB] pt-3 text-center text-xs text-[#64748B]">
              Authorized Access Only &bull; Sree Selvan Industries
            </div>
          </form>
        </div>
      </main>
    </div>
  );
}
