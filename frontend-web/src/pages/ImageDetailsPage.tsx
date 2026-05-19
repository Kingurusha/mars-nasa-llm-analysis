import { useEffect, useState } from "react";
import { Link, useLocation, useParams } from "react-router-dom";
import { toast } from "sonner";
import {
    ArrowLeft,
    Images,
    Sparkles,
} from "lucide-react";

import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import {
    Card,
    CardContent,
    CardDescription,
    CardHeader,
    CardTitle,
} from "@/components/ui/card";
import { Textarea } from "@/components/ui/textarea";
import { AddToCollectionDialog } from "@/features/collections/components/AddToCollectionDialog";
import { ExportAnalysisRecordMenu } from "@/features/analysis/components/ExportAnalysisRecordMenu";
import {
    useImageDetails,
    useSimilarImages,
} from "@/features/images/hooks";
import { SimilarImagesSection } from "@/features/images/components/SimilarImagesSection";
import { MetadataTable } from "@/shared/components/MetadataTable";
import {
    useCreateImageAnalysis,
    useImageAnalysisRecords,
} from "@/features/analysis/hooks";
import { CatalogImagePreview } from "@/shared/components/CatalogImagePreview";
import { EmptyState } from "@/shared/components/EmptyState";
import { ErrorState } from "@/shared/components/ErrorState";
import { ImageDetailsSkeleton } from "@/shared/components/ImageDetailsSkeleton";

