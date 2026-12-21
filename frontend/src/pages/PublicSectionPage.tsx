import { zodResolver } from "@hookform/resolvers/zod";
import { useState } from "react";
import { useForm } from "react-hook-form";
import { Link } from "react-router-dom";
import { CheckCircle2, Lock, Wrench } from "lucide-react";
import { SampleDataBanner } from "@/components/common/SampleDataBanner";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from "@/components/ui/card";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Textarea } from "@/components/ui/textarea";
import {
  guestEnquirySchema,
  loginSchema,
  type GuestEnquiryFormValues,
  type LoginFormValues,
} from "@/schemas/foundationSchemas";

export function PublicSectionPage({
  title,
  description,
  phase = "Phase 2–4",
  showEnquiryPreview = false,
}: {
  title: string;
  description: string;
  phase?: string;
  showEnquiryPreview?: boolean;
}) {
  const [validatedDraft, setValidatedDraft] =
    useState<GuestEnquiryFormValues | null>(null);

  const form = useForm<GuestEnquiryFormValues>({
    resolver: zodResolver(guestEnquirySchema),
    defaultValues: {
      fullName: "",
      phone: "",
      productCategory: "Steel Gates",
      widthFt: 10,
      heightFt: 7,
      quantity: 1,
      deliveryAddress: "",
      notes: "",
    },
  });

  return (
    <div className="mx-auto max-w-5xl space-y-8 px-4 py-12 sm:px-6 lg:px-8">
      <div className="space-y-3">
        <Badge variant="default">Sree Selvan Industries &middot; {phase}</Badge>
        <h1 className="font-display text-3xl font-extrabold text-[#171717]">
          {title}
        </h1>
        <p className="text-base text-[#475569]">{description}</p>
      </div>

      <SampleDataBanner />

      {showEnquiryPreview ? (
        <Card>
          <CardHeader>
            <CardTitle className="flex items-center gap-2">
              <Wrench className="h-5 w-5 text-[#F97316]" />
              Fabrication Specification Form (Zod Schema Verification)
            </CardTitle>
            <CardDescription>
              Demonstrates Phase 1 React Hook Form + Zod client validation.
              Database submission endpoints go live in Phase 2 &amp; Phase 4.
            </CardDescription>
          </CardHeader>
          <CardContent>
            <form
              onSubmit={form.handleSubmit((values) => setValidatedDraft(values))}
              className="grid grid-cols-1 gap-4 sm:grid-cols-2"
            >
              <div className="space-y-1.5">
                <Label htmlFor="fullName">Customer Name</Label>
                <Input id="fullName" {...form.register("fullName")} />
                {form.formState.errors.fullName && (
                  <p className="text-xs text-[#DC2626]">
                    {form.formState.errors.fullName.message}
                  </p>
                )}
              </div>

              <div className="space-y-1.5">
                <Label htmlFor="phone">Mobile Number</Label>
                <Input id="phone" {...form.register("phone")} />
                {form.formState.errors.phone && (
                  <p className="text-xs text-[#DC2626]">
                    {form.formState.errors.phone.message}
                  </p>
                )}
              </div>

              <div className="space-y-1.5">
                <Label htmlFor="widthFt">Width (feet)</Label>
                <Input
                  id="widthFt"
                  type="number"
                  step="0.1"
                  {...form.register("widthFt")}
                />
                {form.formState.errors.widthFt && (
                  <p className="text-xs text-[#DC2626]">
                    {form.formState.errors.widthFt.message}
                  </p>
                )}
              </div>

              <div className="space-y-1.5">
                <Label htmlFor="heightFt">Height (feet)</Label>
                <Input
                  id="heightFt"
                  type="number"
                  step="0.1"
                  {...form.register("heightFt")}
                />
                {form.formState.errors.heightFt && (
                  <p className="text-xs text-[#DC2626]">
                    {form.formState.errors.heightFt.message}
                  </p>
                )}
              </div>

              <div className="space-y-1.5 sm:col-span-2">
                <Label htmlFor="deliveryAddress">Delivery Location</Label>
                <Input
                  id="deliveryAddress"
                  placeholder="Erode, Tamil Nadu"
                  {...form.register("deliveryAddress")}
                />
                {form.formState.errors.deliveryAddress && (
                  <p className="text-xs text-[#DC2626]">
                    {form.formState.errors.deliveryAddress.message}
                  </p>
                )}
              </div>

              <div className="space-y-1.5 sm:col-span-2">
                <Label htmlFor="notes">Additional Fabrication Notes</Label>
                <Textarea id="notes" {...form.register("notes")} />
              </div>

              <div className="sm:col-span-2 flex items-center justify-between pt-2">
                <span className="text-xs text-[#475569]">
                  Final rates and weights are always calculated by backend
                  services.
                </span>
                <Button type="submit">Validate Specifications</Button>
              </div>
            </form>

            {validatedDraft && (
              <div className="mt-5 flex items-start gap-2.5 rounded-lg border border-green-200 bg-green-50 p-4 text-sm text-green-900">
                <CheckCircle2 className="mt-0.5 h-5 w-5 shrink-0 text-[#16A34A]" />
                <div>
                  Specification validated for{" "}
                  <strong>{validatedDraft.fullName}</strong> (
                  {validatedDraft.widthFt}ft &times; {validatedDraft.heightFt}
                  ft). Ready for Phase 2/4 backend API submission.
                </div>
              </div>
            )}
          </CardContent>
        </Card>
      ) : (
        <Card>
          <CardHeader>
            <CardTitle>Module Scheduled for {phase}</CardTitle>
            <CardDescription>
              The database tables and Flyway schema for this module are already
              provisioned in Phase 1. Business APIs and interactive UI will be
              activated sequentially.
            </CardDescription>
          </CardHeader>
          <CardContent className="flex flex-wrap gap-3">
            <Button asChild>
              <Link to="/dashboard">View Live System Dashboard</Link>
            </Button>
            <Button variant="outline" asChild>
              <Link to="/">Back to Home</Link>
            </Button>
          </CardContent>
        </Card>
      )}
    </div>
  );
}

