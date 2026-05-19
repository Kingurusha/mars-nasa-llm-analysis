import type { ReactNode } from "react";
import { SearchX } from "lucide-react";

import {
    Card,
    CardContent,
    CardDescription,
    CardHeader,
    CardTitle,
} from "@/components/ui/card";

type EmptyStateProps = {
    title: string;
    description: string;
    action?: ReactNode;
};

export function EmptyState({ title, description, action }: EmptyStateProps) {
    return (
        <Card>
            <CardHeader>
                <div className="mb-2 flex size-10 items-center justify-center rounded-xl bg-muted">
                    <SearchX className="size-5 text-muted-foreground" />
                </div>

                <CardTitle>{title}</CardTitle>

                <CardDescription>{description}</CardDescription>
            </CardHeader>

            {action && <CardContent>{action}</CardContent>}
        </Card>
    );
}