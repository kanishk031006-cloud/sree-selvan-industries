import { useState } from "react";
import { useNavigate } from "react-router-dom";
import {
  AlertCircle,
  Eye,
  EyeOff,
  KeyRound,
  Lock,
  LogIn,
  Mail,
  User,
  UserPlus,
} from "lucide-react";
import { authApi } from "@shared/api/phase2Api";
import { useAuth } from "@shared/contexts/AuthContext";

type AuthFormMode = "login" | "signup";

export function CustomerPortalAuthPage() {
  const navigate = useNavigate();
  const { applyAuthSession } = useAuth();

  const [customerMode, setCustomerMode] = useState<AuthFormMode>("login");
  const [showPassword, setShowPassword] = useState(false);
  const [rememberMe, setRememberMe] = useState(true);
  const [forgotHint, setForgotHint] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  // Shared Login State
  const [identifier, setIdentifier] = useState("");
  const [password, setPassword] = useState("");

  // Customer Sign Up State
  const [customerType, setCustomerType] = useState<"INDIVIDUAL" | "BUSINESS">("INDIVIDUAL");
  const [fullName, setFullName] = useState("");
  const [businessName, setBusinessName] = useState("");
  const [phone, setPhone] = useState("");
  const [email, setEmail] = useState("");
  const [city, setCity] = useState("Erode");
  const [signupPassword, setSignupPassword] = useState("");

  // Employee Sign Up State
  const activeMode: AuthFormMode = customerMode;

  const handleLogin = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setSubmitting(true);
    try {
      const auth = await authApi.login({
        identifier,
        password,
        portalType: "CUSTOMER",
      });
      applyAuthSession(auth);
      navigate("/customer/dashboard");
    } catch (err) {
      setError(err instanceof Error ? err.message : "Invalid credentials. Please try again.");
    } finally {
      setSubmitting(false);
    }
  };

  const handleSignup = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setSubmitting(true);
    try {
      const auth = await authApi.registerCustomer({
        customerType,
        fullName,
        businessName: customerType === "BUSINESS" ? businessName || undefined : undefined,
        phone,
        email: email || undefined,
        city: city || undefined,
        state: "Tamil Nadu",
        password: signupPassword,
      });
      applyAuthSession(auth);
      navigate("/customer/dashboard");
    } catch (err) {
      setError(err instanceof Error ? err.message : "Registration failed");
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="flex min-h-[calc(100vh-8rem)] items-center justify-center bg-[#F8FAFC] px-4 py-12 text-[#252525]">
      <div className="w-full max-w-lg overflow-hidden rounded-xl border border-[#E5E7EB] bg-[#FFFFFF] shadow-sm">
        {/* Customer Portal Header */}
        <div className="flex items-center justify-center gap-2 border-b border-[#E5E7EB] bg-[#F8FAFC] py-3.5 text-sm font-semibold text-[#252525]">
          <User className="h-4 w-4 text-[#2563EB]" />
          <span>Customer Portal</span>
        </div>

        <div className="p-5 sm:p-8">
          <div className="mb-5 space-y-2">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <span className="inline-block rounded-full border border-[#E5E7EB] bg-[#F8FAFC] px-3 py-0.5 text-xs font-medium text-[#252525]">
                {customerMode === "login" ? "Customer Sign In" : "Customer Registration"}
              </span>

              <div className="inline-flex rounded-lg border border-[#E5E7EB] bg-[#F8FAFC] p-0.5 text-xs">
                <button
                  type="button"
                  onClick={() => {
                    setCustomerMode("login");
                    setError(null);
                  }}
                  className={`rounded-md px-3 py-1 font-semibold transition ${
                    activeMode === "login"
                      ? "bg-[#FF790E] text-white"
                      : "text-[#64748B] hover:text-[#252525]"
                  }`}
                >
                  Login
                </button>
                <button
                  type="button"
                  onClick={() => {
                    setCustomerMode("signup");
                    setError(null);
                  }}
                  className={`rounded-md px-3 py-1 font-semibold transition ${
                    activeMode === "signup"
                      ? "bg-[#FF790E] text-white"
                      : "text-[#64748B] hover:text-[#252525]"
                  }`}
                >
                  Sign Up
                </button>
              </div>
            </div>

            <h1 className="flex items-center gap-2 text-xl font-bold text-[#252525]">
              {activeMode === "signup" ? (
                <UserPlus className="h-5 w-5 text-[#2563EB]" />
              ) : (
                <KeyRound className="h-5 w-5 text-[#2563EB]" />
              )}
              <span>
                {customerMode === "login" ? "Sign In to Your Account" : "Create Customer Account"}
              </span>
            </h1>

            <p className="text-sm text-[#64748B]">
              {customerMode === "login"
                ? "Sign in with your registered email or 10-digit mobile number."
                : "Register as an individual homeowner or B2B contractor / civil engineer."}
            </p>
          </div>

          {error && (
            <div
              role="alert"
              className="mb-4 flex items-center gap-2 rounded-lg border border-rose-200 bg-rose-50 px-3 py-2 text-xs text-rose-700"
            >
              <AlertCircle className="h-4 w-4 shrink-0" />
              <span>{error}</span>
            </div>
          )}

          {activeMode === "login" ? (
            <form onSubmit={handleLogin} className="space-y-4">
              <div className="space-y-1.5">
                <label htmlFor="portal-identifier" className="block text-xs font-semibold text-[#252525]">
                  Email or Mobile Number
                </label>
                <div className="relative">
                  <Mail className="pointer-events-none absolute left-3 top-2.5 h-4 w-4 text-[#2563EB]" />
                  <input
                    id="portal-identifier"
                    aria-label="Email or Mobile Number"
                    type="text"
                    value={identifier}
                    onChange={(e) => setIdentifier(e.target.value)}
                    placeholder="98422xxxxx or name@example.com"
                    required
                    className="h-10 w-full rounded-lg border border-[#E5E7EB] bg-[#FFFFFF] pl-9 pr-3 text-base sm:text-sm text-[#252525] placeholder:text-slate-400 focus:border-[#2563EB] focus:outline-none"
                  />
                </div>
              </div>

              <div className="space-y-1.5">
                <label htmlFor="portal-password" className="block text-xs font-semibold text-[#252525]">
                  Password
                </label>
                <div className="relative">
                  <Lock className="pointer-events-none absolute left-3 top-2.5 h-4 w-4 text-[#2563EB]" />
                  <input
                    id="portal-password"
                    aria-label="Password"
                    type={showPassword ? "text" : "password"}
                    value={password}
                    onChange={(e) => setPassword(e.target.value)}
                    placeholder="Password"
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
                  Contact Sree Selvan Industries administrator to reset your portal password.
                </p>
              )}

              <button
                type="submit"
                disabled={submitting}
                className="flex h-10 w-full items-center justify-center gap-2 rounded-lg bg-[#FF790E] text-sm font-semibold text-white shadow-sm transition hover:bg-[#EA6A05] disabled:opacity-60"
              >
                <LogIn className="h-4 w-4" />
                <span>{submitting ? "Signing in..." : "Sign In"}</span>
              </button>

              <div className="border-t border-[#E5E7EB] pt-3 text-center text-xs text-[#64748B]">
                New customer?{" "}
                <button
                  type="button"
                  onClick={() => {
                    setCustomerMode("signup");
                    setError(null);
                  }}
                  className="font-medium text-[#2563EB] hover:underline"
                >
                  Create an account
                </button>
              </div>
            </form>
          ) : (
            <form onSubmit={handleSignup} className="space-y-3.5">
              <div className="grid grid-cols-2 gap-2 text-xs">
                <button
                  type="button"
                  onClick={() => setCustomerType("INDIVIDUAL")}
                  className={`rounded-lg border py-2 font-semibold transition ${
                    customerType === "INDIVIDUAL"
                      ? "border-[#FF790E] bg-[#FFF7ED] text-[#FF790E]"
                      : "border-[#E5E7EB] bg-[#FFFFFF] text-[#64748B]"
                  }`}
                >
                  Individual
                </button>
                <button
                  type="button"
                  onClick={() => setCustomerType("BUSINESS")}
                  className={`rounded-lg border py-2 font-semibold transition ${
                    customerType === "BUSINESS"
                      ? "border-[#FF790E] bg-[#FFF7ED] text-[#FF790E]"
                      : "border-[#E5E7EB] bg-[#FFFFFF] text-[#64748B]"
                  }`}
                >
                  Business
                </button>
              </div>

              <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
                <div className="space-y-1">
                  <label htmlFor="signup-name" className="block text-xs font-semibold text-[#252525]">
                    Full Name
                  </label>
                  <input
                    id="signup-name"
                    type="text"
                    value={fullName}
                    onChange={(e) => setFullName(e.target.value)}
                    placeholder="Full Name"
                    required
                    className="h-10 w-full rounded-lg border border-[#E5E7EB] bg-[#FFFFFF] px-3 text-base sm:text-sm text-[#252525] placeholder:text-slate-400 focus:border-[#2563EB] focus:outline-none"
                  />
                </div>
                <div className="space-y-1">
                  <label htmlFor="signup-phone" className="block text-xs font-semibold text-[#252525]">
                    Mobile Number
                  </label>
                  <input
                    id="signup-phone"
                    type="text"
                    value={phone}
                    onChange={(e) => setPhone(e.target.value)}
                    placeholder="10-digit mobile"
                    required
                    className="h-10 w-full rounded-lg border border-[#E5E7EB] bg-[#FFFFFF] px-3 text-base sm:text-sm text-[#252525] placeholder:text-slate-400 focus:border-[#2563EB] focus:outline-none"
                  />
                </div>
              </div>

              {customerType === "BUSINESS" && (
                <div className="space-y-1">
                  <label htmlFor="signup-business" className="block text-xs font-semibold text-[#252525]">
                    Business / Firm Name
                  </label>
                  <input
                    id="signup-business"
                    type="text"
                    value={businessName}
                    onChange={(e) => setBusinessName(e.target.value)}
                    placeholder="Business / Contractor Firm Name"
                    required
                    className="h-10 w-full rounded-lg border border-[#E5E7EB] bg-[#FFFFFF] px-3 text-base sm:text-sm text-[#252525] placeholder:text-slate-400 focus:border-[#2563EB] focus:outline-none"
                  />
                </div>
              )}

              <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
                <div className="space-y-1">
                  <label htmlFor="signup-email" className="block text-xs font-semibold text-[#252525]">
                    Email (Optional)
                  </label>
                  <input
                    id="signup-email"
                    type="email"
                    value={email}
                    onChange={(e) => setEmail(e.target.value)}
                    placeholder="name@example.com"
                    className="h-10 w-full rounded-lg border border-[#E5E7EB] bg-[#FFFFFF] px-3 text-base sm:text-sm text-[#252525] placeholder:text-slate-400 focus:border-[#2563EB] focus:outline-none"
                  />
                </div>
                <div className="space-y-1">
                  <label htmlFor="signup-city" className="block text-xs font-semibold text-[#252525]">
                    City
                  </label>
                  <input
                    id="signup-city"
                    type="text"
                    value={city}
                    onChange={(e) => setCity(e.target.value)}
                    placeholder="City"
                    className="h-10 w-full rounded-lg border border-[#E5E7EB] bg-[#FFFFFF] px-3 text-base sm:text-sm text-[#252525] placeholder:text-slate-400 focus:border-[#2563EB] focus:outline-none"
                  />
                </div>
              </div>

              <div className="space-y-1">
                <label htmlFor="signup-password" className="block text-xs font-semibold text-[#252525]">
                  Password (min 8 characters)
                </label>
                <input
                  id="signup-password"
                  type="password"
                  value={signupPassword}
                  onChange={(e) => setSignupPassword(e.target.value)}
                  placeholder="Create password"
                  minLength={8}
                  required
                  className="h-10 w-full rounded-lg border border-[#E5E7EB] bg-[#FFFFFF] px-3 text-base sm:text-sm text-[#252525] placeholder:text-slate-400 focus:border-[#2563EB] focus:outline-none"
                />
              </div>

              <button
                type="submit"
                disabled={submitting}
                className="flex h-10 w-full items-center justify-center gap-2 rounded-lg bg-[#FF790E] text-sm font-semibold text-white shadow-sm transition hover:bg-[#EA6A05] disabled:opacity-60"
              >
                <UserPlus className="h-4 w-4" />
                <span>{submitting ? "Creating Account..." : "Sign Up"}</span>
              </button>

              <div className="border-t border-[#E5E7EB] pt-3 text-center text-xs text-[#64748B]">
                Already registered?{" "}
                <button
                  type="button"
                  onClick={() => {
                    setCustomerMode("login");
                    setError(null);
                  }}
                  className="font-medium text-[#2563EB] hover:underline"
                >
                  Sign In
                </button>
              </div>
            </form>
          )}
        </div>
      </div>
    </div>
  );
}
