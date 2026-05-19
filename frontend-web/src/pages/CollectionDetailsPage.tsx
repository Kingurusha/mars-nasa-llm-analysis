import { Link, useParams } from "react-router-dom";
import { ArrowLeft, Trash2 } from "lucide-react";
import { toast } from "sonner";

import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import {
    Card,
    CardContent,
    CardDescription,
    CardFooter,
    CardHeader,
    CardTitle,
} from "@/components/ui/card";
import { RenameCollectionDialog } from "@/features/collections/components/RenameCollectionDialog";
import {
    useCollectionDetails,
    useRemoveImageFromCollection,
} from "@/features/collections/useCollections";
import { getCollectionImageFileUrl } from "@/features/images/mappers";
import { CatalogImagePreview } from "@/shared/components/CatalogImagePreview";
import { EmptyState } from "@/shared/components/EmptyState";
import { ErrorState } from "@/shared/components/ErrorState";
import { formatDateTime } from "@/shared/lib/formatters";

export function CollectionDetailsPage() {
    const { collectionId } = useParams();

    const collectionResult = useCollectionDetails(collectionId);
    const removeImageMutation = useRemoveImageFromCollection();

    const collection = collectionResult.data;

    async function handleRemoveImage(imageId: string) {
        if (!collection) {
            return;
        }

        try {
            await removeImageMutation.mutateAsync({
                collectionId: collection.id,
                imageId,
            });

            toast.success("Image removed", {
                description: `"${imageId}" was removed from the collection.`,
            });
        } catch {
            toast.error("Could not remove image", {
                description: "Check the backend connection and your login session.",
            });
        }
    }

    if (collectionResult.isLoading) {
        return (
            <div className="space-y-8">
                <Button asChild variant="outline">
                    <Link to="/collections">
                        <ArrowLeft className="mr-2 size-4" />
                        Back to collections
                    </Link>
                </Button>

                <section className="rounded-2xl border bg-card p-8 shadow-sm">
                    <div className="h-6 w-32 animate-pulse rounded bg-muted" />
                    <div className="mt-4 h-10 w-80 animate-pulse rounded bg-muted" />
                    <div className="mt-3 h-5 w-96 animate-pulse rounded bg-muted" />
                </section>

                <div className="grid gap-5 sm:grid-cols-2 lg:grid-cols-3">
                    {Array.from({ length: 3 }).map((_, index) => (
                        <Card key={index}>
                            <div className="aspect-video animate-pulse bg-muted" />
                            <CardHeader>
                                <div className="h-5 w-2/3 animate-pulse rounded bg-muted" />
                                <div className="h-4 w-1/2 animate-pulse rounded bg-muted" />
                            </CardHeader>
                        </Card>
                    ))}
                </div>
            </div>
        );
    }

    if (collectionResult.isError) {
        return (
            <div className="space-y-4">
                <Button asChild variant="outline">
                    <Link to="/collections">
                        <ArrowLeft className="mr-2 size-4" />
                        Back to collections
                    </Link>
                </Button>

                <ErrorState
                    title="Collection request failed"
                    description="The application could not load this collection. Check the backend connection and your login session."
                    onAction={() => collectionResult.refetch()}
                />
            </div>
        );
    }

    if (!collection) {
        return (
            <div className="space-y-4">
                <Button asChild variant="outline">
                    <Link to="/collections">
                        <ArrowLeft className="mr-2 size-4" />
                        Back to collections
                    </Link>
                </Button>

                <EmptyState
                    title="Collection not found"
                    description="The requested collection does not exist."
                />
            </div>
        );
    }

    return (
        <div className="space-y-8">
            <Button asChild variant="outline">
                <Link to="/collections">
                    <ArrowLeft className="mr-2 size-4" />
                    Back to collections
                </Link>
            </Button>

            <section className="rounded-2xl border bg-card p-8 shadow-sm">
                <Badge variant="secondary">Collection details</Badge>

                <div className="mt-4 flex flex-wrap items-center gap-3">
                    <h1 className="text-3xl font-bold tracking-tight">
                        {collection.name}
                    </h1>

                    <RenameCollectionDialog
                        collectionId={collection.id}
                        currentName={collection.name}
                        currentDescription={collection.description}
                    />
                </div>

                {collection.description && (
                    <p className="mt-3 max-w-3xl text-muted-foreground">
                        {collection.description}
                    </p>
                )}

                <p className="mt-3 text-sm text-muted-foreground">
                    This collection contains {collection.images.length} saved image
                    records. Last updated {formatDateTime(collection.updatedAt)}.
                </p>
            </section>

            <section>
                <div className="mb-4 flex items-end justify-between">
                    <div>
                        <h2 className="text-xl font-semibold">Saved images</h2>
                        <p className="text-sm text-muted-foreground">
                            Images loaded from backend collection details.
                        </p>
                    </div>

                    <Badge variant="outline">{collection.images.length} images</Badge>
                </div>

                {collection.images.length > 0 ? (
                    <div className="grid gap-5 sm:grid-cols-2 lg:grid-cols-3">
                        {collection.images.map((image) => (
                            <Card key={image.id} className="overflow-hidden">
                                <div className="aspect-video bg-muted">
                                    <CatalogImagePreview
                                        src={getCollectionImageFileUrl(image)}
                                        alt={image.imageId}
                                        className="h-full w-full object-cover"
                                    />
                                </div>

                                <CardHeader>
                                    <CardTitle className="line-clamp-1 text-base">
                                        {image.imageId}
                                    </CardTitle>

                                    <CardDescription>
                                        {image.mission ?? "Unknown mission"} ·{" "}
                                        {image.instrument ?? "Unknown instrument"}
                                    </CardDescription>
                                </CardHeader>

                                <CardContent>
                                    <div className="flex flex-wrap gap-2">
                                        <Badge variant="secondary">
                                            {image.target ?? "Unknown target"}
                                        </Badge>
                                        <Badge variant="outline">{image.imageId}</Badge>
                                    </div>

                                    <p className="mt-3 text-xs text-muted-foreground">
                                        Added {formatDateTime(image.addedAt)}
                                    </p>
                                </CardContent>

                                <CardFooter className="flex gap-2">
                                    <Button asChild size="sm" className="flex-1">
                                        <Link to={`/images/${image.imageId}`}>
                                            View details
                                        </Link>
                                    </Button>

                                    <Button
                                        size="sm"
                                        variant="outline"
                                        disabled={removeImageMutation.isPending}
                                        onClick={() =>
                                            handleRemoveImage(image.imageId)
                                        }
                                    >
                                        <Trash2 className="mr-2 size-4" />
                                        Remove
                                    </Button>
                                </CardFooter>
                            </Card>
                        ))}
                    </div>
                ) : (
                    <EmptyState
                        title="No images in this collection"
                        description="Open an image details page and use Add to collection."
                    />
                )}
            </section>
        </div>
    );
}