import { apiClient } from "@shared/api/client";
import type {
  ApiResponse,
  AuthResponse,
  BootstrapStatusResponse,
  CustomerAddress,
  CustomerDetail,
  CustomerNote,
  CustomerSummary,
  EmployeeSummary,
  GuestLinkResultResponse,
  OtpChallengeResponse,
  PageResponse,
  ProjectSummary,
  UserProfileSummary,
  UserSummary,
} from "@shared/types/api";

export const authApi = {
  async bootstrapStatus(): Promise<BootstrapStatusResponse> {
    const res = await apiClient.get<ApiResponse<BootstrapStatusResponse>>("/auth/bootstrap-status");
    return res.data.data;
  },
  async bootstrapOwner(payload: {
    fullName: string;
    phone: string;
    email: string;
    password: string;
  }): Promise<AuthResponse> {
    const res = await apiClient.post<ApiResponse<AuthResponse>>("/auth/bootstrap-owner", payload);
    return res.data.data;
  },
  async registerCustomer(payload: {
    customerType: "INDIVIDUAL" | "BUSINESS";
    fullName: string;
    businessName?: string;
    phone: string;
    email?: string;
    gstNumber?: string;
    panNumber?: string;
    password: string;
    addressLine1?: string;
    city?: string;
    state?: string;
    postalCode?: string;
  }): Promise<AuthResponse> {
    const res = await apiClient.post<ApiResponse<AuthResponse>>("/auth/register", payload);
    return res.data.data;
  },
  async login(payload: {
    identifier: string;
    password: string;
    portalType?: "CUSTOMER" | "EMPLOYEE";
  }): Promise<AuthResponse> {
    const res = await apiClient.post<ApiResponse<AuthResponse>>("/auth/login", payload);
    return res.data.data;
  },
  async me(): Promise<UserProfileSummary> {
    const res = await apiClient.get<ApiResponse<UserProfileSummary>>("/auth/me");
    return res.data.data;
  },
  async logout(refreshToken: string | null): Promise<void> {
    await apiClient.post("/auth/logout", { refreshToken });
  },
  async issueGuestLinkChallenge(): Promise<OtpChallengeResponse> {
    const res = await apiClient.post<ApiResponse<OtpChallengeResponse>>("/auth/guest-link/challenge");
    return res.data.data;
  },
  async confirmGuestLink(otpCode: string): Promise<GuestLinkResultResponse> {
    const res = await apiClient.post<ApiResponse<GuestLinkResultResponse>>("/auth/guest-link/confirm", { otpCode });
    return res.data.data;
  },
};

export const usersApi = {
  async list(params: { search?: string; page?: number; size?: number } = {}): Promise<PageResponse<UserSummary>> {
    const res = await apiClient.get<ApiResponse<PageResponse<UserSummary>>>("/users", { params });
    return res.data.data;
  },
  async createStaff(payload: {
    fullName: string;
    phone: string;
    email?: string;
    password: string;
    roleCodes: string[];
    createEmployeeProfile: boolean;
    designation?: string;
    department?: string;
    skillSet?: string;
    dailyWageRate?: number;
  }): Promise<UserSummary> {
    const res = await apiClient.post<ApiResponse<UserSummary>>("/users/staff", payload);
    return res.data.data;
  },
};

