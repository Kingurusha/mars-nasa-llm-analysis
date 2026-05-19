import type { ReactNode } from "react";
import { AlertTriangle } from "lucide-react";

import { Button } from "@/components/ui/button";
import {
    Card,
    CardContent,
    CardDescription,
    CardHeader,
    CardTitle,
} from "@/components/ui/card";

type ErrorStateProps = {
    title: string;
    description: string;
    actionLabel?: string;
    onAction?: () => void;
    action?: ReactNode;
};

export function ErrorState({
                               title,
                               description,
                               actionLabel = "Retry",
                               onAction,
                               action,
                           }: ErrorStateProps) {
    return (
        <Card>
            <CardHeader>
                <div className="mb-2 flex size-10 items-center justify-center rounded-xl bg-destructive/10">
                    <AlertTriangle className="size-5 text-destructive" />
                </div>

                <CardTitle>{title}</CardTitle>
                <CardDescription>{description}</CardDescription>
            </CardHeader>

            {(onAction || action) && (
                <CardContent>
                    {action ?? (
                        <Button variant="outline" onClick={onAction}>
                            {actionLabel}
                        </Button>
                    )}
                </CardContent>
            )}
        </Card>
    );
}