export function ImageDetailsPage() {
    const { imageId } = useParams();
    const location = useLocation();
    const [similarRequest, setSimilarRequest] = useState(() => ({
        imageId: imageId ?? "",
        requested: location.hash === "#similar-images",
    }));

    const shouldLoadSimilarImages =
        similarRequest.imageId === imageId
            ? similarRequest.requested
            : location.hash === "#similar-images";

    const imageDetailsResult = useImageDetails(imageId);
    const similarImagesResult = useSimilarImages(imageId, {
        enabled: shouldLoadSimilarImages,
        limit: 5,
    });

    const image = imageDetailsResult.data;
    const similarImages = similarImagesResult.data ?? [];
    function handleFindSimilarImages() {
        setSimilarRequest({
            imageId: imageId ?? "",
            requested: true,
        });

        window.setTimeout(() => {
            document
                .getElementById("similar-images")
                ?.scrollIntoView({ behavior: "smooth", block: "start" });
        }, 0);
    }

    useEffect(() => {
        if (location.hash !== "#similar-images") {
            return;
        }

        if (!similarImagesResult.isLoading) {
            document
                .getElementById("similar-images")
                ?.scrollIntoView({ behavior: "smooth", block: "start" });
        }
    }, [location.hash, similarImagesResult.isLoading]);

    const createImageAnalysisMutation = useCreateImageAnalysis();
    const imageAnalysisRecordsResult = useImageAnalysisRecords(image?.id);
    const [analysisPrompt, setAnalysisPrompt] = useState("");
    const [latestAnalysisAnswer, setLatestAnalysisAnswer] = useState("");

    const imageAnalysisRecords = imageAnalysisRecordsResult.data ?? [];
    const latestAnalysisRecord = imageAnalysisRecords[0];

    if (imageDetailsResult.isLoading) {
        return <ImageDetailsSkeleton />;
    }
    if (imageDetailsResult.isError) {
        return (
            <div className="space-y-4">
                <Button asChild variant="outline">
                    <Link to="/search">
                        <ArrowLeft className="mr-2 size-4" />
                        Back to search
                    </Link>
                </Button>

                <ErrorState
                    title="Image request failed"
                    description="The application could not load image details. Check the backend connection and your login session."
                    onAction={() => imageDetailsResult.refetch()}
                />
            </div>
        );
    }
    if (!image) {
        return (
            <div className="space-y-4">
                <Button asChild variant="outline">
                    <Link to="/search">
                        <ArrowLeft className="mr-2 size-4" />
                        Back to search
                    </Link>
                </Button>

                <EmptyState
                    title="Image not found"
                    description="The requested image does not exist in the current catalog dataset."
                />
            </div>
        );
    }
    async function handleAnalyzeImage() {
        if (!image) {
            return;
        }

        const prompt =
            analysisPrompt.trim() ||
            "Provide a concise visual interpretation of this planetary image.";

        try {
            const analysisRecord = await createImageAnalysisMutation.mutateAsync({
                imageId: image.id,
                prompt,
            });

            setLatestAnalysisAnswer(analysisRecord.answer);

            toast.success("Analysis record created", {
                description: "The generated output was saved to analysis history.",
            });
        } catch {
            toast.error("Analysis request failed", {
                description: "Check the backend connection and your login session.",
            });
        }
    }
    return (
        <div className="space-y-6">
            <Button asChild variant="outline">
                <Link to="/search">
                    <ArrowLeft className="mr-2 size-4" />
                    Back to search
                </Link>
            </Button>

            <div className="grid gap-6 lg:grid-cols-[minmax(0,1.4fr)_minmax(360px,0.8fr)]">
                <section className="space-y-6">
                    <Card className="overflow-hidden">
                        <div className="bg-muted">
                            <CatalogImagePreview
                                src={image.imageUrl}
                                alt={image.title}
                                className="max-h-[620px] w-full object-contain"
                            />
                        </div>

                        <CardHeader>
                            <div className="flex flex-wrap gap-2">
                                <Badge variant="secondary">{image.target}</Badge>
                                <Badge variant="outline">{image.instrument}</Badge>
                                <Badge variant="outline">
                                    score {image.similarityScore.toFixed(2)}
                                </Badge>
                            </div>

                            <CardTitle className="text-2xl">{image.title}</CardTitle>
                            <CardDescription>{image.description}</CardDescription>
                        </CardHeader>
                    </Card>

                    <Card>
                        <CardHeader>
                            <CardTitle>LLM-based image analysis</CardTitle>
                            <CardDescription>
                                Generate and save a visual interpretation for the selected image.
                            </CardDescription>
                        </CardHeader>

                        <CardContent className="space-y-4">
                            <Textarea
                                value={analysisPrompt}
                                onChange={(event) => setAnalysisPrompt(event.target.value)}
                                placeholder="Ask a question about this image, for example: What geological structures are visible?"
                                rows={4}
                            />

                            <div className="flex flex-wrap gap-3">
                                <Button
                                    onClick={handleAnalyzeImage}
                                    disabled={createImageAnalysisMutation.isPending}
                                >
                                    <Sparkles className="mr-2 size-4" />
                                    {createImageAnalysisMutation.isPending ? "Analyzing..." : "Analyze image"}
                                </Button>

                                <ExportAnalysisRecordMenu record={latestAnalysisRecord} />
                            </div>

                            <div className="rounded-xl border bg-muted/40 p-4">
                                <p className="text-sm font-medium">Latest analysis output</p>

                                {latestAnalysisAnswer ? (
                                    <p className="mt-3 max-w-full whitespace-pre-wrap break-words rounded-lg border bg-muted/40 p-4 text-sm text-muted-foreground">
                                        {latestAnalysisAnswer}
                                    </p>
                                ) : (
                                    <p className="mt-2 text-sm text-muted-foreground">
                                        No analysis generated in this session yet. Use the textarea above and
                                        click Analyze image.
                                    </p>
                                )}
                            </div>
                            {createImageAnalysisMutation.isError && (
                                <div className="rounded-xl border border-destructive/30 bg-destructive/5 p-4">
                                    <p className="text-sm font-medium text-destructive">
                                        Analysis request failed
                                    </p>
                                    <p className="mt-2 text-sm text-muted-foreground">
                                        The application could not create an image analysis. Check the backend
                                        connection and your login session.
                                    </p>
                                </div>
                            )}
                            <div className="rounded-xl border p-4">
                                <p className="text-sm font-medium">Saved analysis records</p>
                                <p className="mt-2 text-sm text-muted-foreground">
                                    This image has {imageAnalysisRecords.length} saved analysis record
                                    {imageAnalysisRecords.length === 1 ? "" : "s"}.
                                </p>
                            </div>
                        </CardContent>
                    </Card>
                </section>

                <aside className="space-y-6">
                    <Card>
                        <CardHeader>
                            <CardTitle>Available actions</CardTitle>
                            <CardDescription>
                                Actions connected to the selected image record.
                            </CardDescription>
                        </CardHeader>

                        <CardContent className="grid gap-3">
                            <Button
                                variant="outline"
                                className="justify-start"
                                onClick={handleFindSimilarImages}
                            >
                                <Images className="mr-2 size-4" />
                                Find similar images
                            </Button>

                            <AddToCollectionDialog imageId={image.id} />


                        </CardContent>
                    </Card>

                    <Card>
                        <CardHeader>
                            <CardTitle>Metadata</CardTitle>
                            <CardDescription>
                                Structured context associated with the selected archive image.
                            </CardDescription>
                        </CardHeader>

                        <CardContent>
                            <MetadataTable metadata={image.metadata} />
                        </CardContent>
                    </Card>
                </aside>
            </div>
            <div id="similar-images">
                <SimilarImagesSection
                    images={similarImages}
                    isLoading={similarImagesResult.isLoading}
                    isError={similarImagesResult.isError}
                    hasRequestedSimilarImages={shouldLoadSimilarImages}
                    onFindSimilarImages={handleFindSimilarImages}
                    onRetry={() => similarImagesResult.refetch()}
                />
            </div>
        </div>
    );
}