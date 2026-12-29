import { useState } from "react";
import { Link } from "react-router-dom";
import {
  ArrowRight,
  Award,
  CheckCircle2,
  ExternalLink,
  Facebook,
  Instagram,
  Loader2,
  Mail,
  MapPin,
  MessageCircle,
  Phone,
  QrCode,
  Quote,
  Send,
  ShieldCheck,
  Youtube,
} from "lucide-react";
import { phase4Api } from "@shared/api/phase4Api";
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
import { useAuth } from "@shared/contexts/AuthContext";
import { COMPANY_PROFILE } from "@/data/companyProfile";

const SOCIAL_ICON_MAP = {
  WhatsApp: MessageCircle,
  Facebook,
  Instagram,
  YouTube: Youtube,
} as const;

export function ContactPage() {
  const { user } = useAuth();
  const { contact, proprietor, signatureServices, whyChooseUs } = COMPANY_PROFILE;

  const [fullName, setFullName] = useState(user?.fullName ?? "");
  const [phone, setPhone] = useState(user?.phone ?? "");
  const [serviceType, setServiceType] = useState<string>(signatureServices[0].title);
  const [location, setLocation] = useState("Erode");
  const [message, setMessage] = useState("");
  const [fieldErrors, setFieldErrors] = useState<{
    fullName?: string;
    phone?: string;
    message?: string;
  }>({});
  const [submitting, setSubmitting] = useState(false);
  const [submitError, setSubmitError] = useState<string | null>(null);
  const [submittedEnquiryNo, setSubmittedEnquiryNo] = useState<string | null>(null);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setSubmitError(null);

    const errors: { fullName?: string; phone?: string; message?: string } = {};
    if (!user && fullName.trim().length < 2) {
      errors.fullName = "Full name is required";
    }
    if (!user && !/^[0-9+\-\s]{10,15}$/.test(phone.trim())) {
      errors.phone = "Enter a valid 10-digit mobile number";
    }
    if (message.trim().length < 5) {
      errors.message = "Please share a short note about your fabrication need";
    }
    setFieldErrors(errors);
    if (Object.keys(errors).length > 0) return;

    setSubmitting(true);
    try {
      const thread = await phase4Api.startAiEnquiry({
        fullName: user ? undefined : fullName.trim(),
        phone: user ? undefined : phone.trim(),
        productCategoryName: serviceType,
        deliveryLocationText: location.trim() || "Erode",
        message: `Contact Enquiry for ${serviceType} (${location.trim() || "Erode"}): ${message.trim()}`,
      });
      setSubmittedEnquiryNo(thread.enquiry.enquiryNumber);
      setMessage("");
    } catch (err) {
      setSubmitError(
        err instanceof Error
          ? err.message
          : "Could not send your enquiry online right now. Please call us directly at +91 98427 81843 or 98426 81843."
      );
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="space-y-12 pb-16">
      {/* Hero Banner */}
      <section className="relative overflow-hidden bg-[#171717] py-10 text-white sm:py-16">
        <div
          className="pointer-events-none absolute inset-0 opacity-15"
          aria-hidden="true"
          style={{
            backgroundImage:
              "radial-gradient(circle at 1px 1px, #94a3b8 1px, transparent 0)",
            backgroundSize: "24px 24px",
          }}
        />
        <div className="relative z-10 mx-auto max-w-6xl px-4 sm:px-6 lg:px-8">
          <div className="grid grid-cols-1 items-center gap-8 lg:grid-cols-12">
            <div className="space-y-4 lg:col-span-8">
              <div className="flex flex-wrap items-center gap-2.5">
                <Badge variant="dark" className="border-orange-400/50 text-orange-300">
                  {COMPANY_PROFILE.subTagline}
                </Badge>
                <Badge variant="success">
                  {COMPANY_PROFILE.experienceYears} Years of Experience
                </Badge>
              </div>
              <div className="flex items-center gap-4">
                <div className="flex h-14 w-14 shrink-0 items-center justify-center rounded-xl bg-white p-1.5 shadow-md">
                  <img
                    src="/images/ssi-logo.png"
                    alt="Sree Selvan Industries Logo"
                    className="h-full w-full object-contain"
                  />
                </div>
                <div>
                  <h1 className="font-display text-2xl font-extrabold tracking-tight text-white sm:text-4xl">
                    Contact {COMPANY_PROFILE.name}
                  </h1>
                  <p className="mt-1 text-xs font-semibold uppercase tracking-[0.18em] text-orange-300 sm:text-sm">
                    {COMPANY_PROFILE.brochureTagline}
                  </p>
                </div>
              </div>
              <p className="max-w-2xl text-sm leading-relaxed text-slate-300 sm:text-base">
                Reach out to our Erode workshop for grill works, helical staircases, compound gates,
                roofing truss works, and any custom iron or steel structure made to your specifications.
              </p>
              <div className="flex flex-wrap gap-3 pt-1">
                <Button asChild>
                  <a href={`tel:${contact.phones[0].tel}`}>
                    <Phone className="h-4 w-4" />
                    Call {contact.phones[0].display}
                  </a>
                </Button>
                <Button
                  variant="outline"
                  className="border-slate-500 bg-transparent text-white hover:bg-slate-800 hover:text-white"
                  asChild
                >
                  <a
                    href={`https://wa.me/${contact.phones[0].whatsapp}`}
                    target="_blank"
                    rel="noreferrer"
                  >
                    <MessageCircle className="h-4 w-4" />
                    Chat on WhatsApp
                  </a>
                </Button>
              </div>
            </div>

            <div className="lg:col-span-4">
              <div className="rounded-2xl border border-white/15 bg-white/10 p-5 backdrop-blur-md">
                <Quote className="h-6 w-6 text-orange-300" aria-hidden="true" />
                <p className="mt-2 font-display text-lg font-bold leading-snug text-white">
                  &ldquo;{COMPANY_PROFILE.industryQuote}&rdquo;
                </p>
                <p className="mt-3 text-xs font-medium text-slate-300">
                  {COMPANY_PROFILE.designSlogan}
                </p>
              </div>
            </div>
          </div>
        </div>
      </section>

      {/* Primary Contact Details + QR Location Card */}
      <section className="mx-auto max-w-6xl space-y-6 px-4 sm:px-6 lg:px-8">
        <div className="grid grid-cols-1 gap-5 md:grid-cols-2 lg:grid-cols-4">
          {/* Address */}
          <Card className="border-slate-200 bg-white">
            <CardHeader className="pb-3">
              <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-orange-50 text-[#F97316]">
                <MapPin className="h-5 w-5" />
              </div>
              <CardTitle className="mt-3 text-base">Workshop Address</CardTitle>
              <CardDescription>Visit us directly in Erode</CardDescription>
            </CardHeader>
            <CardContent className="space-y-3 text-sm text-[#334155]">
              <p className="font-semibold text-[#0F172A]">{contact.streetAddress}</p>
              <p className="text-xs text-[#64748B]">{contact.cityRegion}</p>
              <a
                href={contact.mapsSearchUrl}
                target="_blank"
                rel="noreferrer"
                className="inline-flex items-center gap-1 text-xs font-semibold text-[#2563EB] hover:underline"
              >
                Open in Google Maps
                <ExternalLink className="h-3.5 w-3.5" />
              </a>
            </CardContent>
          </Card>

          {/* Phone */}
          <Card className="border-slate-200 bg-white">
            <CardHeader className="pb-3">
              <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-orange-50 text-[#F97316]">
                <Phone className="h-5 w-5" />
              </div>
              <CardTitle className="mt-3 text-base">Phone Numbers</CardTitle>
              <CardDescription>Speak directly with our team</CardDescription>
            </CardHeader>
            <CardContent className="space-y-2 text-sm">
              {contact.phones.map((ph) => (
                <a
                  key={ph.display}
                  href={`tel:${ph.tel}`}
                  className="block font-semibold text-[#0F172A] transition hover:text-[#F97316]"
                >
                  {ph.display}
                </a>
              ))}
              <p className="pt-1 text-xs text-[#64748B]">
                Serving {contact.serviceAreas}
              </p>
            </CardContent>
          </Card>

          {/* Email */}
          <Card className="border-slate-200 bg-white">
            <CardHeader className="pb-3">
              <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-orange-50 text-[#F97316]">
                <Mail className="h-5 w-5" />
              </div>
              <CardTitle className="mt-3 text-base">Email Us</CardTitle>
              <CardDescription>Send drawings, specs &amp; RFQs</CardDescription>
            </CardHeader>
            <CardContent className="space-y-3 text-sm">
              <a
                href={`mailto:${contact.email}`}
                className="block break-all font-semibold text-[#0F172A] transition hover:text-[#F97316]"
              >
                {contact.email}
              </a>
              <p className="text-xs text-[#64748B]">
                Share CAD layouts, gate dimensions, or staircase plans for a tailored estimate.
              </p>
            </CardContent>
          </Card>

          {/* Location QR Code */}
          <Card className="border-slate-200 bg-white">
            <CardContent className="flex h-full flex-col items-center justify-center gap-2.5 p-5 text-center">
              <div className="overflow-hidden rounded-xl border border-slate-200 bg-white p-2 shadow-sm">
                <img
                  src={contact.locationQrImage}
                  alt="Scan QR code for Sree Selvan Industries workshop location"
                  className="h-28 w-28 object-contain"
                />
              </div>
              <p className="inline-flex items-center gap-1.5 text-xs font-bold uppercase tracking-wider text-[#1E3A8A]">
                <QrCode className="h-3.5 w-3.5" />
                Scan for Location
              </p>
              <p className="text-[11px] text-[#64748B]">
                324, Nasiyanur Road, Narayana Valasu, Erode-11
              </p>
            </CardContent>
          </Card>
        </div>

        {/* Social Media Strip matching brochure footer */}
        <Card className="border-slate-200 bg-gradient-to-r from-[#F8FAFC] via-white to-[#F8FAFC]">
          <CardContent className="flex flex-col items-start justify-between gap-4 py-5 sm:flex-row sm:items-center">
            <div className="space-y-1">
              <p className="text-xs font-bold uppercase tracking-wider text-[#64748B]">
                Follow Us On
              </p>
              <p className="font-display text-lg font-extrabold text-[#171717]">
                {contact.socialHandle}
              </p>
            </div>
            <div className="flex flex-wrap gap-2.5">
              {contact.socialChannels.map((channel) => {
                const Icon =
                  SOCIAL_ICON_MAP[channel.name as keyof typeof SOCIAL_ICON_MAP] ??
                  ExternalLink;
                return (
                  <a
                    key={channel.name}
                    href={channel.href}
                    target="_blank"
                    rel="noreferrer"
                    className="inline-flex items-center gap-2 rounded-full border border-slate-200 bg-white px-4 py-2 text-xs font-semibold text-[#1E293B] shadow-sm transition hover:border-[#F97316] hover:bg-orange-50 hover:text-[#F97316]"
                  >
                    <Icon className="h-4 w-4" />
                    <span>{channel.name}</span>
                  </a>
                );
              })}
            </div>
          </CardContent>
        </Card>
      </section>

      {/* Enquiry Form + Proprietor Card */}
      <section className="mx-auto max-w-6xl px-4 sm:px-6 lg:px-8">
        <div className="grid grid-cols-1 gap-6 lg:grid-cols-12">
          {/* Contact / Enquiry Form */}
          <Card className="border-slate-200 bg-white lg:col-span-7">
            <CardHeader>
              <CardTitle className="flex items-center gap-2 text-xl">
                <Send className="h-5 w-5 text-[#F97316]" />
                Send an Enquiry or Request a Callback
              </CardTitle>
              <CardDescription>
                Tell us about your project and our team will get back to you with guidance and
                transparent pricing.
              </CardDescription>
            </CardHeader>
            <CardContent>
              {submittedEnquiryNo ? (
                <div className="space-y-4 rounded-xl border border-emerald-200 bg-emerald-50 p-5 text-emerald-950">
                  <div className="flex items-center gap-2 text-base font-bold">
                    <CheckCircle2 className="h-5 w-5 text-[#16A34A]" />
                    Enquiry Received — {submittedEnquiryNo}
                  </div>
                  <p className="text-sm text-emerald-900">
                    Thank you for contacting {COMPANY_PROFILE.name}. Our team will review your
                    message and reach out shortly. For urgent requests, call{" "}
                    <a href={`tel:${contact.phones[0].tel}`} className="font-semibold underline">
                      {contact.phones[0].display}
                    </a>{" "}
                    or{" "}
                    <a href={`tel:${contact.phones[1].tel}`} className="font-semibold underline">
                      {contact.phones[1].display}
                    </a>
                    .
                  </p>
                  <div className="flex flex-wrap gap-2.5">
                    <Button variant="outline" onClick={() => setSubmittedEnquiryNo(null)}>
                      Send Another Message
                    </Button>
                    <Button asChild>
                      <Link to="/ai-quotation">Open Instant Quote Assistant</Link>
                    </Button>
                  </div>
                </div>
              ) : (
                <form onSubmit={handleSubmit} noValidate className="space-y-4">
                  {submitError && (
                    <p
                      role="alert"
                      className="rounded-md border border-[#FECACA] bg-[#FEF2F2] p-3 text-xs text-[#B91C1C]"
                    >
                      {submitError}
                    </p>
                  )}

                  {!user && (
                    <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
                      <div className="space-y-1.5">
                        <Label htmlFor="contactName">Your Name</Label>
                        <Input
                          id="contactName"
                          value={fullName}
                          onChange={(e) => setFullName(e.target.value)}
                          placeholder="e.g. Ramesh Kumar"
                        />
                        {fieldErrors.fullName && (
                          <p className="text-xs text-[#DC2626]">{fieldErrors.fullName}</p>
                        )}
                      </div>
                      <div className="space-y-1.5">
                        <Label htmlFor="contactPhone">Mobile Number</Label>
                        <Input
                          id="contactPhone"
                          value={phone}
                          onChange={(e) => setPhone(e.target.value)}
                          placeholder="10-digit mobile number"
                        />
                        {fieldErrors.phone && (
                          <p className="text-xs text-[#DC2626]">{fieldErrors.phone}</p>
                        )}
                      </div>
                    </div>
                  )}

                  <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
                    <div className="space-y-1.5">
                      <Label htmlFor="contactService">Service Needed</Label>
                      <select
                        id="contactService"
                        value={serviceType}
                        onChange={(e) => setServiceType(e.target.value)}
                        className="h-9 w-full rounded-md border border-[#E2E8F0] bg-white px-3 text-base sm:text-sm"
                      >
                        {signatureServices.map((svc) => (
                          <option key={svc.id} value={svc.title}>
                            {svc.title}
                          </option>
                        ))}
                      </select>
                    </div>
                    <div className="space-y-1.5">
                      <Label htmlFor="contactLocation">Site City / Area</Label>
                      <Input
                        id="contactLocation"
                        value={location}
                        onChange={(e) => setLocation(e.target.value)}
                        placeholder="e.g. Erode, Perundurai, Bhavani"
                      />
                    </div>
                  </div>

                  <div className="space-y-1.5">
                    <Label htmlFor="contactMessage">Project Details / Message</Label>
                    <Textarea
                      id="contactMessage"
                      rows={4}
                      value={message}
                      onChange={(e) => setMessage(e.target.value)}
                      placeholder="Describe dimensions, preferred finish (primer/powder coating/SS), site timeline, or any questions..."
                    />
                    {fieldErrors.message && (
                      <p className="text-xs text-[#DC2626]">{fieldErrors.message}</p>
                    )}
                  </div>

                  <div className="flex flex-col gap-2.5 pt-1 sm:flex-row sm:items-center sm:justify-between">
                    <span className="text-xs text-[#64748B]">
                      Or email directly at{" "}
                      <a
                        href={`mailto:${contact.email}`}
                        className="font-medium text-[#2563EB] hover:underline"
                      >
                        {contact.email}
                      </a>
                    </span>
                    <Button type="submit" disabled={submitting} className="w-full sm:w-auto">
                      {submitting ? (
                        <Loader2 className="h-4 w-4 animate-spin" />
                      ) : (
                        <Send className="h-4 w-4" />
                      )}
                      {submitting ? "Sending..." : "Send Enquiry"}
                    </Button>
                  </div>
                </form>
              )}
            </CardContent>
          </Card>

          {/* Proprietor Spotlight Card */}
          <div className="space-y-5 lg:col-span-5">
            <Card className="overflow-hidden border-[#E2E8F0] bg-white">
              <CardHeader className="pb-4">
                <div className="flex items-center gap-4">
                  <div className="h-20 w-20 shrink-0 overflow-hidden rounded-2xl border-2 border-slate-200 bg-white shadow-sm">
                    <img
                      src={proprietor.portrait}
                      alt={proprietor.name}
                      className="h-full w-full object-cover object-top"
                    />
                  </div>
                  <div className="min-w-0 space-y-1">
                    <Badge variant="default">
                      Proprietor
                    </Badge>
                    <h2 className="font-display text-lg font-extrabold tracking-tight text-[#0F172A]">
                      {proprietor.name}
                    </h2>
                    <p className="text-xs text-[#64748B]">
                      {COMPANY_PROFILE.experienceYears} years hands-on fabrication leadership
                    </p>
                  </div>
                </div>
              </CardHeader>
              <CardContent className="space-y-4">
                <ul className="space-y-1.5 border-t border-[#E2E8F0] pt-3 text-xs text-[#475569]">
                  {proprietor.roles.map((role) => (
                    <li key={role.organization} className="flex items-start gap-2">
                      <Award className="mt-0.5 h-3.5 w-3.5 shrink-0 text-[#F97316]" />
                      <span>
                        <strong className="text-[#0F172A]">{role.title}:</strong> {role.organization}
                      </span>
                    </li>
                  ))}
                </ul>
                <p className="text-xs leading-relaxed text-[#475569]">
                  &ldquo;{proprietor.messageParagraphs[1]}&rdquo;
                </p>
                <Button
                  variant="outline"
                  size="sm"
                  className="w-full"
                  asChild
                >
                  <Link to="/about">
                    Read Full Proprietor Message
                    <ArrowRight className="h-4 w-4" />
                  </Link>
                </Button>
              </CardContent>
            </Card>

            <Card className="border-slate-200 bg-[#F8FAFC]">
              <CardHeader className="pb-2">
                <CardTitle className="flex items-center gap-2 text-base">
                  <ShieldCheck className="h-5 w-5 text-[#16A34A]" />
                  Why Choose Us?
                </CardTitle>
              </CardHeader>
              <CardContent>
                <ul className="space-y-2 text-xs text-[#334155]">
                  {whyChooseUs.map((item) => (
                    <li key={item.title} className="flex items-start gap-2">
                      <CheckCircle2 className="mt-0.5 h-3.5 w-3.5 shrink-0 text-[#F97316]" />
                      <span className="font-medium text-[#0F172A]">{item.title}</span>
                    </li>
                  ))}
                </ul>
              </CardContent>
            </Card>
          </div>
        </div>
      </section>

      {/* Services Quick Strip */}
      <section className="mx-auto max-w-6xl space-y-4 px-4 sm:px-6 lg:px-8">
        <div className="flex flex-wrap items-end justify-between gap-3">
          <div>
            <p className="text-xs font-bold uppercase tracking-wider text-[#F97316]">
              Our Services
            </p>
            <h2 className="font-display text-2xl font-bold text-[#0F172A]">
              All Type of Custom Fabrication
            </h2>
          </div>
          <div className="flex flex-wrap gap-2">
            <Button variant="outline" size="sm" asChild>
              <Link to="/services">Explore All Services</Link>
            </Button>
            <Button variant="outline" size="sm" asChild>
              <Link to="/gallery">View Project Gallery</Link>
            </Button>
          </div>
        </div>
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-5">
          {signatureServices.map((svc) => (
            <Card key={svc.id} className="border-slate-200 bg-white">
              <CardContent className="space-y-1.5 p-4">
                <h3 className="font-display text-sm font-bold text-[#171717]">
                  {svc.title}
                </h3>
                <p className="text-xs leading-relaxed text-[#475569]">
                  {svc.description}
                </p>
                <p className="pt-1 text-[11px] font-semibold text-[#F97316]">
                  {svc.pricingBasis}
                </p>
              </CardContent>
            </Card>
          ))}
        </div>
      </section>
    </div>
  );
}
