import { useState } from "react";
import { Link } from "react-router-dom";
import { ArrowRight, BookOpen, Images, X } from "lucide-react";
import { Badge } from "@shared/components/ui/badge";
import { Button } from "@shared/components/ui/button";
import { Card, CardContent } from "@shared/components/ui/card";
import { COMPANY_PROFILE, type GalleryProjectItem } from "@/data/companyProfile";

const CATEGORIES: Array<"ALL" | GalleryProjectItem["category"]> = [
  "ALL",
  "Helical Staircases",
  "Compound Gates",
  "Grill Works",
  "Truss Works",
  "Custom Fabrication",
];

export function GalleryPage() {
  const [selectedCategory, setSelectedCategory] =
    useState<"ALL" | GalleryProjectItem["category"]>("ALL");
  const [activeImage, setActiveImage] = useState<{
    src: string;
    title: string;
    caption: string;
  } | null>(null);

  const items = COMPANY_PROFILE.galleryItems;
  const filtered =
    selectedCategory === "ALL"
      ? items
      : items.filter((item) => item.category === selectedCategory);

  return (
    <div className="mx-auto max-w-6xl space-y-10 px-4 py-6 sm:px-6 sm:py-10 lg:px-8">
      {/* Header */}
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div className="max-w-2xl space-y-2">
          <Badge variant="default">
            <Images className="mr-1.5 h-3.5 w-3.5" />
            Our Projects Gallery
          </Badge>
          <h1 className="font-display text-2xl font-extrabold tracking-tight text-[#0F172A] sm:text-3xl">
            Fabrication Portfolio &amp; Project Showcase
          </h1>
          <p className="text-sm text-[#64748B]">
            Explore completed grill works, helical staircases, compound gates, roofing truss
            structures, and custom iron &amp; steel fabrication crafted by{" "}
            {COMPANY_PROFILE.name} — {COMPANY_PROFILE.designSlogan}.
          </p>
        </div>
        <div className="flex w-full flex-col gap-2.5 sm:w-auto sm:flex-row">
          <Button variant="outline" className="w-full sm:w-auto" asChild>
            <Link to="/products">Browse Catalog</Link>
          </Button>
          <Button className="w-full sm:w-auto" asChild>
            <Link to="/ai-quotation">
              Request Similar Design
              <ArrowRight className="h-4 w-4" />
            </Link>
          </Button>
        </div>
      </div>

      {/* Category Filter */}
      <div className="flex flex-wrap gap-2">
        {CATEGORIES.map((category) => (
          <Button
            key={category}
            size="sm"
            variant={selectedCategory === category ? "default" : "outline"}
            onClick={() => setSelectedCategory(category)}
          >
            {category === "ALL" ? `All Works (${items.length})` : category}
          </Button>
        ))}
      </div>

      {/* Gallery Grid */}
      <div className="grid grid-cols-1 gap-5 sm:grid-cols-2 lg:grid-cols-3">
        {filtered.map((item) => (
          <Card
            key={item.id}
            className="group cursor-pointer overflow-hidden border-slate-200 bg-white transition-all duration-300 hover:-translate-y-0.5 hover:shadow-elevated"
            onClick={() =>
              setActiveImage({
                src: item.image,
                title: item.title,
                caption: `${item.category} — ${item.description}`,
              })
            }
          >
            <div className="relative h-56 w-full overflow-hidden bg-slate-100">
              <img
                src={item.image}
                alt={item.title}
                loading="lazy"
                className="h-full w-full object-cover transition-transform duration-500 group-hover:scale-105"
              />
              <div
                className="pointer-events-none absolute inset-0 bg-gradient-to-t from-black/60 via-transparent to-transparent"
                aria-hidden="true"
              />
              <Badge className="absolute left-3 top-3 border border-white/25 bg-[#171717]/80 text-white backdrop-blur-sm">
                {item.category}
              </Badge>
              <span className="absolute bottom-2.5 right-3 rounded-full bg-white/90 px-2.5 py-0.5 text-[10px] font-semibold text-[#171717]">
                {item.source}
              </span>
            </div>
            <CardContent className="space-y-1.5 p-4">
              <h2 className="font-display text-base font-bold text-[#171717]">
                {item.title}
              </h2>
              <p className="text-xs leading-relaxed text-[#475569]">
                {item.description}
              </p>
            </CardContent>
          </Card>
        ))}
      </div>

      {/* Company Brochure Spread Preview */}
      <section className="space-y-4 border-t border-slate-200 pt-8">
        <div className="flex flex-wrap items-end justify-between gap-3">
          <div className="space-y-1">
            <p className="inline-flex items-center gap-1.5 text-xs font-bold uppercase tracking-wider text-[#F97316]">
              <BookOpen className="h-3.5 w-3.5" />
              Company Brochure
            </p>
            <h2 className="font-display text-xl font-bold text-[#0F172A] sm:text-2xl">
              {COMPANY_PROFILE.name} — Official Profile &amp; Showcase
            </h2>
          </div>
          <Button variant="outline" size="sm" asChild>
            <Link to="/contact">Contact Workshop</Link>
          </Button>
        </div>

        <div className="grid grid-cols-1 gap-5 md:grid-cols-2">
          <Card
            className="cursor-pointer overflow-hidden border-slate-200 transition hover:shadow-elevated"
            onClick={() =>
              setActiveImage({
                src: COMPANY_PROFILE.contact.brochureCoversImage,
                title: "Brochure — Proprietor Message & Front Cover",
                caption: `${COMPANY_PROFILE.name} • ${COMPANY_PROFILE.brochureTagline}`,
              })
            }
          >
            <img
              src={COMPANY_PROFILE.contact.brochureCoversImage}
              alt="Sree Selvan Industries brochure front and back covers"
              className="aspect-[16/11] w-full object-cover"
              loading="lazy"
            />
            <CardContent className="p-3.5 text-xs font-semibold text-[#1E293B]">
              Front &amp; Back Cover — Proprietor Message &amp; Contact Details
            </CardContent>
          </Card>

          <Card
            className="cursor-pointer overflow-hidden border-slate-200 transition hover:shadow-elevated"
            onClick={() =>
              setActiveImage({
                src: COMPANY_PROFILE.contact.brochureInsideImage,
                title: "Brochure — About Us, Services, Mission & Gallery",
                caption: `${COMPANY_PROFILE.designSlogan} • ${COMPANY_PROFILE.experienceYears} Years`,
              })
            }
          >
            <img
              src={COMPANY_PROFILE.contact.brochureInsideImage}
              alt="Sree Selvan Industries brochure inside spread with services and mission"
              className="aspect-[16/11] w-full object-cover"
              loading="lazy"
            />
            <CardContent className="p-3.5 text-xs font-semibold text-[#1E293B]">
              Inside Spread — About Us, Our Services, Why Choose Us &amp; Our Mission
            </CardContent>
          </Card>
        </div>
      </section>

      {/* Lightbox Modal */}
      {activeImage && (
        <div
          role="dialog"
          aria-modal="true"
          aria-label={activeImage.title}
          className="fixed inset-0 z-50 flex items-center justify-center bg-black/80 p-4 backdrop-blur-sm"
          onClick={() => setActiveImage(null)}
        >
          <div
            className="relative max-h-[90vh] w-full max-w-4xl overflow-hidden rounded-2xl bg-white shadow-2xl"
            onClick={(e) => e.stopPropagation()}
          >
            <button
              type="button"
              onClick={() => setActiveImage(null)}
              aria-label="Close preview"
              className="absolute right-3 top-3 z-10 inline-flex h-9 w-9 items-center justify-center rounded-full bg-black/70 text-white transition hover:bg-black"
            >
              <X className="h-4 w-4" />
            </button>
            <img
              src={activeImage.src}
              alt={activeImage.title}
              className="max-h-[75vh] w-full bg-slate-950 object-contain"
            />
            <div className="space-y-1 p-4">
              <h3 className="font-display text-base font-bold text-[#171717]">
                {activeImage.title}
              </h3>
              <p className="text-xs text-[#475569]">{activeImage.caption}</p>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
