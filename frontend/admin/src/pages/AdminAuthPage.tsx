import { useState } from "react";
import { useNavigate } from "react-router-dom";
import { AlertCircle, Loader2, ShieldCheck } from "lucide-react";
import { authApi } from "@shared/api/phase2Api";
import { PageHeader } from "@shared/components/dashboard/PageHeader";
import { Button } from "@shared/components/ui/button";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@shared/components/ui/card";
import { Input } from "@shared/components/ui/input";
import { Label } from "@shared/components/ui/label";
import { useAuth } from "@shared/contexts/AuthContext";

export function AdminAuthPage() {
  const navigate = useNavigate();
  const { applyAuthSession } = useAuth();

  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [identifier, setIdentifier] = useState("");
  const [password, setPassword] = useState("");

  const handleLogin = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setLoading(true);
    try {
      const auth = await authApi.login({
        identifier: identifier.trim(),
        password,
        portalType: "EMPLOYEE",
      });
      const hasStaffRole = auth.user.roles.some((r) => r !== "CUSTOMER");
      if (!hasStaffRole) {
        setError("This account is a customer account. Please sign in with an Owner or Staff account issued by the Owner.");
        return;
      }
      applyAuthSession(auth);
      navigate("/dashboard");
    } catch (err) {
      setError(err instanceof Error ? err.message : "Invalid ID or password.");
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="space-y-6">
      <PageHeader
        title="Staff & Owner Sign In"
        description="Sign in using the ID and password provided by the Owner."
        breadcrumbs={[
          { label: "Dashboard", to: "/dashboard" },
          { label: "Sign In" },
        ]}
      />

      <div className="mx-auto max-w-md">
        <Card className="border-[#E2E8F0] shadow-sm">
          <CardHeader className="space-y-2">
            <div className="flex h-10 w-10 items-center justify-center rounded-lg bg-orange-50 text-[#F97316]">
              <ShieldCheck className="h-5 w-5" />
            </div>
            <CardTitle className="text-lg">Workspace Account Sign In</CardTitle>
            <CardDescription>
              Enter the email or mobile number and password issued by the Owner.
            </CardDescription>
          </CardHeader>

          <CardContent className="space-y-4">
            {error && (
              <div
                className="flex items-start gap-2 rounded-md border border-[#FECACA] bg-[#FEF2F2] p-3 text-xs text-[#B91C1C]"
                role="alert"
              >
                <AlertCircle className="mt-0.5 h-4 w-4 shrink-0" />
                <span>{error}</span>
              </div>
            )}

            <form onSubmit={handleLogin} className="space-y-4">
              <div className="space-y-1.5">
                <Label htmlFor="staff-identifier">Email or Mobile Number</Label>
                <Input
                  id="staff-identifier"
                  value={identifier}
                  onChange={(e) => setIdentifier(e.target.value)}
                  placeholder="Issued email or 10-digit mobile"
                  autoComplete="username"
                  required
                />
              </div>
              <div className="space-y-1.5">
                <Label htmlFor="staff-password">Password</Label>
                <Input
                  id="staff-password"
                  type="password"
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  placeholder="Enter your password"
                  autoComplete="current-password"
                  required
                />
              </div>
              <Button type="submit" disabled={loading} className="w-full">
                {loading && <Loader2 className="mr-1.5 h-4 w-4 animate-spin" />}
                Sign In
              </Button>
            </form>

            <p className="border-t border-[#E2E8F0] pt-3 text-center text-xs text-[#64748B]">
              Self-registration is disabled. Only the Owner can create and issue staff login credentials.
            </p>
          </CardContent>
        </Card>
      </div>
    </div>
  );
}
