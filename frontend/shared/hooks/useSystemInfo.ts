import { useQuery } from "@tanstack/react-query";
import { systemApi } from "@shared/api/systemApi";

export function useSystemHealth() {
  return useQuery({
    queryKey: ["system", "health"],
    queryFn: systemApi.getHealth,
    retry: 1,
    staleTime: 30_000,
  });
}

export function useSystemPublicInfo() {
  return useQuery({
    queryKey: ["system", "public-info"],
    queryFn: systemApi.getPublicInfo,
    retry: 1,
    staleTime: 60_000,
  });
}
