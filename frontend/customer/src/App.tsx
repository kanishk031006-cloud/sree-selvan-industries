import { useEffect } from "react";
import { QueryClient, QueryClientProvider, useQueryClient } from "@tanstack/react-query";
import { BrowserRouter } from "react-router-dom";
import { AUTH_EXPIRED_EVENT, AUTH_LOGOUT_EVENT, AUTH_SESSION_EVENT } from "@shared/api/client";
import { AuthProvider } from "@shared/contexts/AuthContext";
import { PortalUiProvider } from "@shared/contexts/PortalUiContext";
import { CartProvider } from "@/contexts/CartContext";
import { AppRouter } from "@/routes/AppRouter";

function AuthQuerySync() {
  const queryClient = useQueryClient();

  useEffect(() => {
    const handleClear = () => {
      queryClient.clear();
    };
    const handleRefresh = () => {
      void queryClient.invalidateQueries();
    };
    window.addEventListener(AUTH_EXPIRED_EVENT, handleClear);
    window.addEventListener(AUTH_LOGOUT_EVENT, handleClear);
    window.addEventListener(AUTH_SESSION_EVENT, handleRefresh);
    return () => {
      window.removeEventListener(AUTH_EXPIRED_EVENT, handleClear);
      window.removeEventListener(AUTH_LOGOUT_EVENT, handleClear);
      window.removeEventListener(AUTH_SESSION_EVENT, handleRefresh);
    };
  }, [queryClient]);

  return null;
}

const queryClient = new QueryClient({
  defaultOptions: {
    queries: {
      refetchOnWindowFocus: false,
      retry: 1,
    },
  },
});

export function App() {
  return (
    <QueryClientProvider client={queryClient}>
      <AuthQuerySync />
      <AuthProvider>
        <CartProvider>
          <PortalUiProvider>
            <BrowserRouter>
              <AppRouter />
            </BrowserRouter>
          </PortalUiProvider>
        </CartProvider>
      </AuthProvider>
    </QueryClientProvider>
  );
}

export default App;
