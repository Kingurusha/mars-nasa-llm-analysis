import { QueryClientProvider } from "@tanstack/react-query";
import { Toaster } from "sonner";
import type { ReactNode } from "react";

import { AuthProvider } from "@/features/auth/AuthContext";
import { queryClient } from "./query-client";

type ProvidersProps = {
    children: ReactNode;
};

export function Providers({ children }: ProvidersProps) {
    return (
        <QueryClientProvider client={queryClient}>
            <AuthProvider>
                {children}
                <Toaster richColors position="bottom-right" />
            </AuthProvider>
        </QueryClientProvider>
    );
}