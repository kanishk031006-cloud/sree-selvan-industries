import { useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Building2, Plus, Search } from "lucide-react";
import { suppliersApi } from "@shared/api/phase3Api";
import { PageHeader } from "@shared/components/dashboard/PageHeader";
import { Badge } from "@shared/components/ui/badge";
import { Button } from "@shared/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@shared/components/ui/card";
import { Input } from "@shared/components/ui/input";
import { Label } from "@shared/components/ui/label";

export function SuppliersPage() {
  const queryClient = useQueryClient();
  const [search, setSearch] = useState("");
  const [showCreate, setShowCreate] = useState(false);

  const [companyName, setCompanyName] = useState("");
  const [contactPerson, setContactPerson] = useState("");
  const [phone, setPhone] = useState("");
  const [gstNumber, setGstNumber] = useState("");
  const [city, setCity] = useState("Erode");

  const suppliersQuery = useQuery({
    queryKey: ["suppliers", search],
    queryFn: () => suppliersApi.list({ search: search || undefined, page: 0, size: 25 }),
  });

  const createMutation = useMutation({
    mutationFn: () =>
      suppliersApi.create({
        companyName,
        contactPerson: contactPerson || undefined,
        phone,
        gstNumber: gstNumber || undefined,
        city: city || undefined,
        state: "Tamil Nadu",
      }),
    onSuccess: () => {
      setShowCreate(false);
      setCompanyName("");
      setContactPerson("");
      setPhone("");
      setGstNumber("");
      void queryClient.invalidateQueries({ queryKey: ["suppliers"] });
    },
  });

  return (
    <div className="space-y-6">
      <PageHeader
        title="Raw Material Suppliers"
        description="Manage steel traders, hardware vendors, payment terms, and payable balances."
        actions={
          <Button size="sm" onClick={() => setShowCreate((v) => !v)}>
            <Plus className="mr-1.5 h-4 w-4" />
            {showCreate ? "Close Form" : "Add Supplier"}
          </Button>
        }
      />

      {showCreate && (
        <Card className="border-[#E2E8F0]">
          <CardHeader>
            <CardTitle className="text-base">New Supplier</CardTitle>
          </CardHeader>
          <CardContent>
            <form
              onSubmit={(e) => {
                e.preventDefault();
                createMutation.mutate();
              }}
              className="grid grid-cols-1 gap-4 sm:grid-cols-3"
            >
              <div className="space-y-1.5">
                <Label htmlFor="supCompany">Company Name</Label>
                <Input id="supCompany" value={companyName} onChange={(e) => setCompanyName(e.target.value)} required />
              </div>
              <div className="space-y-1.5">
                <Label htmlFor="supContact">Contact Person</Label>
                <Input id="supContact" value={contactPerson} onChange={(e) => setContactPerson(e.target.value)} />
              </div>
              <div className="space-y-1.5">
                <Label htmlFor="supPhone">Phone</Label>
                <Input id="supPhone" value={phone} onChange={(e) => setPhone(e.target.value)} required />
              </div>
              <div className="space-y-1.5">
                <Label htmlFor="supGst">GSTIN</Label>
                <Input id="supGst" value={gstNumber} onChange={(e) => setGstNumber(e.target.value)} />
              </div>
              <div className="space-y-1.5">
                <Label htmlFor="supCity">City</Label>
                <Input id="supCity" value={city} onChange={(e) => setCity(e.target.value)} />
              </div>
              <div className="flex items-end">
                <Button type="submit" disabled={createMutation.isPending}>
                  Save Supplier
                </Button>
              </div>
            </form>
          </CardContent>
        </Card>
      )}

      <Card className="border-[#E2E8F0]">
        <CardHeader className="flex flex-row items-center justify-between gap-4">
          <CardTitle className="flex items-center gap-2 text-base">
            <Building2 className="h-4 w-4 text-[#2563EB]" />
            Suppliers ({suppliersQuery.data?.totalElements ?? 0})
          </CardTitle>
          <div className="relative w-64">
            <Search className="absolute left-2.5 top-2.5 h-4 w-4 text-[#94A3B8]" />
            <Input
              value={search}
              onChange={(e) => setSearch(e.target.value)}
              placeholder="Search supplier..."
              className="pl-8"
            />
          </div>
        </CardHeader>
        <CardContent>
          {suppliersQuery.isError ? (
            <p className="text-sm text-[#DC2626]">Sign in to view suppliers.</p>
          ) : (
            <div className="divide-y divide-[#E2E8F0]">
              {(suppliersQuery.data?.items ?? []).map((s) => (
                <div key={s.id} className="flex flex-wrap items-center justify-between gap-4 py-3">
                  <div>
                    <div className="flex items-center gap-2">
                      <span className="font-medium text-[#0F172A]">{s.companyName}</span>
                      <Badge variant="neutral">{s.supplierCode}</Badge>
                    </div>
                    <p className="text-xs text-[#64748B]">
                      {s.phone} {s.contactPerson ? `• ${s.contactPerson}` : ""} {s.city ? `• ${s.city}` : ""}
                    </p>
                  </div>
                  <Badge variant={s.outstandingBalance > 0 ? "warning" : "success"}>
                    Balance: ₹{s.outstandingBalance.toFixed(2)}
                  </Badge>
                </div>
              ))}
            </div>
          )}
        </CardContent>
      </Card>
    </div>
  );
}
