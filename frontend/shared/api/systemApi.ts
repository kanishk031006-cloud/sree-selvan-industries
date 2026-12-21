import { apiClient } from "@shared/api/client";
import type {
  ApiResponse,
  SystemHealthData,
  SystemPublicInfoData,
} from "@shared/types/api";

export const systemApi = {
  getHealth: async (): Promise<SystemHealthData> => {
    const response = await apiClient.get<ApiResponse<SystemHealthData>>(
      "/system/health"
    );
    return response.data.data;
  },

  getPublicInfo: async (): Promise<SystemPublicInfoData> => {
    const response = await apiClient.get<ApiResponse<SystemPublicInfoData>>(
      "/system/public-info"
    );
    return response.data.data;
  },
};
