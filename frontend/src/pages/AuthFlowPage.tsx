import { useEffect, useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { AlertCircle, CheckCircle2, KeyRound, ShieldCheck, UserPlus } from "lucide-react";
import { authApi } from "@/api/phase2Api";
import { useAuth } from "@/contexts/AuthContext";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import type { OtpChallengeResponse, UserProfileSummary } from "@/types/api";

function portalRouteForUser(user: UserProfileSummary): string {
  if (user.roles.includes("CUSTOMER")) {
    return "/customer/dashboard";
  }
  return "/dashboard";
}

export function AuthFlowPage({ mode }: { mode: "login" | "register" }) {
  const navigate = useNavigate();
  const { applyAuthSession, refreshProfile } = useAuth();

  const [ownerBootstrapped, setOwnerBootstrapped] = useState<boolean>(true);
  const [showBootstrapForm, setShowBootstrapForm] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  // Login state
  const [identifier, setIdentifier] = useState("");
  const [password, setPassword] = useState("");

  // Bootstrap Owner state
  const [ownerName, setOwnerName] = useState("");
  const [ownerPhone, setOwnerPhone] = useState("");
  const [ownerEmail, setOwnerEmail] = useState("");
  const [ownerPassword, setOwnerPassword] = useState("");

  // Registration state
  const [customerType, setCustomerType] = useState<"INDIVIDUAL" | "BUSINESS">("INDIVIDUAL");
  const [fullName, setFullName] = useState("");
  const [businessName, setBusinessName] = useState("");
  const [phone, setPhone] = useState("");
  const [email, setEmail] = useState("");
  const [gstNumber, setGstNumber] = useState("");
  const [addressLine1, setAddressLine1] = useState("");
  const [city, setCity] = useState("Erode");
  const [postalCode] = useState("638011");
  const [regPassword, setRegPassword] = useState("");

  // Guest linking OTP step after registration/login
  const [pendingUser, setPendingUser] = useState<UserProfileSummary | null>(null);
  const [otpChallenge, setOtpChallenge] = useState<OtpChallengeResponse | null>(null);
  const [otpCode, setOtpCode] = useState("");
  const [linkSuccessMessage, setLinkSuccessMessage] = useState<string | null>(null);

  useEffect(() => {
    authApi
      .bootstrapStatus()
      .then((res) => {
        setOwnerBootstrapped(res.ownerBootstrapped);
        if (!res.ownerBootstrapped && mode === "login") {
          setShowBootstrapForm(true);
        }
      })
      .catch(() => {
        // Ignore if backend is offline
      });
  }, [mode]);

  const handleLogin = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setSubmitting(true);
    try {
      const auth = await authApi.login({ identifier, password });
      applyAuthSession(auth);
      if (auth.user.unlinkedGuestMatchesCount > 0) {
        setPendingUser(auth.user);
      } else {
        navigate(portalRouteForUser(auth.user));
      }
    } catch (err) {
      setError(err instanceof Error ? err.message : "Login failed");
    } finally {
      setSubmitting(false);
    }
  };

  const handleBootstrapOwner = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setSubmitting(true);
    try {
      const auth = await authApi.bootstrapOwner({
        fullName: ownerName,
        phone: ownerPhone,
        email: ownerEmail,
        password: ownerPassword,
      });
      applyAuthSession(auth);
      navigate("/dashboard");
    } catch (err) {
      setError(err instanceof Error ? err.message : "Owner bootstrap failed");
    } finally {
      setSubmitting(false);
    }
  };

  const handleRegister = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setSubmitting(true);
    try {
      const auth = await authApi.registerCustomer({
        customerType,
        fullName,
        businessName: customerType === "BUSINESS" ? businessName : undefined,
        phone,
        email: email || undefined,
        gstNumber: customerType === "BUSINESS" ? gstNumber || undefined : undefined,
        password: regPassword,
        addressLine1: addressLine1 || undefined,
        city: city || undefined,
        state: "Tamil Nadu",
        postalCode: postalCode || undefined,
      });
      applyAuthSession(auth);
      if (auth.user.unlinkedGuestMatchesCount > 0) {
        setPendingUser(auth.user);
      } else {
        navigate("/customer/dashboard");
      }
    } catch (err) {
      setError(err instanceof Error ? err.message : "Registration failed");
    } finally {
      setSubmitting(false);
    }
  };

  const handleIssueOtp = async () => {
    setError(null);
    setSubmitting(true);
    try {
      const challenge = await authApi.issueGuestLinkChallenge();
      setOtpChallenge(challenge);
      if (challenge.devPreviewCode) {
        setOtpCode(challenge.devPreviewCode);
      }
    } catch (err) {
      setError(err instanceof Error ? err.message : "Failed to send verification code");
    } finally {
      setSubmitting(false);
    }
  };

  const handleConfirmGuestLink = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setSubmitting(true);
    try {
      const result = await authApi.confirmGuestLink(otpCode);
      await refreshProfile();
      setLinkSuccessMessage(
        `Linked ${result.linkedGuestCustomerCount} guest profile(s) and ${result.transferredEnquiriesCount} enquiry(s).`
      );
    } catch (err) {
      setError(err instanceof Error ? err.message : "OTP verification failed");
    } finally {
      setSubmitting(false);
    }
  };

  if (pendingUser) {
    return (
      <div className="mx-auto max-w-lg px-4 py-12">
        <Card className="border-[#E2E8F0]">
          <CardHeader>
            <div className="mb-2 flex items-center gap-2">
              <Badge variant="warning">Guest Enquiries Found</Badge>
            </div>
            <CardTitle>Link Prior Guest Enquiries</CardTitle>
            <CardDescription>
              We found {pendingUser.unlinkedGuestMatchesCount} prior guest enquiry record(s) matching your mobile number.
              Verify with a 6-digit code to merge them into your account.
            </CardDescription>
          </CardHeader>
          <CardContent className="space-y-4">
            {error && (
              <div className="flex items-center gap-2 rounded-md border border-[#FECACA] bg-[#FEF2F2] p-3 text-sm text-[#B91C1C]">
                <AlertCircle className="h-4 w-4 shrink-0" />
                <span>{error}</span>
              </div>
            )}
            {linkSuccessMessage ? (
              <div className="space-y-4">
                <div className="flex items-center gap-2 rounded-md border border-[#BBF7D0] bg-[#F0FDF4] p-3 text-sm text-[#15803D]">
                  <CheckCircle2 className="h-4 w-4 shrink-0" />
                  <span>{linkSuccessMessage}</span>
                </div>
                <Button className="w-full" onClick={() => navigate(portalRouteForUser(pendingUser))}>
                  Continue to Portal
                </Button>
              </div>
            ) : !otpChallenge ? (
              <div className="flex gap-3">
                <Button onClick={handleIssueOtp} disabled={submitting} className="flex-1">
                  Send Verification Code
                </Button>
                <Button
                  variant="outline"
                  onClick={() => navigate(portalRouteForUser(pendingUser))}
                >
                  Skip for Now
                </Button>
              </div>
            ) : (
              <form onSubmit={handleConfirmGuestLink} className="space-y-4">
                <p className="text-xs text-[#64748B]">
                  Code sent to {otpChallenge.maskedPhone}.
                  {otpChallenge.devPreviewCode && (
                    <span className="ml-1 font-mono font-semibold text-[#1E293B]">
                      (Dev preview: {otpChallenge.devPreviewCode})
                    </span>
                  )}
                </p>
                <div className="space-y-1.5">
                  <Label htmlFor="otpCode">6-Digit OTP</Label>
                  <Input
                    id="otpCode"
                    value={otpCode}
                    onChange={(e) => setOtpCode(e.target.value)}
                    placeholder="6-digit code"
                    maxLength={6}
                    required
                  />
                </div>
                <div className="flex gap-3">
                  <Button type="submit" disabled={submitting} className="flex-1">
                    Verify &amp; Merge Records
                  </Button>
                  <Button
                    type="button"
                    variant="outline"
                    onClick={() => navigate(portalRouteForUser(pendingUser))}
                  >
                    Skip
                  </Button>
                </div>
              </form>
            )}
          </CardContent>
        </Card>
      </div>
    );
  }

  return (
    <div className="mx-auto max-w-xl px-4 py-12">
      <Card className="border-[#E2E8F0]">
        <CardHeader>
          <div className="flex items-center justify-between gap-2">
            <Badge variant="neutral">
              {showBootstrapForm
                ? "Initial Owner Setup"
                : mode === "login"
                  ? "Portal Sign In"
                  : "Customer Registration"}
            </Badge>
            {!ownerBootstrapped && mode === "login" && (
              <button
                type="button"
                onClick={() => setShowBootstrapForm((v) => !v)}
                className="text-xs font-medium text-[#2563EB] hover:underline"
              >
                {showBootstrapForm ? "Back to Login" : "First-time Owner Setup"}
              </button>
            )}
          </div>
          <CardTitle className="mt-2 flex items-center gap-2 text-xl">
            {showBootstrapForm ? (
              <>
                <ShieldCheck className="h-5 w-5 text-[#2563EB]" />
                Bootstrap Sree Selvan Industries Owner
              </>
            ) : mode === "login" ? (
              <>
                <KeyRound className="h-5 w-5 text-[#2563EB]" />
                Sign In to Your Account
              </>
            ) : (
              <>
                <UserPlus className="h-5 w-5 text-[#2563EB]" />
                Create Customer Account
              </>
            )}
          </CardTitle>
          <CardDescription>
            {showBootstrapForm
              ? "No Owner account exists yet. Create the primary Owner account to manage staff, inventory, and quotations."
              : mode === "login"
                ? "Sign in with your registered email or 10-digit mobile number."
                : "Register as an individual homeowner or B2B contractor / civil engineer."}
          </CardDescription>
        </CardHeader>

        <CardContent className="space-y-4">
          {error && (
            <div className="flex items-center gap-2 rounded-md border border-[#FECACA] bg-[#FEF2F2] p-3 text-sm text-[#B91C1C]">
              <AlertCircle className="h-4 w-4 shrink-0" />
              <span>{error}</span>
            </div>
          )}

          {showBootstrapForm ? (
            <form onSubmit={handleBootstrapOwner} className="space-y-4">
              <div className="space-y-1.5">
                <Label htmlFor="ownerName">Owner Full Name</Label>
                <Input id="ownerName" value={ownerName} onChange={(e) => setOwnerName(e.target.value)} required />
              </div>
              <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
                <div className="space-y-1.5">
                  <Label htmlFor="ownerPhone">Mobile Number</Label>
                  <Input id="ownerPhone" value={ownerPhone} onChange={(e) => setOwnerPhone(e.target.value)} required />
                </div>
                <div className="space-y-1.5">
                  <Label htmlFor="ownerEmail">Email Address</Label>
                  <Input
                    id="ownerEmail"
                    type="email"
                    value={ownerEmail}
                    onChange={(e) => setOwnerEmail(e.target.value)}
                    required
                  />
                </div>
              </div>
              <div className="space-y-1.5">
                <Label htmlFor="ownerPassword">Password (min 8 chars)</Label>
                <Input
                  id="ownerPassword"
                  type="password"
                  value={ownerPassword}
                  onChange={(e) => setOwnerPassword(e.target.value)}
                  minLength={8}
                  required
                />
              </div>
              <Button type="submit" disabled={submitting} className="w-full">
                {submitting ? "Creating Owner Account..." : "Create Owner Account"}
              </Button>
            </form>
          ) : mode === "login" ? (
            <form onSubmit={handleLogin} className="space-y-4">
              <div className="space-y-1.5">
                <Label htmlFor="identifier">Email or Mobile Number</Label>
                <Input
                  id="identifier"
                  value={identifier}
                  onChange={(e) => setIdentifier(e.target.value)}
                  placeholder="98422xxxxx or name@example.com"
                  required
                />
              </div>
              <div className="space-y-1.5">
                <Label htmlFor="password">Password</Label>
                <Input
                  id="password"
                  type="password"
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  required
                />
              </div>
              <Button type="submit" disabled={submitting} className="w-full">
                {submitting ? "Signing in..." : "Sign In"}
              </Button>
              <p className="text-center text-xs text-[#64748B]">
                New customer?{" "}
                <Link to="/register" className="font-medium text-[#2563EB] hover:underline">
                  Create an account
                </Link>
              </p>
            </form>
          ) : (
            <form onSubmit={handleRegister} className="space-y-4">
              <div className="grid grid-cols-2 gap-2">
                <Button
                  type="button"
                  variant={customerType === "INDIVIDUAL" ? "default" : "outline"}
                  onClick={() => setCustomerType("INDIVIDUAL")}
                >
                  Individual
                </Button>
                <Button
                  type="button"
                  variant={customerType === "BUSINESS" ? "default" : "outline"}
                  onClick={() => setCustomerType("BUSINESS")}
                >
                  Business / Contractor
                </Button>
              </div>

              <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
                <div className="space-y-1.5">
                  <Label htmlFor="fullName">Full Name</Label>
                  <Input id="fullName" value={fullName} onChange={(e) => setFullName(e.target.value)} required />
                </div>
                <div className="space-y-1.5">
                  <Label htmlFor="phone">Mobile Number</Label>
                  <Input id="phone" value={phone} onChange={(e) => setPhone(e.target.value)} required />
                </div>
              </div>

              {customerType === "BUSINESS" && (
                <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
                  <div className="space-y-1.5">
                    <Label htmlFor="businessName">Business / Firm Name</Label>
                    <Input
                      id="businessName"
                      value={businessName}
                      onChange={(e) => setBusinessName(e.target.value)}
                      required
                    />
                  </div>
                  <div className="space-y-1.5">
                    <Label htmlFor="gstNumber">GSTIN (Optional)</Label>
                    <Input id="gstNumber" value={gstNumber} onChange={(e) => setGstNumber(e.target.value)} />
                  </div>
                </div>
              )}

              <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
                <div className="space-y-1.5">
                  <Label htmlFor="email">Email (Optional)</Label>
                  <Input id="email" type="email" value={email} onChange={(e) => setEmail(e.target.value)} />
                </div>
                <div className="space-y-1.5">
                  <Label htmlFor="regPassword">Password (min 8 chars)</Label>
                  <Input
                    id="regPassword"
                    type="password"
                    value={regPassword}
                    onChange={(e) => setRegPassword(e.target.value)}
                    minLength={8}
                    required
                  />
                </div>
              </div>

              <div className="grid grid-cols-1 gap-4 sm:grid-cols-3">
                <div className="space-y-1.5 sm:col-span-2">
                  <Label htmlFor="addressLine1">Primary Address (Optional)</Label>
                  <Input
                    id="addressLine1"
                    value={addressLine1}
                    onChange={(e) => setAddressLine1(e.target.value)}
                    placeholder="Street / Site location"
                  />
                </div>
                <div className="space-y-1.5">
                  <Label htmlFor="city">City</Label>
                  <Input id="city" value={city} onChange={(e) => setCity(e.target.value)} />
                </div>
              </div>

              <Button type="submit" disabled={submitting} className="w-full">
                {submitting ? "Creating Account..." : "Register Account"}
              </Button>
              <p className="text-center text-xs text-[#64748B]">
                Already registered?{" "}
                <Link to="/login" className="font-medium text-[#2563EB] hover:underline">
                  Sign in
                </Link>
              </p>
            </form>
          )}
        </CardContent>
      </Card>
    </div>
  );
}
