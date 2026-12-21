import { apiClient } from "@shared/api/client";
import type {
  ApiResponse,
  MaterialCategory,
  MaterialInventory,
  PageResponse,
  ProductCategory,
  ProductDetail,
  ProductSummary,
  PublicRawMaterial,
  PurchaseOrder,
  StockTransaction,
  Supplier,
} from "@shared/types/api";

export const productsApi = {
  async listCategories(): Promise<ProductCategory[]> {
    const res = await apiClient.get<ApiResponse<ProductCategory[]>>("/products/categories");
    return res.data.data;
  },
  async createCategory(payload: { name: string; slug?: string; description?: string }): Promise<ProductCategory> {
    const res = await apiClient.post<ApiResponse<ProductCategory>>("/products/categories", payload);
    return res.data.data;
  },
  async list(params: {
    categoryId?: string;
    catalogGroup?: string;
    materialType?: string;
    search?: string;
    page?: number;
    size?: number;
  } = {}): Promise<PageResponse<ProductSummary>> {
    const res = await apiClient.get<ApiResponse<PageResponse<ProductSummary>>>("/products", { params });
    return res.data.data;
  },
  async listRawMaterials(params: { search?: string; materialFamily?: string } = {}): Promise<PublicRawMaterial[]> {
    const res = await apiClient.get<ApiResponse<PublicRawMaterial[]>>("/products/raw-materials", { params });
    return res.data.data;
  },
  async get(id: string): Promise<ProductDetail> {
    const res = await apiClient.get<ApiResponse<ProductDetail>>(`/products/${id}`);
    return res.data.data;
  },
  async listTemplates(productId?: string): Promise<ProductDetail["templates"]> {
    const res = await apiClient.get<ApiResponse<ProductDetail["templates"]>>("/products/templates", {
      params: productId ? { productId } : undefined,
    });
    return res.data.data;
  },
  async create(payload: {
    categoryId: string;
    sku: string;
    name: string;
    shortDescription?: string;
    pricingMethod: "AREA_BASED" | "MATERIAL_BASED" | "HYBRID";
    customizable: boolean;
    defaultWidthFt?: number;
    defaultHeightFt?: number;
    estimatedWeightKg?: number;
    gstRatePercent?: number;
    materialType?: string;
    sizeSpec?: string;
    thicknessMm?: number;
    priceUnit?: string;
    purchasePrice?: number;
    sellingPrice?: number;
    pricePerKg?: number;
    pricePerSqft?: number;
    catalogGroup?: string;
    stockQuantity?: number;
  }): Promise<ProductSummary> {
    const res = await apiClient.post<ApiResponse<ProductSummary>>("/products", payload);
    return res.data.data;
  },
  async update(
    id: string,
    payload: Partial<{
      name: string;
      shortDescription: string;
      pricingMethod: "AREA_BASED" | "MATERIAL_BASED" | "HYBRID";
      materialType: string;
      sizeSpec: string;
      thicknessMm: number;
      priceUnit: string;
      purchasePrice: number;
      sellingPrice: number;
      pricePerKg: number;
      pricePerSqft: number;
      stockQuantity: number;
      gstRatePercent: number;
      active: boolean;
    }>
  ): Promise<ProductSummary> {
    const res = await apiClient.put<ApiResponse<ProductSummary>>(`/products/${id}`, payload);
    return res.data.data;
  },
};

