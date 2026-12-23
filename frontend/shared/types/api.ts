export interface ApiResponse<T> {
  success: boolean;
  message: string;
  data: T;
  timestamp: string;
  traceId: string;
}

export interface SystemHealthData {
  applicationName: string;
  status: "OPERATIONAL" | "DEGRADED";
  databaseStatus: "UP" | "DOWN";
  configuredRolesCount: number;
  configuredSettingsCount: number;
  activeProfiles: string[];
  serverTimeUtc: string;
}

export interface ModuleRoadmapItem {
  module: string;
  phase: string;
  status: "COMPLETED" | "IN_PROGRESS" | "PLANNED";
}

export interface SystemPublicInfoData {
  companyName: string;
  tagline: string;
  address: string;
  currency: string;
  currentPhase: string;
  publicSettings: Record<string, string>;
  availableRoles: string[];
  moduleRoadmap: ModuleRoadmapItem[];
}

export type PortalRole =
  | "OWNER"
  | "ADMIN"
  | "MANAGER"
  | "ACCOUNTANT"
  | "STOREKEEPER"
  | "PRODUCTION_SUPERVISOR"
  | "SUPERVISOR"
  | "EMPLOYEE"
  | "CUSTOMER";

export interface PageResponse<T> {
  items: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  hasNext: boolean;
}

export interface UserProfileSummary {
  userId: string;
  fullName: string;
  email: string | null;
  phone: string;
  userType: "INTERNAL" | "CUSTOMER";
  status: string;
  phoneVerified: boolean;
  customerId: string | null;
  employeeId: string | null;
  roles: string[];
  permissions: string[];
  unlinkedGuestMatchesCount: number;
}

export interface AuthResponse {
  accessToken: string;
  refreshToken: string;
  tokenType: string;
  expiresInSeconds: number;
  user: UserProfileSummary;
}

export interface BootstrapStatusResponse {
  ownerBootstrapped: boolean;
}

export interface OtpChallengeResponse {
  maskedPhone: string;
  expiresAt: string;
  pendingGuestRecords: number;
  devPreviewCode: string | null;
}

export interface GuestLinkResultResponse {
  linkedGuestCustomerCount: number;
  transferredEnquiriesCount: number;
  transferredAddressesCount: number;
}

export interface UserSummary {
  id: string;
  fullName: string;
  email: string | null;
  phone: string;
  userType: "INTERNAL" | "CUSTOMER";
  status: string;
  active: boolean;
  phoneVerified: boolean;
  lastLoginAt: string | null;
  createdAt: string;
  roles: string[];
  employeeId: string | null;
  employeeCode: string | null;
  customerId: string | null;
}

export interface CustomerSummary {
  id: string;
  userId: string | null;
  customerCode: string;
  customerType: "INDIVIDUAL" | "BUSINESS";
  isGuest: boolean;
  fullName: string;
  businessName: string | null;
  customerCategory: string | null;
  email: string | null;
  phone: string;
  alternatePhone: string | null;
  gstNumber: string | null;
  panNumber: string | null;
  hasCustomPricing: boolean;
  outstandingBalance: number;
  active: boolean;
  createdAt: string;
}

export interface CustomerAddress {
  id: string;
  customerId: string;
  label: string;
  addressType: "DELIVERY" | "BILLING" | "SITE";
  contactName: string | null;
  contactPhone: string | null;
  line1: string;
  line2: string | null;
  landmark: string | null;
  city: string;
  district: string | null;
  state: string;
  postalCode: string;
  country: string;
  isDefault: boolean;
}

export interface CustomerNote {
  id: string;
  customerId: string;
  noteType: "NOTE" | "CALL" | "MEETING" | "EMAIL" | "WHATSAPP";
  subject: string | null;
  content: string;
  createdBy: string | null;
  createdAt: string;
}

export interface CustomerDetail {
  profile: CustomerSummary;
  addresses: CustomerAddress[];
  notes: CustomerNote[];
}

export interface EmployeeSummary {
  id: string;
  userId: string;
  employeeCode: string;
  fullName: string;
  phone: string | null;
  email: string | null;
  designation: string;
  department: string;
  skillSet: string | null;
  joiningDate: string;
  dailyWageRate: number;
  available: boolean;
  active: boolean;
  roles: string[];
  createdAt: string;
}

