import { Link } from "react-router-dom";
import { Home } from "lucide-react";

import { Button } from "@/components/ui/button";
import { EmptyState } from "@/shared/components/EmptyState";

export function NotFoundPage() {
    return (
        <div className="flex min-h-[60vh] items-center justify-center">
            <div className="w-full max-w-xl">
                <EmptyState
                    title="Page not found"
                    description="The requested page does not exist or has been moved."
                    action={
                        <Button asChild>
                            <Link to="/search">
                                <Home className="mr-2 size-4" />
                                Back to search
                            </Link>
                        </Button>
                    }
                />
            </div>
        </div>
    );
}