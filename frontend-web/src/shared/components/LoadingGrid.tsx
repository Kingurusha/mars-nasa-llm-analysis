import { Card, CardContent, CardHeader } from "@/components/ui/card";
import { Skeleton } from "@/components/ui/skeleton";

type LoadingGridProps = {
    items?: number;
};

export function LoadingGrid({ items = 3 }: LoadingGridProps) {
    return (
        <div className="grid gap-5 sm:grid-cols-2 lg:grid-cols-3">
            {Array.from({ length: items }).map((_, index) => (
                <Card key={index} className="overflow-hidden">
                    <Skeleton className="aspect-video w-full" />

                    <CardHeader>
                        <Skeleton className="h-5 w-2/3" />
                        <Skeleton className="h-4 w-1/2" />
                    </CardHeader>

                    <CardContent>
                        <Skeleton className="h-16 w-full" />
                    </CardContent>
                </Card>
            ))}
        </div>
    );
}