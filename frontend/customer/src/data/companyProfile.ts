export interface BrochureServiceItem {
  id: string;
  title: string;
  description: string;
  highlights: string[];
  pricingBasis: string;
  projectSlug?: "grill" | "staircase" | "compound-gate" | "truss-work";
  image: string;
}

export interface GalleryProjectItem {
  id: string;
  title: string;
  category: "Helical Staircases" | "Compound Gates" | "Grill Works" | "Truss Works" | "Custom Fabrication";
  description: string;
  image: string;
  source: "Brochure Showcase" | "Workshop Catalog";
}

export const COMPANY_PROFILE = {
  name: "Sree Selvan Industries",
  shortName: "SSI",
  brochureTagline: "Crafting Iron with Elegance",
  subTagline: "All Type of Custom Fabrication",
  designSlogan: "Strong, Durable and Elegant Designs",
  experienceYears: "25+",
  aboutSummary:
    "Sree Selvan Industries is a trusted name in the field of metal fabrication, proudly serving customers for over 25 years. We specialize in creating elegant, durable, and custom-designed iron structures that combine functionality with aesthetics. From small residential projects to large commercial installations, our work stands for quality, safety, and timeless design.",
  mission:
    "To provide strong, safe, and elegant iron works that stand the test of time while ensuring customer satisfaction and reliable service.",
  industryQuote:
    "We are proud of our significant role in the fabrication industry",
  whyChooseUs: [
    {
      title: "Over 25 years of experience",
      detail:
        "Decades of hands-on fabrication and grill works expertise across Erode and surrounding districts.",
    },
    {
      title: "Quality materials and fine craftsmanship",
      detail:
        "IS-grade Mild Steel (MS) and Stainless Steel (SS 304/316) finished with precision welding and clean seams.",
    },
    {
      title: "On-time delivery and competitive pricing",
      detail:
        "Transparent weight, step, and sq.ft. rate breakdowns with reliable workshop scheduling and GST billing.",
    },
    {
      title: "Custom design options for every customer",
      detail:
        "Tailor-made patterns, dimensions, CNC inlays, and finishes built to match architectural plans.",
    },
    {
      title: "Skilled team and modern tools",
      detail:
        "Experienced fabricators equipped for cutting, bending, MIG/TIG/Arc welding, coating, and site erection.",
    },
  ],
  proprietor: {
    name: "Lion. S. SELVARAJ",
    greetingName: "Mr. S. Selvaraj",
    portrait: "/images/brochure/proprietor-selvaraj.jpg",
    roles: [
      {
        title: "President",
        organization: "Lions Club of Erode Central",
      },
      {
        title: "Vice President",
        organization: "Erode District Steel Fabrication Association",
      },
      {
        title: "Past President",
        organization: "JCI - Erode",
      },
    ],
    messageParagraphs: [
      "I am Mr. S. Selvaraj, the proud proprietor of Sree Selvan Industries, with over 25 years of hands-on experience in the fabrication and grill works sector. My journey began with a vision to combine craftsmanship with structural elegance, and over the decades, I have built a strong reputation in and around Erode for delivering durable, functional, and aesthetically appealing iron works.",
      "My experience spans across a wide range of custom projects including grill works, helical staircases, compound gates, roofing truss works, and more. I believe in maintaining long-term professional relationships by ensuring quality, timeliness, and client satisfaction in every project we undertake.",
      "With a deep understanding of material behavior, structural requirements, and aesthetic needs, I have led Sree Selvan Industries to become a trusted name among homeowners, architects, and civil engineers alike.",
    ],
  },
  contact: {
    streetAddress: "324, Nasiyanur Road, Narayana Valasu, Erode-11.",
    fullAddress:
      "324, Nasiyanur Road, Narayanavalasu, Erode, Tamil Nadu 638011, India.",
    cityRegion: "Erode - 638011, Tamil Nadu, India",
    serviceAreas:
      "Erode, Perundurai, Bhavani, Chithode, Gobichettipalayam, Sathyamangalam, Tiruppur, Coimbatore, and Salem.",
    phones: [
      { display: "+91 98427 81843", tel: "+919842781843", whatsapp: "919842781843" },
      { display: "98426 81843", tel: "+919842681843", whatsapp: "919842681843" },
    ],
    email: "sreeselvanindustriesssi@gmail.com",
    socialHandle: "sreeselvanindustries",
    socialChannels: [
      {
        name: "WhatsApp",
        handle: "+91 98427 81843",
        href: "https://wa.me/919842781843",
      },
      {
        name: "Facebook",
        handle: "@sreeselvanindustries",
        href: "https://www.facebook.com/sreeselvanindustries",
      },
      {
        name: "Instagram",
        handle: "@sreeselvanindustries",
        href: "https://www.instagram.com/sreeselvanindustries",
      },
      {
        name: "YouTube",
        handle: "@sreeselvanindustries",
        href: "https://www.youtube.com/@sreeselvanindustries",
      },
    ],
    locationQrImage: "/images/brochure/location-qr.png",
    mapsSearchUrl:
      "https://www.google.com/maps/search/?api=1&query=324+Nasiyanur+Road+Narayana+Valasu+Erode+638011+Tamil+Nadu",
    brochureCoversImage: "/images/brochure/brochure-covers.jpg",
    brochureInsideImage: "/images/brochure/brochure-inside.jpg",
  },
  signatureServices: [
    {
      id: "grill-works",
      title: "Grill Works",
      description: "Stylish and secure window, balcony, and gate grills.",
      highlights: [
        "Window, balcony, door & staircase safety grills",
        "Mild Steel (MS) & SS 304 bar/box designs",
        "Anti-rust primer, enamel & powder coating",
      ],
      pricingBasis: "Kg (Weight-Based)",
      projectSlug: "grill",
      image: "/images/catalog/safety-grills.jpg",
    },
    {
      id: "helical-staircases",
      title: "Helical Staircases",
      description: "Space-saving spiral staircases with modern finish.",
      highlights: [
        "Custom helical, curved & compact spiral spans",
        "Precision stringer fabrication & modern handrails",
        "Residential duplexes & commercial interiors",
      ],
      pricingBasis: "Step Rate",
      projectSlug: "staircase",
      image: "/images/brochure/helical-staircase-feature.jpg",
    },
    {
      id: "compound-gates",
      title: "Compound Gates",
      description:
        "Durable and customized gates for homes, industries, and institutions.",
      highlights: [
        "Swing, sliding, bi-fold & CNC laser-cut designs",
        "Heavy-duty frames for residential & industrial sites",
        "Optional wicket doors & gate automation support",
      ],
      pricingBasis: "Sq.ft. + Kg",
      projectSlug: "compound-gate",
      image: "/images/brochure/gate-orange-laser.jpg",
    },
    {
      id: "truss-works",
      title: "Truss Works",
      description: "Strong roofing structures for commercial and residential use.",
      highlights: [
        "Residential terrace shades & car parking canopies",
        "Industrial sheds, warehouses & tiled-roof trusses",
        "Engineered load-bearing steel erection & cladding",
      ],
      pricingBasis: "Sq.ft. Rate + Kg",
      projectSlug: "truss-work",
      image: "/images/brochure/truss-tiled-roof.jpg",
    },
    {
      id: "custom-fabrication",
      title: "Custom Fabrication",
      description: "Any iron or steel structure made to your specifications.",
      highlights: [
        "Built from architectural drawings or site measurements",
        "Racks, frames, tables, doors, railings & bespoke ironwork",
        "Direct consultation for homeowners, architects & engineers",
      ],
      pricingBasis: "Custom BOM Quote",
      image: "/images/catalog/custom-fabrication.jpg",
    },
  ] satisfies BrochureServiceItem[],
  galleryItems: [
    {
      id: "brochure-helical-1",
      title: "Signature Helical Staircase",
      category: "Helical Staircases",
      description:
        "Curved floating-tread steel helical staircase crafted for a modern residence.",
      image: "/images/brochure/helical-staircase-feature.jpg",
      source: "Brochure Showcase",
    },
    {
      id: "brochure-helical-2",
      title: "White Spiral Staircase with SS Railing",
      category: "Helical Staircases",
      description:
        "Space-saving helical spiral staircase paired with sleek curved steel handrails.",
      image: "/images/brochure/helical-staircase-white.jpg",
      source: "Brochure Showcase",
    },
    {
      id: "brochure-helical-3",
      title: "Curved Exterior Staircase",
      category: "Helical Staircases",
      description:
        "Sweeping curved steel staircase fabricated for clean outdoor and terrace access.",
      image: "/images/brochure/helical-staircase-curved.jpg",
      source: "Brochure Showcase",
    },
    {
      id: "brochure-helical-4",
      title: "Site-Erected Spiral Staircase",
      category: "Helical Staircases",
      description:
        "Heavy-duty central-column spiral staircase erected and aligned on site.",
      image: "/images/brochure/helical-staircase-construction.jpg",
      source: "Brochure Showcase",
    },
    {
      id: "brochure-gate-1",
      title: "Teak-Finish CNC Floral Compound Gate",
      category: "Compound Gates",
      description:
        "Double-leaf compound gate combining warm horizontal louvers with laser-cut floral panels.",
      image: "/images/brochure/gate-orange-laser.jpg",
      source: "Brochure Showcase",
    },
    {
      id: "brochure-gate-2",
      title: "Ivory & Gold Designer Gate",
      category: "Compound Gates",
      description:
        "Elegant four-panel residential gate with vertical grille bays and decorative motifs.",
      image: "/images/brochure/gate-sliding-ivory.jpg",
      source: "Brochure Showcase",
    },
    {
      id: "brochure-truss-1",
      title: "Residential Tiled-Roof Truss Structure",
      category: "Truss Works",
      description:
        "Wide-span steel roofing truss supporting traditional clay-tile elevation and portico.",
      image: "/images/brochure/truss-tiled-roof.jpg",
      source: "Brochure Showcase",
    },
    {
      id: "brochure-truss-2",
      title: "Sloped Canopy Steel Truss Frame",
      category: "Truss Works",
      description:
        "Custom fabricated overhead steel truss framework engineered for durability.",
      image: "/images/brochure/truss-roof-canopy.jpg",
      source: "Brochure Showcase",
    },
    {
      id: "brochure-grill-1",
      title: "Main Entrance Door Safety Grills",
      category: "Grill Works",
      description:
        "Symmetric powder-coated white steel safety grills integrated neatly with wooden door frames.",
      image: "/images/brochure/grill-door-white.jpg",
      source: "Brochure Showcase",
    },
    {
      id: "catalog-gate-cnc-1",
      title: "SS Tree-of-Life CNC Gate",
      category: "Compound Gates",
      description:
        "Stainless steel entrance gate featuring precision laser-cut Tree-of-Life motif.",
      image: "/images/catalog/gate-ss-tree-of-life-cnc.jpg",
      source: "Workshop Catalog",
    },
    {
      id: "catalog-gate-cnc-2",
      title: "Black & Grey Geometric CNC Gate",
      category: "Compound Gates",
      description:
        "Contemporary dual-tone MS gate fabricated with crisp geometric laser panels.",
      image: "/images/catalog/gate-black-grey-geometric-cnc.jpg",
      source: "Workshop Catalog",
    },
    {
      id: "catalog-gate-wood",
      title: "Wood-Finish Diagonal Sliding Gate",
      category: "Compound Gates",
      description:
        "Heavy sliding gate finished with diagonal wood-grain groove detailing.",
      image: "/images/catalog/gate-wood-diagonal-sliding.jpg",
      source: "Workshop Catalog",
    },
    {
      id: "catalog-grill-1",
      title: "Window & Balcony Safety Grills",
      category: "Grill Works",
      description:
        "Secure mild steel protective grills engineered for clean spacing and long life.",
      image: "/images/catalog/safety-grills.jpg",
      source: "Workshop Catalog",
    },
    {
      id: "catalog-truss-shed",
      title: "Industrial Roof Truss & Shed",
      category: "Truss Works",
      description:
        "Large-span structural steel shed and roofing truss built for commercial facilities.",
      image: "/images/catalog/steel-shed.jpg",
      source: "Workshop Catalog",
    },
    {
      id: "catalog-custom-1",
      title: "Custom Structural Steel Fabrication",
      category: "Custom Fabrication",
      description:
        "Bespoke architectural and industrial iron/steel fabrication tailored to client specs.",
      image: "/images/catalog/custom-fabrication.jpg",
      source: "Workshop Catalog",
    },
    {
      id: "catalog-railing",
      title: "SS 304 Staircase & Balcony Railing",
      category: "Custom Fabrication",
      description:
        "Corrosion-resistant stainless steel balustrades and handrails with brushed finish.",
      image: "/images/catalog/ss-railing.jpg",
      source: "Workshop Catalog",
    },
  ] satisfies GalleryProjectItem[],
} as const;
