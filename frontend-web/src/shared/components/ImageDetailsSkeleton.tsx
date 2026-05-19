import { Card, CardContent, CardHeader } from "@/components/ui/card";
import { Skeleton } from "@/components/ui/skeleton";

export function ImageDetailsSkeleton() {
    return (
        <div className="space-y-6">
            <Skeleton className="h-10 w-40" />

            <div className="grid gap-6 lg:grid-cols-[minmax(0,1.4fr)_minmax(360px,0.8fr)]">
                <Card className="overflow-hidden">
                    <Skeleton className="h-[420px] w-full" />

                    <CardHeader>
                        <Skeleton className="h-7 w-2/3" />
                        <Skeleton className="h-4 w-full" />
                    </CardHeader>
                </Card>

                <Card>
                    <CardHeader>
                        <Skeleton className="h-6 w-40" />
                        <Skeleton className="h-4 w-full" />
                    </CardHeader>

                    <CardContent>
                        <Skeleton className="h-40 w-full" />
                    </CardContent>
                </Card>
            </div>
        </div>
    );
}