export interface ProjectSummary {
  id: string;
  customerId: string;
  customerName: string;
  projectCode: string;
  projectName: string;
  projectType: string | null;
  siteAddressId: string | null;
  siteEngineer: string | null;
  sitePhone: string | null;
  expectedStart: string | null;
  expectedEnd: string | null;
  status: "PLANNING" | "ACTIVE" | "ON_HOLD" | "COMPLETED" | "CANCELLED";
  notes: string | null;
  createdAt: string;
}

export interface ProductCategory {
  id: string;
  parentId: string | null;
  name: string;
  slug: string;
  description: string | null;
  imageUrl: string | null;
  displayOrder: number;
  active: boolean;
}

export interface ProductSummary {
  id: string;
  categoryId: string;
  categoryName: string;
  sku: string;
  name: string;
  slug: string;
  shortDescription: string | null;
  pricingMethod: "AREA_BASED" | "MATERIAL_BASED" | "HYBRID";
  customizable: boolean;
  defaultWidthFt: number | null;
  defaultHeightFt: number | null;
  estimatedWeightKg: number | null;
  hsnSacCode: string | null;
  gstRatePercent: number;
  featured: boolean;
  active: boolean;
  primaryImageUrl: string | null;
  createdAt: string;
  materialType?: string | null;
  sizeSpec?: string | null;
  thicknessMm?: number | null;
  priceUnit?: string | null;
  purchasePrice?: number;
  sellingPrice?: number;
  pricePerKg?: number;
  pricePerSqft?: number;
  catalogGroup?: string | null;
  stockQuantity?: number;
}

export interface PublicRawMaterial {
  id: string;
  categoryName: string;
  materialCode: string;
  name: string;
  materialFamily: string | null;
  specification: string | null;
  grade: string | null;
  thicknessMm: number | null;
  unitOfMeasure: string;
  weightPerUnitKg: number | null;
  sellingRate: number;
  sellingUnit: string;
  availableStock: number;
  inStock: boolean;
  imageUrl: string;
}

export interface ProductDetail {
  product: ProductSummary;
  description: string | null;
  images: { id: string; imageUrl: string; altText: string | null; isPrimary: boolean; displayOrder: number }[];
  specifications: { id: string; specKey: string; specValue: string; unit: string | null; displayOrder: number }[];
  templates: {
    id: string;
    productId: string | null;
    templateCode: string;
    templateName: string;
    designStyle: string | null;
    defaultMaterialType: string | null;
    defaultFinishType: string | null;
    defaultLabourHours: number;
    wastagePercent: number;
    active: boolean;
  }[];
}

export interface MaterialCategory {
  id: string;
  code: string;
  name: string;
  description: string | null;
  active: boolean;
}

export interface MaterialInventory {
  id: string;
  categoryId: string;
  categoryName: string;
  materialCode: string;
  name: string;
  specification: string | null;
  grade: string | null;
  thicknessMm: number | null;
  unitOfMeasure: "KG" | "PIECE" | "METRE" | "SQFT" | "LITRE" | "BOX";
  weightPerUnitKg: number | null;
  minimumStock: number;
  reorderQuantity: number;
  lastPurchaseRate: number;
  availableStock: number;
  reservedStock: number;
  consumedStock: number;
  warehouseLoc: string | null;
  lowStock: boolean;
  active: boolean;
  createdAt: string;
  materialFamily?: string | null;
  sellingRate?: number;
  sellingUnit?: string | null;
}

export interface StockTransaction {
  id: string;
  materialId: string;
  materialCode: string | null;
  materialName: string | null;
  transactionType: "RECEIPT" | "RESERVE" | "RELEASE" | "CONSUME" | "ADJUSTMENT_IN" | "ADJUSTMENT_OUT";
  quantity: number;
  unitCost: number | null;
  availableAfter: number;
  reservedAfter: number;
  consumedAfter: number;
  referenceType: string;
  referenceId: string | null;
  remarks: string | null;
  createdAt: string;
}

export interface Supplier {
  id: string;
  supplierCode: string;
  companyName: string;
  contactPerson: string | null;
  phone: string;
  email: string | null;
  gstNumber: string | null;
  address: string | null;
  city: string | null;
  state: string | null;
  paymentTermsDays: number;
  outstandingBalance: number;
  active: boolean;
  createdAt: string;
}

export interface PurchaseOrderItem {
  id: string;
  materialId: string;
  materialCode: string | null;
  materialName: string | null;
  orderedQty: number;
  receivedQty: number;
  unitRate: number;
  gstPercent: number;
  lineTotal: number;
}

