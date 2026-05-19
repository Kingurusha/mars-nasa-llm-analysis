import type { ReactNode } from "react";
import { Link } from "react-router-dom";

type AuthPageLayoutProps = {
    title: string;
    description: string;
    children: ReactNode;
};

export function AuthPageLayout({
                                   title,
                                   description,
                                   children,
                               }: AuthPageLayoutProps) {
    return (
        <div className="flex min-h-screen items-center justify-center bg-background px-6 py-12 text-foreground">
            <div className="w-full max-w-md">
                <Link to="/login" className="mb-8 flex items-center gap-3">
                    <img
                        src="/logo.png"
                        alt="Planetary Image Catalog logo"
                        className="h-12 w-12 object-contain"
                    />

                    <div>
                        <p className="text-sm font-semibold leading-none">
                            Planetary Image Catalog
                        </p>
                        <p className="mt-1 text-xs text-muted-foreground">
                            Semantic search and image analysis
                        </p>
                    </div>
                </Link>

                <div className="rounded-xl border bg-card p-8 shadow-sm">
                    <div className="mb-6">
                        <h1 className="text-2xl font-semibold tracking-tight">
                            {title}
                        </h1>
                        <p className="mt-2 text-sm text-muted-foreground">
                            {description}
                        </p>
                    </div>

                    {children}
                </div>
            </div>
        </div>
    );
}