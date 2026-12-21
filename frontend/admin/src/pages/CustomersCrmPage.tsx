import { useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Plus, Search, Users } from "lucide-react";
import { customersApi } from "@shared/api/phase2Api";
import { PageHeader } from "@shared/components/dashboard/PageHeader";
import { Badge } from "@shared/components/ui/badge";
import { Button } from "@shared/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@shared/components/ui/card";
import { Input } from "@shared/components/ui/input";
import { Label } from "@shared/components/ui/label";
import type { CustomerSummary } from "@shared/types/api";

export function CustomersCrmPage() {
  const queryClient = useQueryClient();
  const [search, setSearch] = useState("");
  const [selectedId, setSelectedId] = useState<string | null>(null);
  const [showCreate, setShowCreate] = useState(false);

  // Create customer form
  const [customerType, setCustomerType] = useState<"INDIVIDUAL" | "BUSINESS">("INDIVIDUAL");
  const [fullName, setFullName] = useState("");
  const [businessName, setBusinessName] = useState("");
  const [phone, setPhone] = useState("");
  const [email, setEmail] = useState("");
  const [gstNumber, setGstNumber] = useState("");

  // Add note form
  const [noteContent, setNoteContent] = useState("");

  const customersQuery = useQuery({
    queryKey: ["customers", search],
    queryFn: () => customersApi.list({ search: search || undefined, page: 0, size: 25 }),
  });

  const detailQuery = useQuery({
    queryKey: ["customer-detail", selectedId],
    queryFn: () => customersApi.get(selectedId!),
    enabled: Boolean(selectedId),
  });

  const createMutation = useMutation({
    mutationFn: () =>
      customersApi.create({
        customerType,
        fullName,
        businessName: customerType === "BUSINESS" ? businessName || undefined : undefined,
        phone,
        email: email || undefined,
        gstNumber: gstNumber || undefined,
      }),
    onSuccess: (created) => {
      setShowCreate(false);
      setFullName("");
      setBusinessName("");
      setPhone("");
      setEmail("");
      setGstNumber("");
      setSelectedId(created.id);
      void queryClient.invalidateQueries({ queryKey: ["customers"] });
    },
  });

  const noteMutation = useMutation({
    mutationFn: () =>
      customersApi.addNote(selectedId!, {
        noteType: "NOTE",
        content: noteContent,
      }),
    onSuccess: () => {
      setNoteContent("");
      void queryClient.invalidateQueries({ queryKey: ["customer-detail", selectedId] });
    },
  });

  const items: CustomerSummary[] = customersQuery.data?.items ?? [];

  return (
    <div className="space-y-6">
      <PageHeader
        title="Customer Management & CRM"
        description="B2C individual buyers, B2B contractors, guest enquiry profiles, addresses, and interaction notes."
        actions={
          <Button onClick={() => setShowCreate((v) => !v)} size="sm">
            <Plus className="mr-1.5 h-4 w-4" />
            {showCreate ? "Close Form" : "New Customer"}
          </Button>
        }
      />

      {showCreate && (
        <Card className="border-[#E2E8F0]">
          <CardHeader>
            <CardTitle className="text-base">Create Customer Profile</CardTitle>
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
                <Label>Customer Type</Label>
                <div className="flex gap-2">
                  <Button
                    type="button"
                    size="sm"
                    variant={customerType === "INDIVIDUAL" ? "default" : "outline"}
                    onClick={() => setCustomerType("INDIVIDUAL")}
                  >
                    Individual
                  </Button>
                  <Button
                    type="button"
                    size="sm"
                    variant={customerType === "BUSINESS" ? "default" : "outline"}
                    onClick={() => setCustomerType("BUSINESS")}
                  >
                    Business
                  </Button>
                </div>
              </div>
              <div className="space-y-1.5">
                <Label htmlFor="crmFullName">Full Name</Label>
                <Input id="crmFullName" value={fullName} onChange={(e) => setFullName(e.target.value)} required />
              </div>
              <div className="space-y-1.5">
                <Label htmlFor="crmPhone">Mobile Number</Label>
                <Input id="crmPhone" value={phone} onChange={(e) => setPhone(e.target.value)} required />
              </div>
              {customerType === "BUSINESS" && (
                <>
                  <div className="space-y-1.5">
                    <Label htmlFor="crmBusiness">Business Name</Label>
                    <Input
                      id="crmBusiness"
                      value={businessName}
                      onChange={(e) => setBusinessName(e.target.value)}
                    />
                  </div>
                  <div className="space-y-1.5">
                    <Label htmlFor="crmGst">GSTIN</Label>
                    <Input id="crmGst" value={gstNumber} onChange={(e) => setGstNumber(e.target.value)} />
                  </div>
                </>
              )}
              <div className="space-y-1.5">
                <Label htmlFor="crmEmail">Email</Label>
                <Input id="crmEmail" type="email" value={email} onChange={(e) => setEmail(e.target.value)} />
              </div>
              <div className="flex items-end sm:col-span-3">
                <Button type="submit" disabled={createMutation.isPending}>
                  {createMutation.isPending ? "Saving..." : "Save Customer"}
                </Button>
              </div>
            </form>
          </CardContent>
        </Card>
      )}

      <div className="grid grid-cols-1 gap-6 lg:grid-cols-3">
        <Card className="border-[#E2E8F0] lg:col-span-2">
          <CardHeader className="flex flex-row items-center justify-between gap-4">
            <CardTitle className="flex items-center gap-2 text-base">
              <Users className="h-4 w-4 text-[#2563EB]" />
              Customers ({customersQuery.data?.totalElements ?? 0})
            </CardTitle>
            <div className="relative w-64">
              <Search className="absolute left-2.5 top-2.5 h-4 w-4 text-[#94A3B8]" />
              <Input
                value={search}
                onChange={(e) => setSearch(e.target.value)}
                placeholder="Search name, phone, code..."
                className="pl-8"
              />
            </div>
          </CardHeader>
          <CardContent>
            {customersQuery.isError ? (
              <p className="text-sm text-[#DC2626]">
                Sign in with an Admin, Manager, or Owner account to view customers.
              </p>
            ) : items.length === 0 ? (
              <p className="text-sm text-[#64748B]">No customers found.</p>
            ) : (
              <div className="divide-y divide-[#E2E8F0]">
                {items.map((c) => (
                  <button
                    key={c.id}
                    type="button"
                    onClick={() => setSelectedId(c.id)}
                    className={`flex w-full items-center justify-between py-3 text-left transition hover:bg-[#F8FAFC] ${
                      selectedId === c.id ? "bg-[#EFF6FF] px-2" : ""
                    }`}
                  >
                    <div>
                      <div className="flex items-center gap-2">
                        <span className="font-medium text-[#0F172A]">{c.fullName}</span>
                        <Badge variant="neutral">{c.customerCode}</Badge>
                        {c.isGuest && <Badge variant="warning">Guest</Badge>}
                      </div>
                      <p className="text-xs text-[#64748B]">
                        {c.phone} {c.businessName ? `• ${c.businessName}` : ""}
                      </p>
                    </div>
                    <Badge variant="default">{c.customerType}</Badge>
                  </button>
                ))}
              </div>
            )}
          </CardContent>
        </Card>

        <Card className="border-[#E2E8F0]">
          <CardHeader>
            <CardTitle className="text-base">Customer Detail &amp; Notes</CardTitle>
          </CardHeader>
          <CardContent className="space-y-4">
            {!selectedId ? (
              <p className="text-sm text-[#64748B]">Select a customer from the list to view addresses and CRM notes.</p>
            ) : detailQuery.isLoading ? (
              <p className="text-sm text-[#64748B]">Loading customer detail...</p>
            ) : detailQuery.data ? (
              <>
                <div className="space-y-1 text-sm">
                  <p className="font-semibold text-[#0F172A]">{detailQuery.data.profile.fullName}</p>
                  <p className="text-xs text-[#64748B]">{detailQuery.data.profile.phone}</p>
                  {detailQuery.data.profile.gstNumber && (
                    <p className="text-xs text-[#64748B]">GSTIN: {detailQuery.data.profile.gstNumber}</p>
                  )}
                </div>

                <div>
                  <h4 className="mb-1.5 text-xs font-semibold uppercase tracking-wide text-[#64748B]">
                    Addresses ({detailQuery.data.addresses.length})
                  </h4>
                  {detailQuery.data.addresses.length === 0 ? (
                    <p className="text-xs text-[#94A3B8]">No saved addresses.</p>
                  ) : (
                    <ul className="space-y-1.5 text-xs text-[#334155]">
                      {detailQuery.data.addresses.map((a) => (
                        <li key={a.id} className="rounded border border-[#E2E8F0] p-2">
                          <span className="font-medium">{a.label}</span> — {a.line1}, {a.city} {a.postalCode}
                        </li>
                      ))}
                    </ul>
                  )}
                </div>

                <div className="space-y-2">
                  <h4 className="text-xs font-semibold uppercase tracking-wide text-[#64748B]">
                    Interaction Notes ({detailQuery.data.notes.length})
                  </h4>
                  <form
                    onSubmit={(e) => {
                      e.preventDefault();
                      if (noteContent.trim()) noteMutation.mutate();
                    }}
                    className="flex gap-2"
                  >
                    <Input
                      value={noteContent}
                      onChange={(e) => setNoteContent(e.target.value)}
                      placeholder="Add call or follow-up note..."
                    />
                    <Button type="submit" size="sm" disabled={noteMutation.isPending}>
                      Add
                    </Button>
                  </form>
                  <ul className="space-y-1.5 text-xs">
                    {detailQuery.data.notes.map((n) => (
                      <li key={n.id} className="rounded bg-[#F8FAFC] p-2 text-[#334155]">
                        {n.content}
                      </li>
                    ))}
                  </ul>
                </div>
              </>
            ) : null}
          </CardContent>
        </Card>
      </div>
    </div>
  );
}