export interface PurchaseOrder {
  id: string;
  poNumber: string;
  supplierId: string;
  supplierName: string;
  orderDate: string;
  expectedDate: string | null;
  status: "DRAFT" | "SENT" | "PARTIALLY_RECEIVED" | "RECEIVED" | "CANCELLED";
  subtotalAmount: number;
  taxAmount: number;
  totalAmount: number;
  paidAmount: number;
  notes: string | null;
  items: PurchaseOrderItem[];
  createdAt: string;
}

export interface PricingRule {
  id: string;
  ruleCode: string;
  ruleName: string;
  productCategoryId: string | null;
  pricingMethod: string;
  areaRatePerSqft: number;
  wastagePercent: number;
  gstRatePercent: number;
  discountCapPercent: number;
  active: boolean;
}

export interface LabourRate {
  id: string;
  rateCode: string;
  operationType: string;
  description: string;
  rateUnit: string;
  rateAmount: number;
  active: boolean;
}

export interface FinishingRate {
  id: string;
  rateCode: string;
  finishType: string;
  description: string | null;
  rateUnit: string;
  rateAmount: number;
  active: boolean;
}

export interface TransportRate {
  id: string;
  rateCode: string;
  vehicleType: string;
  minWeightKg: number;
  maxWeightKg: number;
  ratePerKgPerKm: number;
  minimumCharge: number;
  loadingCharge: number;
  unloadingCharge: number;
  tripMode: string;
  active: boolean;
}

export interface PricingOverview {
  rules: PricingRule[];
  labourRates: LabourRate[];
  finishingRates: FinishingRate[];
  transportRates: TransportRate[];
}

export interface QuotationItem {
  id: string;
  productId: string | null;
  itemName: string;
  description: string | null;
  pricingMethod: string;
  widthFt: number | null;
  heightFt: number | null;
  areaSqftPerUnit: number | null;
  quantity: number;
  totalAreaSqft: number | null;
  estimatedWeightKg: number | null;
  materialPreference: string | null;
  finishSpec: string | null;
  installationReq: boolean;
  unitRate: number;
  materialCost: number;
  finishingCost: number;
  lineTotal: number;
}

export interface QuotationSummary {
  id: string;
  quotationNumber: string;
  enquiryId: string | null;
  customerId: string;
  customerName: string;
  projectId: string | null;
  versionNumber: number;
  status: string;
  pricingSummaryMode: string;
  materialCost: number;
  labourCost: number;
  finishingCost: number;
  installationCost: number;
  wastageCost: number;
  transportCost: number;
  estimatedTotalWeightKg: number;
  estimatedDistanceKm: number | null;
  subtotalAmount: number;
  discountAmount: number;
  taxableAmount: number;
  gstRatePercent: number;
  gstAmount: number;
  totalAmount: number;
  validUntil: string | null;
  termsAndConditions: string | null;
  customerNotes: string | null;
  internalNotes: string | null;
  customerFeedback: string | null;
  approvedAt: string | null;
  customerRespondedAt: string | null;
  createdAt: string;
  items: QuotationItem[];
  approvals: { id: string; versionNumber: number; decision: string; comments: string | null; decidedAt: string }[];
}

export interface OrderSummary {
  id: string;
  orderNumber: string;
  quotationId: string;
  quotationNumber: string;
  customerId: string;
  customerName: string;
  projectId: string | null;
  workOrderId: string | null;
  workOrderNumber: string | null;
  workOrderStage: string;
  progressPercent: number;
  status: string;
  orderDate: string;
  expectedDeliveryDate: string | null;
  subtotalAmount: number;
  discountAmount: number;
  gstAmount: number;
  totalAmount: number;
  customerNotes: string | null;
  createdAt: string;
  items: {
    id: string;
    productId: string | null;
    itemName: string;
    widthFt: number | null;
    heightFt: number | null;
    quantity: number;
    estimatedWeightKg: number | null;
    lineTotal: number;
  }[];
  allocations: {
    id: string;
    materialId: string;
    materialCode: string | null;
    materialName: string | null;
    allocatedQty: number;
    consumedQty: number;
    status: string;
  }[];
}

export interface ProductionTask {
  id: string;
  workOrderId: string;
  workOrderNumber: string;
  orderNumber: string;
  stageName: string;
  taskTitle: string;
  taskDescription: string | null;
  sequenceOrder: number;
  status: string;
  plannedEndDate: string | null;
  actualCompletedAt: string | null;
  assignedEmployeeId: string | null;
  assignedEmployeeName: string | null;
  assignedEmployeeCode: string | null;
}