export const customersApi = {
  async list(params: {
    customerType?: "INDIVIDUAL" | "BUSINESS";
    isGuest?: boolean;
    search?: string;
    page?: number;
    size?: number;
  } = {}): Promise<PageResponse<CustomerSummary>> {
    const res = await apiClient.get<ApiResponse<PageResponse<CustomerSummary>>>("/customers", { params });
    return res.data.data;
  },
  async me(): Promise<CustomerDetail> {
    const res = await apiClient.get<ApiResponse<CustomerDetail>>("/customers/me");
    return res.data.data;
  },
  async get(id: string): Promise<CustomerDetail> {
    const res = await apiClient.get<ApiResponse<CustomerDetail>>(`/customers/${id}`);
    return res.data.data;
  },
  async create(payload: {
    customerType: "INDIVIDUAL" | "BUSINESS";
    fullName: string;
    businessName?: string;
    phone: string;
    email?: string;
    gstNumber?: string;
    notes?: string;
  }): Promise<CustomerSummary> {
    const res = await apiClient.post<ApiResponse<CustomerSummary>>("/customers", payload);
    return res.data.data;
  },
  async addAddress(
    customerId: string,
    payload: {
      label: string;
      addressType: "DELIVERY" | "BILLING" | "SITE";
      line1: string;
      city: string;
      state: string;
      postalCode: string;
      isDefault: boolean;
    }
  ): Promise<CustomerAddress> {
    const res = await apiClient.post<ApiResponse<CustomerAddress>>(`/customers/${customerId}/addresses`, payload);
    return res.data.data;
  },
  async addNote(
    customerId: string,
    payload: { noteType: "NOTE" | "CALL" | "MEETING" | "EMAIL" | "WHATSAPP"; subject?: string; content: string }
  ): Promise<CustomerNote> {
    const res = await apiClient.post<ApiResponse<CustomerNote>>(`/customers/${customerId}/notes`, payload);
    return res.data.data;
  },
  async submitGuestEnquiry(payload: {
    fullName: string;
    phone: string;
    email?: string;
    customerType?: "INDIVIDUAL" | "BUSINESS";
    businessName?: string;
    productCategoryName?: string;
    deliveryLocationText?: string;
    requirementMessage: string;
  }): Promise<{ customerId: string; customerCode: string; enquiryNumber: string; status: string }> {
    const res = await apiClient.post<
      ApiResponse<{ customerId: string; customerCode: string; enquiryNumber: string; status: string }>
    >("/customers/guest-enquiry", payload);
    return res.data.data;
  },
};

export const employeesApi = {
  async list(params: { search?: string; department?: string; page?: number; size?: number } = {}): Promise<
    PageResponse<EmployeeSummary>
  > {
    const res = await apiClient.get<ApiResponse<PageResponse<EmployeeSummary>>>("/employees", { params });
    return res.data.data;
  },
  async me(): Promise<EmployeeSummary> {
    const res = await apiClient.get<ApiResponse<EmployeeSummary>>("/employees/me");
    return res.data.data;
  },
  async updateAvailability(id: string, available: boolean): Promise<EmployeeSummary> {
    const res = await apiClient.patch<ApiResponse<EmployeeSummary>>(`/employees/${id}/availability`, { available });
    return res.data.data;
  },
};

export const projectsApi = {
  async showcase(limit = 12): Promise<
    {
      id: string;
      projectCode: string;
      projectName: string;
      projectType: string | null;
      expectedStart: string | null;
      expectedEnd: string | null;
      status: string;
    }[]
  > {
    const res = await apiClient.get<
      ApiResponse<
        {
          id: string;
          projectCode: string;
          projectName: string;
          projectType: string | null;
          expectedStart: string | null;
          expectedEnd: string | null;
          status: string;
        }[]
      >
    >("/projects/showcase", { params: { limit } });
    return res.data.data;
  },
  async list(params: {
    customerId?: string;
    status?: ProjectSummary["status"];
    search?: string;
    page?: number;
    size?: number;
  } = {}): Promise<PageResponse<ProjectSummary>> {
    const res = await apiClient.get<ApiResponse<PageResponse<ProjectSummary>>>("/projects", { params });
    return res.data.data;
  },
  async create(payload: {
    customerId?: string;
    projectName: string;
    projectType?: string;
    siteAddressId?: string;
    siteEngineer?: string;
    sitePhone?: string;
    expectedStart?: string;
    expectedEnd?: string;
    notes?: string;
  }): Promise<ProjectSummary> {
    const res = await apiClient.post<ApiResponse<ProjectSummary>>("/projects", payload);
    return res.data.data;
  },
  async update(
    id: string,
    payload: {
      projectName: string;
      projectType?: string;
      siteAddressId?: string;
      siteEngineer?: string;
      sitePhone?: string;
      expectedStart?: string;
      expectedEnd?: string;
      status: ProjectSummary["status"];
      notes?: string;
    }
  ): Promise<ProjectSummary> {
    const res = await apiClient.put<ApiResponse<ProjectSummary>>(`/projects/${id}`, payload);
    return res.data.data;
  },
};