export function AuthPage({ mode }: { mode: "login" | "register" }) {
  const [validated, setValidated] = useState(false);
  const form = useForm<LoginFormValues>({
    resolver: zodResolver(loginSchema),
    defaultValues: { identifier: "", password: "" },
  });

  return (
    <div className="mx-auto flex max-w-md flex-col justify-center px-4 py-16 sm:px-6">
      <Card className="shadow-elevated">
        <CardHeader>
          <div className="mb-2 flex h-10 w-10 items-center justify-center rounded-lg bg-[#1E293B] text-[#F97316]">
            <Lock className="h-5 w-5" />
          </div>
          <CardTitle>
            {mode === "login"
              ? "Sign In to Sree Selvan Industries"
              : "Customer Registration"}
          </CardTitle>
          <CardDescription>
            JWT authentication &amp; RBAC endpoints will activate in Phase 2.
          </CardDescription>
        </CardHeader>
        <CardContent>
          <form
            onSubmit={form.handleSubmit(() => setValidated(true))}
            className="space-y-4"
          >
            <div className="space-y-1.5">
              <Label htmlFor="identifier">Email or Mobile Number</Label>
              <Input
                id="identifier"
                placeholder="name@example.com or 98XXXXXXXX"
                {...form.register("identifier")}
              />
              {form.formState.errors.identifier && (
                <p className="text-xs text-[#DC2626]">
                  {form.formState.errors.identifier.message}
                </p>
              )}
            </div>

            <div className="space-y-1.5">
              <Label htmlFor="password">Password</Label>
              <Input
                id="password"
                type="password"
                {...form.register("password")}
              />
              {form.formState.errors.password && (
                <p className="text-xs text-[#DC2626]">
                  {form.formState.errors.password.message}
                </p>
              )}
            </div>

            <Button type="submit" className="w-full">
              {mode === "login" ? "Validate Login Form" : "Validate Registration"}
            </Button>

            {validated && (
              <p className="rounded-md border border-amber-200 bg-amber-50 p-3 text-xs text-amber-900">
                Form validation passed. Live JWT login (`POST /api/v1/auth/login`)
                is scheduled for Phase 2.
              </p>
            )}
          </form>
        </CardContent>
      </Card>
    </div>
  );
}