export interface WorkOrderSummary {
  id: string;
  workOrderNumber: string;
  orderId: string;
  orderNumber: string;
  customerId: string | null;
  customerName: string;
  currentStage: string;
  progressPercent: number;
  plannedStartDate: string | null;
  plannedEndDate: string | null;
  workInstructions: string | null;
  createdAt: string;
  tasks: ProductionTask[];
  updates: { id: string; stageName: string; progressPct: number | null; notes: string; createdAt: string }[];
  inspections: { id: string; inspectorName: string; result: string; remarks: string | null; inspectedAt: string }[];
}

export interface InvoiceSummary {
  id: string;
  invoiceNumber: string;
  orderId: string;
  orderNumber: string;
  customerId: string;
  customerName: string;
  customerAddress: string;
  customerGst: string | null;
  invoiceDate: string;
  dueDate: string | null;
  status: string;
  subtotalAmount: number;
  discountAmount: number;
  adjustmentAmount: number;
  gstRatePercent: number;
  cgstAmount: number;
  sgstAmount: number;
  igstAmount: number;
  totalGstAmount: number;
  totalAmount: number;
  totalPaid: number;
  outstandingBalance: number;
  paymentTerms: string | null;
  createdAt: string;
  items: {
    id: string;
    itemName: string;
    hsnSacCode: string | null;
    quantity: number;
    unitPrice: number;
    gstPercent: number;
    taxAmount: number;
    lineTotal: number;
  }[];
}

export interface PaymentSummary {
  id: string;
  paymentReference: string;
  invoiceId: string;
  invoiceNumber: string;
  orderId: string;
  customerId: string;
  customerName: string;
  paymentType: string;
  paymentMethod: string;
  amount: number;
  currency: string;
  status: string;
  paidAt: string | null;
  receiptNumber: string | null;
  notes: string | null;
  createdAt: string;
}

export interface VehicleSummary {
  id: string;
  registrationNumber: string;
  vehicleType: string;
  modelName: string | null;
  capacityKg: number;
  driverName: string | null;
  driverPhone: string | null;
  active: boolean;
}

export interface DeliverySummary {
  id: string;
  deliveryNumber: string;
  orderId: string;
  orderNumber: string;
  customerId: string;
  customerName: string;
  vehicleId: string | null;
  vehicleRegistration: string | null;
  deliveryPersonName: string | null;
  deliveryPersonPhone: string | null;
  status: string;
  estimatedWeightKg: number | null;
  finalDispatchWeightKg: number | null;
  finalTransportAmount: number;
  dispatchDate: string | null;
  expectedDeliveryDate: string | null;
  actualDeliveryDate: string | null;
  deliveryNotes: string | null;
  confirmation: { receivedByName: string; receivedByPhone: string | null; confirmedAt: string; remarks: string | null } | null;
  history: { id: string; status: string; notes: string | null; changedAt: string }[];
  createdAt: string;
}

export interface BusinessReportOverview {
  totalCustomers: number;
  totalProducts: number;
  totalRawMaterials: number;
  lowStockMaterialsCount: number;
  rawMaterialInventoryValue: number;
  totalQuotations: number;
  approvedQuotations: number;
  totalOrders: number;
  activeWorkOrders: number;
  totalDeliveries: number;
  totalBilledRevenue: number;
  totalGstCollected: number;
  totalCollectedPayments: number;
  outstandingReceivables: number;
  ordersByStatus: Record<string, number>;
  workOrdersByStage: Record<string, number>;
}

export interface NotificationItem {
  id: string;
  userId: string;
  category: string;
  title: string;
  message: string;
  referenceType: string | null;
  referenceId: string | null;
  actionUrl: string | null;
  read: boolean;
  readAt: string | null;
  createdAt: string;
}

export interface NotificationFeed {
  unreadCount: number;
  items: NotificationItem[];
}

export interface SystemSettingItem {
  key: string;
  value: string;
  valueType: string;
  category: string;
  description: string | null;
  isPublic: boolean;
}

export interface CartCheckoutResponse {
  quotationId: string;
  quotationNumber: string;
  orderId: string;
  orderNumber: string;
  invoiceId: string;
  invoiceNumber: string;
  paymentId: string;
  paymentReference: string;
  receiptNumber: string | null;
  paymentStatus: string;
  deliveryId: string;
  deliveryNumber: string;
  subtotalAmount: number;
  gstAmount: number;
  totalAmount: number;
  paidAmount: number;
  outstandingBalance: number;
  items: {
    id: string;
    productId: string | null;
    itemName: string;
    widthFt: number | null;
    heightFt: number | null;
    quantity: number;
    estimatedWeightKg: number | null;
    lineTotal: number;
  }[];
}
