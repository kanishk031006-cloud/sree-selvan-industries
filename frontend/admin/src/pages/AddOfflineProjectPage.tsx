import { useState } from "react";
import { Link } from "react-router-dom";
import { useQuery, useQueryClient } from "@tanstack/react-query";
import axios from "axios";
import {
  AlertCircle,
  ArrowLeft,
  CheckCircle2,
  FolderPlus,
  Loader2,
  MapPin,
  UserPlus,
  Users,
} from "lucide-react";
import { customersApi, projectsApi } from "@shared/api/phase2Api";
import { PageHeader } from "@shared/components/dashboard/PageHeader";
import { Badge } from "@shared/components/ui/badge";
import { Button } from "@shared/components/ui/button";
import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from "@shared/components/ui/card";
import { Input } from "@shared/components/ui/input";
import { Label } from "@shared/components/ui/label";
import { Textarea } from "@shared/components/ui/textarea";
import type { ProjectSummary } from "@shared/types/api";

const PROJECT_TYPE_PRESETS = [
  "Grill",
  "Staircase",
  "Compound Gate",
  "Truss Work",
  "MS Gate / SS Gate",
  "Safety Grill & Steel Door",
  "Steel Shed / Canopy",
  "Window & Balcony Railing",
  "Rolling Shutter",
  "Custom Fabrication",
];

const OFFLINE_SOURCES = [
  "Walk-in Workshop Visit",
  "Phone Call",
  "Site Visit",
  "Contractor / Engineer Referral",
  "WhatsApp / Direct Message",
  "Other Offline Source",
];

const PROJECT_STATUSES: { value: ProjectSummary["status"]; label: string }[] = [
  { value: "PLANNING", label: "Planning" },
  { value: "ACTIVE", label: "Active (In Progress)" },
  { value: "ON_HOLD", label: "On Hold" },
  { value: "COMPLETED", label: "Completed (Show on Website)" },
  { value: "CANCELLED", label: "Cancelled" },
];