export const inventoryApi = {
  async listCategories(): Promise<MaterialCategory[]> {
    const res = await apiClient.get<ApiResponse<MaterialCategory[]>>("/inventory/categories");
    return res.data.data;
  },
  async createCategory(payload: { code: string; name: string; description?: string }): Promise<MaterialCategory> {
    const res = await apiClient.post<ApiResponse<MaterialCategory>>("/inventory/categories", payload);
    return res.data.data;
  },
  async listMaterials(params: {
    categoryId?: string;
    lowStockOnly?: boolean;
    search?: string;
    page?: number;
    size?: number;
  } = {}): Promise<PageResponse<MaterialInventory>> {
    const res = await apiClient.get<ApiResponse<PageResponse<MaterialInventory>>>("/inventory/materials", { params });
    return res.data.data;
  },
  async createMaterial(payload: {
    categoryId: string;
    materialCode: string;
    name: string;
    specification?: string;
    grade?: string;
    thicknessMm?: number;
    unitOfMeasure: "KG" | "PIECE" | "METRE" | "SQFT" | "LITRE" | "BOX";
    minimumStock?: number;
    lastPurchaseRate?: number;
    initialStock?: number;
    warehouseLoc?: string;
    materialFamily?: string;
    sellingRate?: number;
    sellingUnit?: string;
  }): Promise<MaterialInventory> {
    const res = await apiClient.post<ApiResponse<MaterialInventory>>("/inventory/materials", payload);
    return res.data.data;
  },
  async updateRates(
    materialId: string,
    payload: {
      lastPurchaseRate?: number;
      sellingRate?: number;
      sellingUnit?: string;
      minimumStock?: number;
    }
  ): Promise<MaterialInventory> {
    const res = await apiClient.patch<ApiResponse<MaterialInventory>>(
      `/inventory/materials/${materialId}/rates`,
      payload
    );
    return res.data.data;
  },
  async applyTransaction(
    materialId: string,
    payload: {
      transactionType: "ADJUSTMENT_IN" | "ADJUSTMENT_OUT" | "RESERVE" | "RELEASE" | "CONSUME";
      quantity: number;
      remarks?: string;
    }
  ): Promise<StockTransaction> {
    const res = await apiClient.post<ApiResponse<StockTransaction>>(
      `/inventory/materials/${materialId}/transactions`,
      payload
    );
    return res.data.data;
  },
  async listTransactions(params: { materialId?: string; page?: number; size?: number } = {}): Promise<
    PageResponse<StockTransaction>
  > {
    const res = await apiClient.get<ApiResponse<PageResponse<StockTransaction>>>("/inventory/transactions", { params });
    return res.data.data;
  },
};

export const suppliersApi = {
  async list(params: { search?: string; page?: number; size?: number } = {}): Promise<PageResponse<Supplier>> {
    const res = await apiClient.get<ApiResponse<PageResponse<Supplier>>>("/suppliers", { params });
    return res.data.data;
  },
  async create(payload: {
    companyName: string;
    contactPerson?: string;
    phone: string;
    email?: string;
    gstNumber?: string;
    city?: string;
    state?: string;
  }): Promise<Supplier> {
    const res = await apiClient.post<ApiResponse<Supplier>>("/suppliers", payload);
    return res.data.data;
  },
};

export const purchasesApi = {
  async listOrders(params: { supplierId?: string; page?: number; size?: number } = {}): Promise<
    PageResponse<PurchaseOrder>
  > {
    const res = await apiClient.get<ApiResponse<PageResponse<PurchaseOrder>>>("/purchases/orders", { params });
    return res.data.data;
  },
  async createOrder(payload: {
    supplierId: string;
    notes?: string;
    items: { materialId: string; orderedQty: number; unitRate: number; gstPercent?: number }[];
  }): Promise<PurchaseOrder> {
    const res = await apiClient.post<ApiResponse<PurchaseOrder>>("/purchases/orders", payload);
    return res.data.data;
  },
  async recordReceipt(
    poId: string,
    payload: {
      supplierInvoiceNo?: string;
      remarks?: string;
      items: { purchaseOrderItemId: string; receivedQty: number }[];
    }
  ): Promise<void> {
    await apiClient.post(`/purchases/orders/${poId}/receipts`, payload);
  },
  async recordPayment(payload: {
    supplierId: string;
    purchaseOrderId?: string;
    amount: number;
    paymentMethod: "BANK_TRANSFER" | "UPI" | "CHEQUE" | "CASH";
    transactionRef?: string;
  }): Promise<void> {
    await apiClient.post("/purchases/payments", payload);
  },
};
