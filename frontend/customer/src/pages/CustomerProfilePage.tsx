import { useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { MapPin, Plus, ShieldCheck } from "lucide-react";
import { authApi, customersApi } from "@shared/api/phase2Api";
import { useAuth } from "@shared/contexts/AuthContext";
import { PageHeader } from "@shared/components/dashboard/PageHeader";
import { Badge } from "@shared/components/ui/badge";
import { Button } from "@shared/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@shared/components/ui/card";
import { Input } from "@shared/components/ui/input";
import { Label } from "@shared/components/ui/label";

export function CustomerProfilePage() {
  const queryClient = useQueryClient();
  const { user, refreshProfile } = useAuth();
  const [label, setLabel] = useState("Home");
  const [line1, setLine1] = useState("");
  const [city, setCity] = useState("Erode");
  const [postalCode, setPostalCode] = useState("638011");

  const [otpCode, setOtpCode] = useState("");
  const [otpHint, setOtpHint] = useState<string | null>(null);

  const profileQuery = useQuery({
    queryKey: ["customer-me"],
    queryFn: () => customersApi.me(),
  });

  const addAddressMutation = useMutation({
    mutationFn: () =>
      customersApi.addAddress(profileQuery.data!.profile.id, {
        label,
        addressType: "DELIVERY",
        line1,
        city,
        state: "Tamil Nadu",
        postalCode,
        isDefault: profileQuery.data!.addresses.length === 0,
      }),
    onSuccess: () => {
      setLine1("");
      void queryClient.invalidateQueries({ queryKey: ["customer-me"] });
    },
  });

  const issueOtpMutation = useMutation({
    mutationFn: () => authApi.issueGuestLinkChallenge(),
    onSuccess: (res) => {
      setOtpHint(res.devPreviewCode ? `Dev preview code: ${res.devPreviewCode}` : `Sent to ${res.maskedPhone}`);
      if (res.devPreviewCode) setOtpCode(res.devPreviewCode);
    },
  });

  const confirmOtpMutation = useMutation({
    mutationFn: () => authApi.confirmGuestLink(otpCode),
    onSuccess: async () => {
      setOtpCode("");
      setOtpHint(null);
      await refreshProfile();
      void queryClient.invalidateQueries({ queryKey: ["customer-me"] });
    },
  });

  return (
    <div className="space-y-6">
      <PageHeader
        title="My Customer Profile"
        description="Manage your contact details, delivery addresses, and prior guest enquiry linking."
      />

      {user && user.unlinkedGuestMatchesCount > 0 && (
        <Card className="border-[#FDE68A] bg-[#FFFBEB]">
          <CardHeader>
            <CardTitle className="flex items-center gap-2 text-base text-[#92400E]">
              <ShieldCheck className="h-4 w-4" />
              {user.unlinkedGuestMatchesCount} Prior Guest Enquiry Match(es) Found
            </CardTitle>
          </CardHeader>
          <CardContent className="flex flex-wrap items-center gap-3">
            {!otpHint ? (
              <Button size="sm" onClick={() => issueOtpMutation.mutate()} disabled={issueOtpMutation.isPending}>
                Send Verification OTP
              </Button>
            ) : (
              <>
                <span className="text-xs text-[#92400E]">{otpHint}</span>
                <Input
                  value={otpCode}
                  onChange={(e) => setOtpCode(e.target.value)}
                  placeholder="6-digit OTP"
                  className="w-36 bg-white"
                  maxLength={6}
                />
                <Button size="sm" onClick={() => confirmOtpMutation.mutate()} disabled={confirmOtpMutation.isPending}>
                  Verify &amp; Link
                </Button>
              </>
            )}
          </CardContent>
        </Card>
      )}

      {profileQuery.isError ? (
        <p className="text-sm text-[#DC2626]">Sign in as a Customer to view your profile.</p>
      ) : profileQuery.data ? (
        <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
          <Card className="border-[#E2E8F0]">
            <CardHeader>
              <CardTitle className="text-base">Account Summary</CardTitle>
            </CardHeader>
            <CardContent className="space-y-2 text-sm">
              <div className="flex items-center gap-2">
                <span className="font-semibold text-[#0F172A]">{profileQuery.data.profile.fullName}</span>
                <Badge variant="neutral">{profileQuery.data.profile.customerCode}</Badge>
                <Badge variant="default">{profileQuery.data.profile.customerType}</Badge>
              </div>
              <p className="text-[#475569]">Mobile: {profileQuery.data.profile.phone}</p>
              {profileQuery.data.profile.email && (
                <p className="text-[#475569]">Email: {profileQuery.data.profile.email}</p>
              )}
              {profileQuery.data.profile.businessName && (
                <p className="text-[#475569]">Business: {profileQuery.data.profile.businessName}</p>
              )}
            </CardContent>
          </Card>

          <Card className="border-[#E2E8F0]">
            <CardHeader>
              <CardTitle className="flex items-center gap-2 text-base">
                <MapPin className="h-4 w-4 text-[#2563EB]" />
                Saved Addresses ({profileQuery.data.addresses.length})
              </CardTitle>
            </CardHeader>
            <CardContent className="space-y-4">
              <ul className="space-y-2 text-xs text-[#334155]">
                {profileQuery.data.addresses.map((a) => (
                  <li key={a.id} className="rounded border border-[#E2E8F0] p-2.5">
                    <span className="font-semibold">{a.label}</span> — {a.line1}, {a.city}, {a.state}{" "}
                    {a.postalCode}
                  </li>
                ))}
              </ul>

              <form
                onSubmit={(e) => {
                  e.preventDefault();
                  addAddressMutation.mutate();
                }}
                className="grid grid-cols-1 gap-2 sm:grid-cols-2"
              >
                <div className="space-y-1">
                  <Label htmlFor="addrLabel">Label</Label>
                  <Input id="addrLabel" value={label} onChange={(e) => setLabel(e.target.value)} required />
                </div>
                <div className="space-y-1">
                  <Label htmlFor="addrPin">PIN Code</Label>
                  <Input
                    id="addrPin"
                    value={postalCode}
                    onChange={(e) => setPostalCode(e.target.value)}
                    required
                  />
                </div>
                <div className="space-y-1 sm:col-span-2">
                  <Label htmlFor="addrLine1">Address Line</Label>
                  <Input id="addrLine1" value={line1} onChange={(e) => setLine1(e.target.value)} required />
                </div>
                <div className="space-y-1">
                  <Label htmlFor="addrCity">City</Label>
                  <Input id="addrCity" value={city} onChange={(e) => setCity(e.target.value)} required />
                </div>
                <div className="flex items-end">
                  <Button type="submit" size="sm" disabled={addAddressMutation.isPending}>
                    <Plus className="mr-1 h-4 w-4" />
                    Add Address
                  </Button>
                </div>
              </form>
            </CardContent>
          </Card>
        </div>
      ) : null}
    </div>
  );
}