export function AddOfflineProjectPage() {
  const queryClient = useQueryClient();

  const [customerMode, setCustomerMode] = useState<"NEW" | "EXISTING">("NEW");

  // New offline customer fields
  const [customerType, setCustomerType] = useState<"INDIVIDUAL" | "BUSINESS">("INDIVIDUAL");
  const [fullName, setFullName] = useState("");
  const [businessName, setBusinessName] = useState("");
  const [phone, setPhone] = useState("");
  const [email, setEmail] = useState("");
  const [gstNumber, setGstNumber] = useState("");

  // Optional site address for new customer
  const [addressLine1, setAddressLine1] = useState("");
  const [city, setCity] = useState("Erode");
  const [stateName, setStateName] = useState("Tamil Nadu");
  const [postalCode, setPostalCode] = useState("");

  // Existing customer field
  const [selectedCustomerId, setSelectedCustomerId] = useState("");

  // Project fields
  const [projectName, setProjectName] = useState("");
  const [projectTypePreset, setProjectTypePreset] = useState(PROJECT_TYPE_PRESETS[0]);
  const [customProjectType, setCustomProjectType] = useState("");
  const [status, setStatus] = useState<ProjectSummary["status"]>("ACTIVE");
  const [source, setSource] = useState(OFFLINE_SOURCES[0]);
  const [siteEngineer, setSiteEngineer] = useState("");
  const [sitePhone, setSitePhone] = useState("");
  const [expectedStart, setExpectedStart] = useState("");
  const [expectedEnd, setExpectedEnd] = useState("");
  const [notes, setNotes] = useState("");

  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [authNeeded, setAuthNeeded] = useState(false);
  const [createdProject, setCreatedProject] = useState<ProjectSummary | null>(null);

  const customersQuery = useQuery({
    queryKey: ["customers-dropdown"],
    queryFn: () => customersApi.list({ page: 0, size: 100 }),
    enabled: customerMode === "EXISTING",
  });

  const resetForm = () => {
    setFullName("");
    setBusinessName("");
    setPhone("");
    setEmail("");
    setGstNumber("");
    setAddressLine1("");
    setCity("Erode");
    setStateName("Tamil Nadu");
    setPostalCode("");
    setSelectedCustomerId("");
    setProjectName("");
    setProjectTypePreset(PROJECT_TYPE_PRESETS[0]);
    setCustomProjectType("");
    setStatus("ACTIVE");
    setSource(OFFLINE_SOURCES[0]);
    setSiteEngineer("");
    setSitePhone("");
    setExpectedStart("");
    setExpectedEnd("");
    setNotes("");
    setError(null);
    setAuthNeeded(false);
    setCreatedProject(null);
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setAuthNeeded(false);

    if (customerMode === "NEW") {
      if (fullName.trim().length < 2) {
        setError("Customer full name is required.");
        return;
      }
      if (!/^[0-9+\-\s()]{10,18}$/.test(phone.trim())) {
        setError("Enter a valid 10-digit customer mobile number.");
        return;
      }
    } else if (!selectedCustomerId) {
      setError("Please select an existing customer.");
      return;
    }

    if (projectName.trim().length < 2) {
      setError("Project name is required.");
      return;
    }

    const effectiveType =
      projectTypePreset === "Custom Fabrication" && customProjectType.trim()
        ? customProjectType.trim()
        : projectTypePreset;

    const noteParts: string[] = [`[Offline Source: ${source}]`];
    if (notes.trim()) {
      noteParts.push(notes.trim());
    }
    const combinedNotes = noteParts.join("\n");

    setSubmitting(true);
    try {
      let targetCustomerId = selectedCustomerId;
      let siteAddressId: string | undefined;

      if (customerMode === "NEW") {
        const createdCustomer = await customersApi.create({
          customerType,
          fullName: fullName.trim(),
          businessName: customerType === "BUSINESS" ? businessName.trim() || undefined : undefined,
          phone: phone.trim(),
          email: email.trim() || undefined,
          gstNumber: customerType === "BUSINESS" ? gstNumber.trim() || undefined : undefined,
          notes: `Added manually from offline project entry (${source}).`,
        });
        targetCustomerId = createdCustomer.id;

        if (addressLine1.trim() && city.trim() && postalCode.trim()) {
          const siteAddress = await customersApi.addAddress(targetCustomerId, {
            label: "Project Site",
            addressType: "SITE",
            line1: addressLine1.trim(),
            city: city.trim(),
            state: stateName.trim() || "Tamil Nadu",
            postalCode: postalCode.trim(),
            isDefault: true,
          });
          siteAddressId = siteAddress.id;
        }
      }

      const created = await projectsApi.create({
        customerId: targetCustomerId,
        projectName: projectName.trim(),
        projectType: effectiveType,
        siteAddressId,
        siteEngineer: siteEngineer.trim() || undefined,
        sitePhone: sitePhone.trim() || undefined,
        expectedStart: expectedStart || undefined,
        expectedEnd: expectedEnd || undefined,
        notes: combinedNotes,
      });

      let finalProject = created;
      if (status !== "ACTIVE") {
        finalProject = await projectsApi.update(created.id, {
          projectName: created.projectName,
          projectType: created.projectType ?? undefined,
          siteAddressId: created.siteAddressId ?? undefined,
          siteEngineer: created.siteEngineer ?? undefined,
          sitePhone: created.sitePhone ?? undefined,
          expectedStart: created.expectedStart ?? undefined,
          expectedEnd: created.expectedEnd ?? undefined,
          status,
          notes: created.notes ?? undefined,
        });
      }

      setCreatedProject(finalProject);
      void queryClient.invalidateQueries({ queryKey: ["projects"] });
      void queryClient.invalidateQueries({ queryKey: ["customers"] });
      void queryClient.invalidateQueries({ queryKey: ["customers-dropdown"] });
    } catch (err) {
      if (axios.isAxiosError(err) && (err.response?.status === 401 || err.response?.status === 403)) {
        setAuthNeeded(true);
        setError("Please sign in with an Owner, Admin, or Manager staff account to save offline projects.");
      } else {
        setError(
          err instanceof Error
            ? err.message
            : "Unable to save the offline project right now. Please try again."
        );
      }
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="space-y-6">
      <PageHeader
        title="Add Offline Project"
        description="Manually record walk-in, phone, or site-visit fabrication projects directly into the system."
        breadcrumbs={[
          { label: "Dashboard", to: "/dashboard" },
          { label: "Projects", to: "/projects-admin" },
          { label: "Add Offline Project" },
        ]}
        actions={
          <Button variant="outline" size="sm" asChild>
            <Link to="/projects-admin">
              <ArrowLeft className="mr-1.5 h-4 w-4" />
              All Projects
            </Link>
          </Button>
        }
      />

      {createdProject ? (
        <Card className="border-emerald-200 bg-emerald-50/70">
          <CardHeader>
            <CardTitle className="flex items-center gap-2 text-lg text-emerald-950">
              <CheckCircle2 className="h-5 w-5 text-[#16A34A]" />
              Offline Project Saved Successfully
            </CardTitle>
            <CardDescription className="text-emerald-900">
              Your manual project entry is now tracked in the Projects workspace
              {createdProject.status === "COMPLETED"
                ? " and published to the public Completed Projects showcase."
                : "."}
            </CardDescription>
          </CardHeader>
          <CardContent className="space-y-4">
            <div className="grid grid-cols-1 gap-3 rounded-lg border border-emerald-200 bg-white p-4 text-sm sm:grid-cols-2">
              <div>
                <p className="text-xs text-[#64748B]">Project Code</p>
                <p className="font-semibold text-[#0F172A]">{createdProject.projectCode}</p>
              </div>
              <div>
                <p className="text-xs text-[#64748B]">Status</p>
                <Badge variant={createdProject.status === "COMPLETED" ? "success" : "default"}>
                  {createdProject.status.replace("_", " ")}
                </Badge>
              </div>
              <div>
                <p className="text-xs text-[#64748B]">Project Name</p>
                <p className="font-medium text-[#0F172A]">{createdProject.projectName}</p>
              </div>
              <div>
                <p className="text-xs text-[#64748B]">Customer</p>
                <p className="font-medium text-[#0F172A]">{createdProject.customerName}</p>
              </div>
              <div>
                <p className="text-xs text-[#64748B]">Category / Type</p>
                <p className="text-[#334155]">{createdProject.projectType ?? "—"}</p>
              </div>
              <div>
                <p className="text-xs text-[#64748B]">Timeline</p>
                <p className="text-[#334155]">
                  {createdProject.expectedStart || createdProject.expectedEnd
                    ? `${createdProject.expectedStart ?? "TBD"} → ${createdProject.expectedEnd ?? "TBD"}`
                    : "Not specified"}
                </p>
              </div>
            </div>

            <div className="flex flex-wrap gap-2.5">
              <Button type="button" onClick={resetForm}>
                <FolderPlus className="mr-1.5 h-4 w-4" />
                Add Another Offline Project
              </Button>
              <Button type="button" variant="outline" asChild>
                <Link to="/projects-admin">View All Projects</Link>
              </Button>
            </div>
          </CardContent>
        </Card>
      ) : (
        <form onSubmit={handleSubmit} noValidate className="space-y-6">
          {error && (
            <div
              role="alert"
              className="flex flex-wrap items-center justify-between gap-3 rounded-lg border border-[#FECACA] bg-[#FEF2F2] p-3.5 text-sm text-[#B91C1C]"
            >
              <div className="flex items-start gap-2">
                <AlertCircle className="mt-0.5 h-4 w-4 shrink-0" />
                <span>{error}</span>
              </div>
              {authNeeded && (
                <Button size="sm" variant="outline" asChild>
                  <Link to="/auth">Staff Sign In</Link>
                </Button>
              )}
            </div>
          )}

          {/* Section 1: Customer Details */}
          <Card className="border-[#E2E8F0]">
            <CardHeader>
              <div className="flex flex-wrap items-center justify-between gap-3">
                <div>
                  <CardTitle className="text-base">1. Customer Details</CardTitle>
                  <CardDescription>
                    Create a new offline customer profile on the spot or pick an existing customer.
                  </CardDescription>
                </div>
                <div className="flex gap-2">
                  <Button
                    type="button"
                    size="sm"
                    variant={customerMode === "NEW" ? "default" : "outline"}
                    onClick={() => setCustomerMode("NEW")}
                  >
                    <UserPlus className="mr-1.5 h-4 w-4" />
                    New Offline Customer
                  </Button>
                  <Button
                    type="button"
                    size="sm"
                    variant={customerMode === "EXISTING" ? "default" : "outline"}
                    onClick={() => setCustomerMode("EXISTING")}
                  >
                    <Users className="mr-1.5 h-4 w-4" />
                    Existing Customer
                  </Button>
                </div>
              </div>
            </CardHeader>
            <CardContent className="space-y-4">
              {customerMode === "EXISTING" ? (
                <div className="space-y-1.5">
                  <Label htmlFor="offlineExistingCustomer">Select Customer *</Label>
                  <select
                    id="offlineExistingCustomer"
                    value={selectedCustomerId}
                    onChange={(e) => setSelectedCustomerId(e.target.value)}
                    className="h-10 w-full rounded-md border border-[#E2E8F0] bg-white px-3 text-base sm:text-sm"
                  >
                    <option value="">
                      {customersQuery.isLoading ? "Loading customers..." : "Choose a customer..."}
                    </option>
                    {(customersQuery.data?.items ?? []).map((c) => (
                      <option key={c.id} value={c.id}>
                        {c.fullName} — {c.phone} ({c.customerCode})
                      </option>
                    ))}
                  </select>
                  {customersQuery.isError && (
                    <p className="text-xs text-[#DC2626]">
                      Unable to load customers. Sign in via Staff Sign In or add a new offline customer above.
                    </p>
                  )}
                </div>
              ) : (
                <>
                  <div className="flex flex-wrap items-center gap-2">
                    <span className="text-xs font-medium text-[#64748B]">Customer Type:</span>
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
                      Business / Contractor
                    </Button>
                  </div>

                  <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3">
                    <div className="space-y-1.5">
                      <Label htmlFor="offlineCustName">Customer Name *</Label>
                      <Input
                        id="offlineCustName"
                        value={fullName}
                        onChange={(e) => setFullName(e.target.value)}
                        placeholder="e.g. Karthik Sundaram"
                        required
                      />
                    </div>
                    <div className="space-y-1.5">
                      <Label htmlFor="offlineCustPhone">Mobile Number *</Label>
                      <Input
                        id="offlineCustPhone"
                        value={phone}
                        onChange={(e) => setPhone(e.target.value)}
                        placeholder="10-digit mobile number"
                        required
                      />
                    </div>
                    <div className="space-y-1.5">
                      <Label htmlFor="offlineCustEmail">Email (optional)</Label>
                      <Input
                        id="offlineCustEmail"
                        type="email"
                        value={email}
                        onChange={(e) => setEmail(e.target.value)}
                        placeholder="customer@example.com"
                      />
                    </div>

                    {customerType === "BUSINESS" && (
                      <>
                        <div className="space-y-1.5">
                          <Label htmlFor="offlineBusinessName">Business / Firm Name</Label>
                          <Input
                            id="offlineBusinessName"
                            value={businessName}
                            onChange={(e) => setBusinessName(e.target.value)}
                            placeholder="e.g. Sri Murugan Builders"
                          />
                        </div>
                        <div className="space-y-1.5">
                          <Label htmlFor="offlineGst">GSTIN (optional)</Label>
                          <Input
                            id="offlineGst"
                            value={gstNumber}
                            onChange={(e) => setGstNumber(e.target.value)}
                            placeholder="33ABCDE1234F1Z5"
                          />
                        </div>
                      </>
                    )}
                  </div>

                  <div className="space-y-3 rounded-lg border border-[#E2E8F0] bg-[#F8FAFC] p-4">
                    <div className="flex items-center gap-1.5 text-xs font-semibold uppercase tracking-wide text-[#475569]">
                      <MapPin className="h-3.5 w-3.5 text-[#F97316]" />
                      Site Address (optional)
                    </div>
                    <div className="grid grid-cols-1 gap-3 sm:grid-cols-2 lg:grid-cols-4">
                      <div className="space-y-1 sm:col-span-2">
                        <Label htmlFor="offlineAddrLine">Address Line</Label>
                        <Input
                          id="offlineAddrLine"
                          value={addressLine1}
                          onChange={(e) => setAddressLine1(e.target.value)}
                          placeholder="Door No., Street, Landmark"
                        />
                      </div>
                      <div className="space-y-1">
                        <Label htmlFor="offlineCity">City</Label>
                        <Input
                          id="offlineCity"
                          value={city}
                          onChange={(e) => setCity(e.target.value)}
                        />
                      </div>
                      <div className="space-y-1">
                        <Label htmlFor="offlinePin">Postal Code</Label>
                        <Input
                          id="offlinePin"
                          value={postalCode}
                          onChange={(e) => setPostalCode(e.target.value)}
                          placeholder="638011"
                        />
                      </div>
                    </div>
                  </div>
                </>
              )}
            </CardContent>
          </Card>

          {/* Section 2: Project Specifications & Schedule */}
          <Card className="border-[#E2E8F0]">
            <CardHeader>
              <CardTitle className="text-base">2. Project Details &amp; Schedule</CardTitle>
              <CardDescription>
                Enter the fabrication scope, site contact, timeline, and status.
              </CardDescription>
            </CardHeader>
            <CardContent className="space-y-4">
              <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3">
                <div className="space-y-1.5 sm:col-span-2">
                  <Label htmlFor="offlineProjectName">Project Name *</Label>
                  <Input
                    id="offlineProjectName"
                    value={projectName}
                    onChange={(e) => setProjectName(e.target.value)}
                    placeholder="e.g. Perundurai Villa Compound Gate & Staircase"
                    required
                  />
                </div>

                <div className="space-y-1.5">
                  <Label htmlFor="offlineSource">How Project Was Received</Label>
                  <select
                    id="offlineSource"
                    value={source}
                    onChange={(e) => setSource(e.target.value)}
                    className="h-9 w-full rounded-md border border-[#E2E8F0] bg-white px-3 text-base sm:text-sm"
                  >
                    {OFFLINE_SOURCES.map((opt) => (
                      <option key={opt} value={opt}>
                        {opt}
                      </option>
                    ))}
                  </select>
                </div>

                <div className="space-y-1.5">
                  <Label htmlFor="offlineProjectType">Project Category / Type</Label>
                  <select
                    id="offlineProjectType"
                    value={projectTypePreset}
                    onChange={(e) => setProjectTypePreset(e.target.value)}
                    className="h-9 w-full rounded-md border border-[#E2E8F0] bg-white px-3 text-base sm:text-sm"
                  >
                    {PROJECT_TYPE_PRESETS.map((opt) => (
                      <option key={opt} value={opt}>
                        {opt}
                      </option>
                    ))}
                  </select>
                </div>

                {projectTypePreset === "Custom Fabrication" && (
                  <div className="space-y-1.5">
                    <Label htmlFor="offlineCustomType">Custom Type Label</Label>
                    <Input
                      id="offlineCustomType"
                      value={customProjectType}
                      onChange={(e) => setCustomProjectType(e.target.value)}
                      placeholder="e.g. Industrial Mezzanine Floor"
                    />
                  </div>
                )}

                <div className="space-y-1.5">
                  <Label htmlFor="offlineStatus">Project Status</Label>
                  <select
                    id="offlineStatus"
                    value={status}
                    onChange={(e) => setStatus(e.target.value as ProjectSummary["status"])}
                    className="h-9 w-full rounded-md border border-[#E2E8F0] bg-white px-3 text-base sm:text-sm"
                  >
                    {PROJECT_STATUSES.map((opt) => (
                      <option key={opt.value} value={opt.value}>
                        {opt.label}
                      </option>
                    ))}
                  </select>
                </div>

                <div className="space-y-1.5">
                  <Label htmlFor="offlineSiteEngineer">Site Engineer / Supervisor</Label>
                  <Input
                    id="offlineSiteEngineer"
                    value={siteEngineer}
                    onChange={(e) => setSiteEngineer(e.target.value)}
                    placeholder="Optional contact person at site"
                  />
                </div>

                <div className="space-y-1.5">
                  <Label htmlFor="offlineSitePhone">Site Contact Phone</Label>
                  <Input
                    id="offlineSitePhone"
                    value={sitePhone}
                    onChange={(e) => setSitePhone(e.target.value)}
                    placeholder="10-digit phone (optional)"
                  />
                </div>

                <div className="space-y-1.5">
                  <Label htmlFor="offlineStart">Start Date</Label>
                  <Input
                    id="offlineStart"
                    type="date"
                    value={expectedStart}
                    onChange={(e) => setExpectedStart(e.target.value)}
                  />
                </div>

                <div className="space-y-1.5">
                  <Label htmlFor="offlineEnd">Expected Completion Date</Label>
                  <Input
                    id="offlineEnd"
                    type="date"
                    value={expectedEnd}
                    onChange={(e) => setExpectedEnd(e.target.value)}
                  />
                </div>
              </div>

              <div className="space-y-1.5">
                <Label htmlFor="offlineNotes">Scope, Measurements &amp; Offline Notes</Label>
                <Textarea
                  id="offlineNotes"
                  rows={4}
                  value={notes}
                  onChange={(e) => setNotes(e.target.value)}
                  placeholder="Record agreed dimensions, steel grade (MS / SS 304), finish, quoted amount, advance received, or special delivery notes..."
                />
              </div>

              <div className="flex flex-col gap-2.5 pt-2 sm:flex-row sm:items-center">
                <Button type="submit" disabled={submitting} className="w-full sm:w-auto">
                  {submitting ? (
                    <Loader2 className="mr-1.5 h-4 w-4 animate-spin" />
                  ) : (
                    <FolderPlus className="mr-1.5 h-4 w-4" />
                  )}
                  {submitting ? "Saving Offline Project..." : "Save Offline Project"}
                </Button>
                <Button type="button" variant="outline" asChild className="w-full sm:w-auto">
                  <Link to="/projects-admin">Cancel</Link>
                </Button>
              </div>
            </CardContent>
          </Card>
        </form>
      )}
    </div>
  );
}
