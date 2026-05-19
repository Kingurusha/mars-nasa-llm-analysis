import { Link } from "react-router-dom";
import { ArrowRight, Images } from "lucide-react";

import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import {
    Card,
    CardContent,
    CardFooter,
    CardHeader,
    CardTitle,
} from "@/components/ui/card";
import type { CatalogImage } from "@/features/images/types";
import { CatalogImagePreview } from "@/shared/components/CatalogImagePreview";
import { EmptyState } from "@/shared/components/EmptyState";
import { ErrorState } from "@/shared/components/ErrorState";
import { LoadingGrid } from "@/shared/components/LoadingGrid";

type SimilarImagesSectionProps = {
    images: CatalogImage[];
    isLoading: boolean;
    isError: boolean;
    hasRequestedSimilarImages: boolean;
    onFindSimilarImages: () => void;
    onRetry: () => void;
};

export function SimilarImagesSection({
                                         images,
                                         isLoading,
                                         isError,
                                         hasRequestedSimilarImages,
                                         onFindSimilarImages,
                                         onRetry,
                                     }: SimilarImagesSectionProps) {
    return (
        <section className="space-y-4">
            <div className="flex flex-wrap items-end justify-between gap-3">
                <div>
                    <div className="flex items-center gap-2">
                        <Images className="size-5 text-muted-foreground" />
                        <h2 className="text-xl font-semibold">Similar images</h2>
                    </div>
                    <p className="mt-1 text-sm text-muted-foreground">
                        Image-to-image similarity search is executed only after user action.
                    </p>
                </div>

                {hasRequestedSimilarImages ? (
                    <Badge variant="outline">{images.length} results</Badge>
                ) : (
                    <Button onClick={onFindSimilarImages}>
                        <Images className="mr-2 size-4" />
                        Find similar images
                    </Button>
                )}
            </div>

            {!hasRequestedSimilarImages ? (
                <EmptyState
                    title="Similar images are not loaded yet"
                    description="Click Find similar images to run image-to-image similarity search for the selected record."
                    action={
                        <Button onClick={onFindSimilarImages}>
                            <Images className="mr-2 size-4" />
                            Find similar images
                        </Button>
                    }
                />
            ) : isError ? (
                <ErrorState
                    title="Similar image search failed"
                    description="The application could not load similar images. Check the backend connection and your login session."
                    onAction={onRetry}
                />
            ) : isLoading ? (
                <LoadingGrid items={3} />
            ) : images.length > 0 ? (
                <div className="grid gap-5 sm:grid-cols-2">
                    {images.map((image) => (
                        <Card key={image.id} className="overflow-hidden">
                            <div className="aspect-video bg-muted">
                                <CatalogImagePreview
                                    src={image.imageUrl}
                                    alt={image.title}
                                    className="h-full w-full object-cover"
                                />
                            </div>

                            <CardHeader>
                                <CardTitle className="line-clamp-1 text-base">
                                    {image.title}
                                </CardTitle>
                            </CardHeader>

                            <CardContent className="space-y-3">
                                <div className="flex flex-wrap gap-2">
                                    <Badge variant="secondary">{image.target}</Badge>
                                    <Badge variant="outline">{image.instrument}</Badge>
                                    <Badge variant="outline">
                                        similarity {image.similarityScore.toFixed(2)}
                                    </Badge>
                                </div>

                                <p className="line-clamp-2 text-sm text-muted-foreground">
                                    {image.description}
                                </p>
                            </CardContent>

                            <CardFooter>
                                <Button asChild size="sm" variant="outline" className="w-full">
                                    <Link to={`/images/${image.id}`}>
                                        View details
                                        <ArrowRight className="ml-2 size-4" />
                                    </Link>
                                </Button>
                            </CardFooter>
                        </Card>
                    ))}
                </div>
            ) : (
                <EmptyState
                    title="No similar images found"
                    description="The selected image does not have similar results in the current dataset."
                />
            )}
        </section>
    );
}