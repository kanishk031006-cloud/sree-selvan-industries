import { useEffect } from "react";
import { QueryClient, QueryClientProvider, useQueryClient } from "@tanstack/react-query";
import { BrowserRouter } from "react-router-dom";
import { AUTH_EXPIRED_EVENT, AUTH_LOGOUT_EVENT, AUTH_SESSION_EVENT } from "@/api/client";
import { AuthProvider } from "@/contexts/AuthContext";
import { CartProvider } from "@/contexts/CartContext";
import { PortalUiProvider } from "@/contexts/PortalUiContext";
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
