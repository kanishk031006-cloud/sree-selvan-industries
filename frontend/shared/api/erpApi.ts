import { apiClient } from "@shared/api/client";
import type {
  ApiResponse,
  BusinessReportOverview,
  CartCheckoutResponse,
  DeliverySummary,
  InvoiceSummary,
  NotificationFeed,
  OrderSummary,
  PaymentSummary,
  ProductionTask,
  QuotationSummary,
  SystemSettingItem,
  VehicleSummary,
  WorkOrderSummary,
} from "@shared/types/api";

export const quotationsApi = {
  async list(): Promise<QuotationSummary[]> {
    const res = await apiClient.get<ApiResponse<QuotationSummary[]>>("/quotations");
    return res.data.data;
  },
  async create(payload: {
    enquiryId?: string;
    customerId?: string;
    projectId?: string;
    distanceKm?: number;
    discountAmount?: number;
    gstRatePercent?: number;
    customerNotes?: string;
    internalNotes?: string;
    submitForApproval?: boolean;
    items: {
      productId?: string;
      itemName: string;
      description?: string;
      pricingMethod: "AREA_BASED" | "MATERIAL_BASED";
      widthFt?: number;
      heightFt?: number;
      quantity: number;
      estimatedWeightKg?: number;
      materialPreference?: string;
      finishSpec?: string;
      installationRequired: boolean;
      customUnitRate?: number;
    }[];
  }): Promise<QuotationSummary> {
    const res = await apiClient.post<ApiResponse<QuotationSummary>>("/quotations", payload);
    return res.data.data;
  },
  async submit(id: string): Promise<QuotationSummary> {
    const res = await apiClient.post<ApiResponse<QuotationSummary>>(`/quotations/${id}/submit`);
    return res.data.data;
  },
  async approve(id: string, comments?: string): Promise<QuotationSummary> {
    const res = await apiClient.post<ApiResponse<QuotationSummary>>(`/quotations/${id}/approve`, { comments });
    return res.data.data;
  },
  async reject(id: string, comments?: string, rejectPermanently = false): Promise<QuotationSummary> {
    const res = await apiClient.post<ApiResponse<QuotationSummary>>(`/quotations/${id}/reject`, {
      comments,
      rejectPermanently,
    });
    return res.data.data;
  },
  async customerRespond(
    id: string,
    decision: "ACCEPTED" | "CUSTOMER_CHANGE_REQUESTED" | "REJECTED_BY_CUSTOMER",
    feedback?: string
  ): Promise<QuotationSummary> {
    const res = await apiClient.post<ApiResponse<QuotationSummary>>(`/quotations/${id}/customer-response`, {
      decision,
      feedback,
    });
    return res.data.data;
  },
};

export const ordersApi = {
  async list(): Promise<OrderSummary[]> {
    const res = await apiClient.get<ApiResponse<OrderSummary[]>>("/orders");
    return res.data.data;
  },
  async createFromQuotation(
    quotationId: string,
    payload?: { expectedDeliveryDate?: string; customerNotes?: string }
  ): Promise<OrderSummary> {
    const res = await apiClient.post<ApiResponse<OrderSummary>>(
      `/orders/from-quotation/${quotationId}`,
      payload ?? {}
    );
    return res.data.data;
  },
  async allocateMaterial(
    orderId: string,
    payload: { materialId: string; quantity: number; remarks?: string }
  ): Promise<void> {
    await apiClient.post(`/orders/${orderId}/allocate-materials`, payload);
  },
  async updateStatus(orderId: string, status: string): Promise<OrderSummary> {
    const res = await apiClient.patch<ApiResponse<OrderSummary>>(`/orders/${orderId}/status`, { status });
    return res.data.data;
  },
  async cartCheckout(payload: {
    customerId?: string;
    items: {
      productId?: string;
      materialId?: string;
      skuOrCode?: string;
      pricingUnit: "KG" | "SQFT" | "STEP" | "PIECE";
      weightKg?: number;
      widthFt?: number;
      heightFt?: number;
      areaSqft?: number;
      steps?: number;
      quantity: number;
      finishSpec?: string;
    }[];
    paymentMethod: "RAZORPAY_UPI" | "RAZORPAY_CARD" | "RAZORPAY_NETBANKING" | "BANK_TRANSFER" | "CASH" | "CASH_ON_DELIVERY";
    paymentType?: "FULL" | "ADVANCE";
    paymentAmount?: number;
    interStateIgst?: boolean;
    customerNotes?: string;
  }): Promise<CartCheckoutResponse> {
    const res = await apiClient.post<ApiResponse<CartCheckoutResponse>>("/orders/cart-checkout", payload);
    return res.data.data;
  },
};

