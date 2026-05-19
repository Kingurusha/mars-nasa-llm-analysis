import { Navigate, Outlet } from "react-router-dom";

import { useAuth } from "@/features/auth/hooks";
import { Skeleton } from "@/components/ui/skeleton";

export function PublicOnlyRoute() {
    const { isAuthenticated, isLoading } = useAuth();

    if (isLoading) {
        return (
            <div className="mx-auto flex min-h-screen max-w-7xl items-center justify-center px-6">
                <div className="w-full max-w-md space-y-4">
                    <Skeleton className="h-10 w-2/3" />
                    <Skeleton className="h-24 w-full" />
                    <Skeleton className="h-10 w-full" />
                </div>
            </div>
        );
    }

    if (isAuthenticated) {
        return <Navigate to="/search" replace />;
    }

    return <Outlet />;
}