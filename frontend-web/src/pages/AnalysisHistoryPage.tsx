import { Link } from "react-router-dom";
import { FileText, Trash2 } from "lucide-react";
import { toast } from "sonner";

import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import {
    Card,
    CardContent,
    CardDescription,
    CardHeader,
    CardTitle,
} from "@/components/ui/card";
import { MetadataTable } from "@/shared/components/MetadataTable";
import { formatDateTime } from "@/shared/lib/formatters";
import { ExportAnalysisRecordMenu } from "@/features/analysis/components/ExportAnalysisRecordMenu";
import { EmptyState } from "@/shared/components/EmptyState";
import { ErrorState } from "@/shared/components/ErrorState";
import {
    useAnalysisRecords,
    useDeleteAnalysisRecord,
} from "@/features/analysis/hooks";

export function AnalysisHistoryPage() {
    const analysisRecordsResult = useAnalysisRecords();
    const deleteAnalysisRecordMutation = useDeleteAnalysisRecord();

    const analysisRecords = analysisRecordsResult.data ?? [];

    async function handleDeleteRecord(recordId: string) {
        try {
            await deleteAnalysisRecordMutation.mutateAsync(recordId);

            toast.success("Analysis record deleted", {
                description: "The saved analytical output was removed.",
            });
        } catch {
            toast.error("Could not delete analysis record", {
                description: "Check the backend connection and your login session.",
            });
        }
    }

    return (
        <div className="space-y-8">
            <section className="rounded-2xl border bg-card p-8 shadow-sm">
                <Badge variant="secondary">Analytical outputs</Badge>

                <h1 className="mt-4 text-3xl font-bold tracking-tight">
                    Review saved image analysis records
                </h1>

                <p className="mt-3 max-w-3xl text-muted-foreground">
                    Analytical output records preserve the generated answer together with
                    the selected image reference, user prompt, model name, generation time,
                    and metadata context.
                </p>
            </section>

            <section>
                <div className="mb-4 flex items-end justify-between">
                    <div>
                        <h2 className="text-xl font-semibold">Analysis history</h2>
                        <p className="text-sm text-muted-foreground">
                            Loaded from your backend analysis history.
                        </p>
                    </div>

                    <Badge variant="outline">{analysisRecords.length} records</Badge>
                </div>

                {analysisRecordsResult.isError ? (
                    <ErrorState
                        title="Analysis history request failed"
                        description="The application could not load saved analysis records. Check the backend connection and your login session."
                        onAction={() => analysisRecordsResult.refetch()}
                    />
                ) : analysisRecordsResult.isLoading ? (
                    <div className="space-y-5">
                        {Array.from({ length: 3 }).map((_, index) => (
                            <Card key={index}>
                                <CardHeader>
                                    <div className="h-6 w-72 animate-pulse rounded bg-muted" />
                                    <div className="h-4 w-48 animate-pulse rounded bg-muted" />
                                </CardHeader>
                                <CardContent>
                                    <div className="h-24 animate-pulse rounded bg-muted" />
                                </CardContent>
                            </Card>
                        ))}
                    </div>
                ) : analysisRecords.length > 0 ? (
                    <div className="space-y-5">
                        {analysisRecords.map((record) => (
                            <Card key={record.id}>
                                <CardHeader>
                                    <div className="flex items-start justify-between gap-4">
                                        <div>
                                            <CardTitle className="flex items-center gap-2">
                                                <FileText className="size-5 text-muted-foreground" />
                                                {record.imageId}
                                            </CardTitle>

                                            <CardDescription>
                                                {record.model} ·{" "}
                                                {formatDateTime(
                                                    record.analyzedAt ??
                                                    record.createdAt
                                                )}
                                                {record.responseTimeMs
                                                    ? ` · ${record.responseTimeMs} ms`
                                                    : ""}
                                            </CardDescription>
                                        </div>

                                        <div className="flex gap-2">
                                            <ExportAnalysisRecordMenu
                                                record={record}
                                                buttonLabel="Export"
                                            />

                                            <Button
                                                variant="outline"
                                                size="icon"
                                                disabled={
                                                    deleteAnalysisRecordMutation.isPending
                                                }
                                                onClick={() =>
                                                    handleDeleteRecord(record.id)
                                                }
                                            >
                                                <Trash2 className="size-4" />
                                            </Button>
                                        </div>
                                    </div>
                                </CardHeader>

                                <CardContent className="grid gap-6 lg:grid-cols-[minmax(0,1fr)_380px]">
                                    <div className="space-y-4">
                                        <div>
                                            <p className="text-sm font-medium">
                                                User prompt
                                            </p>
                                            <p className="mt-1 rounded-lg border bg-muted/40 p-3 text-sm text-muted-foreground">
                                                {record.prompt}
                                            </p>
                                        </div>

                                        <div>
                                            <p className="text-sm font-medium">
                                                Generated answer
                                            </p>
                                            <p className="mt-1 max-w-full whitespace-pre-wrap break-words rounded-lg border bg-muted/40 p-3 text-sm text-muted-foreground">
                                                {record.answer}
                                            </p>
                                        </div>

                                        <Button asChild variant="outline" size="sm">
                                            <Link to={`/images/${record.imageId}`}>
                                                Open image details
                                            </Link>
                                        </Button>
                                    </div>

                                    <div>
                                        <p className="mb-2 text-sm font-medium">
                                            Image metadata
                                        </p>
                                        <div className="rounded-lg border">
                                            <MetadataTable
                                                metadata={record.imageMetadata ?? {}}
                                            />
                                        </div>
                                    </div>
                                </CardContent>
                            </Card>
                        ))}
                    </div>
                ) : (
                    <EmptyState
                        title="No analysis records yet"
                        description="Open an image details page and generate an analysis record."
                    />
                )}
            </section>
        </div>
    );
}