export const productionApi = {
  async listWorkOrders(): Promise<WorkOrderSummary[]> {
    const res = await apiClient.get<ApiResponse<WorkOrderSummary[]>>("/production/work-orders");
    return res.data.data;
  },
  async myTasks(): Promise<ProductionTask[]> {
    const res = await apiClient.get<ApiResponse<ProductionTask[]>>("/production/my-tasks");
    return res.data.data;
  },
  async addTask(
    workOrderId: string,
    payload: { stageName: string; taskTitle: string; taskDescription?: string; sequenceOrder: number }
  ): Promise<ProductionTask> {
    const res = await apiClient.post<ApiResponse<ProductionTask>>(
      `/production/work-orders/${workOrderId}/tasks`,
      payload
    );
    return res.data.data;
  },
  async assignEmployee(taskId: string, employeeId: string, notes?: string): Promise<ProductionTask> {
    const res = await apiClient.post<ApiResponse<ProductionTask>>(`/production/tasks/${taskId}/assign`, {
      employeeId,
      notes,
    });
    return res.data.data;
  },
  async updateTaskStatus(taskId: string, status: string): Promise<ProductionTask> {
    const res = await apiClient.patch<ApiResponse<ProductionTask>>(`/production/tasks/${taskId}/status`, { status });
    return res.data.data;
  },
  async postWorkUpdate(
    workOrderId: string,
    payload: { taskId?: string; stageName: string; progressPct?: number; notes: string }
  ): Promise<WorkOrderSummary> {
    const res = await apiClient.post<ApiResponse<WorkOrderSummary>>(
      `/production/work-orders/${workOrderId}/updates`,
      payload
    );
    return res.data.data;
  },
  async recordQc(
    workOrderId: string,
    payload: { result: "PASSED" | "FAILED_REWORK" | "CONDITIONAL_PASS"; remarks?: string }
  ): Promise<void> {
    await apiClient.post(`/production/work-orders/${workOrderId}/qc`, payload);
  },
};

export const invoicesApi = {
  async list(): Promise<InvoiceSummary[]> {
    const res = await apiClient.get<ApiResponse<InvoiceSummary[]>>("/invoices");
    return res.data.data;
  },
  async generateFromOrder(
    orderId: string,
    payload?: { interStateIgst?: boolean; paymentTerms?: string; adjustmentAmount?: number }
  ): Promise<InvoiceSummary> {
    const res = await apiClient.post<ApiResponse<InvoiceSummary>>(
      `/invoices/from-order/${orderId}`,
      payload ?? { interStateIgst: false }
    );
    return res.data.data;
  },
};

export const paymentsApi = {
  async list(): Promise<PaymentSummary[]> {
    const res = await apiClient.get<ApiResponse<PaymentSummary[]>>("/payments");
    return res.data.data;
  },
  async record(payload: {
    invoiceId: string;
    paymentType: "ADVANCE" | "PARTIAL" | "FULL" | "ADJUSTMENT";
    paymentMethod: "RAZORPAY_UPI" | "RAZORPAY_CARD" | "RAZORPAY_NETBANKING" | "CASH" | "BANK_TRANSFER";
    amount: number;
    notes?: string;
    confirmImmediately?: boolean;
  }): Promise<PaymentSummary> {
    const res = await apiClient.post<ApiResponse<PaymentSummary>>("/payments", payload);
    return res.data.data;
  },
  async confirm(paymentId: string): Promise<PaymentSummary> {
    const res = await apiClient.post<ApiResponse<PaymentSummary>>(`/payments/${paymentId}/confirm`);
    return res.data.data;
  },
};

export const deliveriesApi = {
  async listVehicles(): Promise<VehicleSummary[]> {
    const res = await apiClient.get<ApiResponse<VehicleSummary[]>>("/deliveries/vehicles");
    return res.data.data;
  },
  async createVehicle(payload: {
    registrationNumber: string;
    vehicleType: string;
    modelName?: string;
    capacityKg: number;
    driverName?: string;
    driverPhone?: string;
  }): Promise<VehicleSummary> {
    const res = await apiClient.post<ApiResponse<VehicleSummary>>("/deliveries/vehicles", payload);
    return res.data.data;
  },
  async list(): Promise<DeliverySummary[]> {
    const res = await apiClient.get<ApiResponse<DeliverySummary[]>>("/deliveries");
    return res.data.data;
  },
  async schedule(payload: {
    orderId: string;
    vehicleId?: string;
    deliveryPersonName?: string;
    deliveryPersonPhone?: string;
    dispatchWeightKg?: number;
    distanceKm?: number;
    deliveryNotes?: string;
  }): Promise<DeliverySummary> {
    const res = await apiClient.post<ApiResponse<DeliverySummary>>("/deliveries", payload);
    return res.data.data;
  },
  async updateStatus(deliveryId: string, status: string, notes?: string): Promise<DeliverySummary> {
    const res = await apiClient.patch<ApiResponse<DeliverySummary>>(`/deliveries/${deliveryId}/status`, {
      status,
      notes,
    });
    return res.data.data;
  },
  async confirmPod(
    deliveryId: string,
    payload: { receivedByName: string; receivedByPhone?: string; remarks?: string }
  ): Promise<DeliverySummary> {
    const res = await apiClient.post<ApiResponse<DeliverySummary>>(`/deliveries/${deliveryId}/confirm`, payload);
    return res.data.data;
  },
};

export const reportsApi = {
  async overview(): Promise<BusinessReportOverview> {
    const res = await apiClient.get<ApiResponse<BusinessReportOverview>>("/reports/overview");
    return res.data.data;
  },
};

export const notificationsApi = {
  async list(): Promise<NotificationFeed> {
    const res = await apiClient.get<ApiResponse<NotificationFeed>>("/notifications");
    return res.data.data;
  },
  async markRead(id: string): Promise<void> {
    await apiClient.patch(`/notifications/${id}/read`);
  },
  async markAllRead(): Promise<void> {
    await apiClient.patch("/notifications/read-all");
  },
};

export const settingsApi = {
  async list(): Promise<SystemSettingItem[]> {
    const res = await apiClient.get<ApiResponse<SystemSettingItem[]>>("/system/settings");
    return res.data.data;
  },
  async update(settingKey: string, settingValue: string): Promise<SystemSettingItem> {
    const res = await apiClient.put<ApiResponse<SystemSettingItem>>("/system/settings", {
      settingKey,
      settingValue,
    });
    return res.data.data;
  },
};
