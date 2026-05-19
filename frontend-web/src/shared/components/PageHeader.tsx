import type { ReactNode } from "react";

import { Badge } from "@/components/ui/badge";

type PageHeaderProps = {
    badge: string;
    title: string;
    description: string;
    children?: ReactNode;
};

export function PageHeader({
                               badge,
                               title,
                               description,
                               children,
                           }: PageHeaderProps) {
    return (
        <section className="rounded-2xl border bg-card p-6 shadow-sm sm:p-8">
            <div className="max-w-4xl">
                <Badge variant="secondary">{badge}</Badge>

                <h1 className="mt-4 text-3xl font-bold tracking-tight">{title}</h1>

                <p className="mt-3 text-muted-foreground">{description}</p>

                {children && <div className="mt-6">{children}</div>}
            </div>
        </section>
    );
}