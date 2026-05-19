import { Link } from "react-router-dom";
import { FolderOpen, Plus, Trash2 } from "lucide-react";
import { useState } from "react";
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
import { Input } from "@/components/ui/input";
import { RenameCollectionDialog } from "@/features/collections/components/RenameCollectionDialog";
import {
    useCollections,
    useCreateCollection,
    useDeleteCollection,
} from "@/features/collections/useCollections";
import { EmptyState } from "@/shared/components/EmptyState";
import { ErrorState } from "@/shared/components/ErrorState";
import { ApiError } from "@/shared/api/client";

export function CollectionsPage() {
    const collectionsResult = useCollections();
    const createCollectionMutation = useCreateCollection();
    const deleteCollectionMutation = useDeleteCollection();

    const collections = collectionsResult.data ?? [];

    const [collectionName, setCollectionName] = useState("");
    const [collectionDescription, setCollectionDescription] = useState("");

    async function handleCreateCollection() {
        const trimmedName = collectionName.trim();
        const trimmedDescription = collectionDescription.trim();

        if (!trimmedName) {
            toast.error("Collection name is required");
            return;
        }

        const alreadyExists = collections.some(
            (collection) =>
                collection.name.trim().toLowerCase() === trimmedName.toLowerCase()
        );

        if (alreadyExists) {
            toast.error("Collection already exists", {
                description: `A collection named "${trimmedName}" already exists.`,
            });
            return;
        }

        try {
            await createCollectionMutation.mutateAsync({
                name: trimmedName,
                description: trimmedDescription,
            });

            setCollectionName("");
            setCollectionDescription("");

            toast.success("Collection created", {
                description: `"${trimmedName}" is ready to use.`,
            });
        } catch (error) {
            const message =
                error instanceof ApiError
                    ? error.message
                    : "Could not create collection";

            toast.error(message);
        }
    }

    async function handleDeleteCollection(collectionId: string, collectionName: string) {
        try {
            await deleteCollectionMutation.mutateAsync(collectionId);

            toast.success("Collection deleted", {
                description: `"${collectionName}" was removed.`,
            });
        } catch (error) {
            const message =
                error instanceof ApiError
                    ? error.message
                    : "Could not delete collection";

            toast.error(message);
        }
    }

    return (
        <div className="space-y-8">
            <section className="rounded-2xl border bg-card p-8 shadow-sm">
                <div className="max-w-3xl">
                    <Badge variant="secondary">Curated collections</Badge>

                    <h1 className="mt-4 text-3xl font-bold tracking-tight">
                        Manage saved planetary image collections
                    </h1>

                    <p className="mt-3 text-muted-foreground">
                        Collections are stored in the backend and are linked to your
                        account.
                    </p>

                    <div className="mt-6 grid gap-3 md:grid-cols-[minmax(0,1fr)_minmax(0,1fr)_auto]">
                        <Input
                            value={collectionName}
                            onChange={(event) => setCollectionName(event.target.value)}
                            placeholder="Collection name"
                            disabled={createCollectionMutation.isPending}
                        />

                        <Input
                            value={collectionDescription}
                            onChange={(event) =>
                                setCollectionDescription(event.target.value)
                            }
                            placeholder="Optional description"
                            disabled={createCollectionMutation.isPending}
                        />

                        <Button
                            onClick={handleCreateCollection}
                            disabled={createCollectionMutation.isPending}
                        >
                            <Plus className="mr-2 size-4" />
                            {createCollectionMutation.isPending ? "Creating..." : "Create"}
                        </Button>
                    </div>
                </div>
            </section>

            <section>
                <div className="mb-4 flex items-end justify-between">
                    <div>
                        <h2 className="text-xl font-semibold">Your collections</h2>
                        <p className="text-sm text-muted-foreground">
                            Loaded from the backend collections API.
                        </p>
                    </div>

                    <Badge variant="outline">{collections.length} collections</Badge>
                </div>

                {collectionsResult.isError ? (
                    <ErrorState
                        title="Collections request failed"
                        description="The application could not load your collections. Check the backend connection and your login session."
                        onAction={() => collectionsResult.refetch()}
                    />
                ) : collectionsResult.isLoading ? (
                    <div className="grid gap-5 sm:grid-cols-2 lg:grid-cols-3">
                        {Array.from({ length: 3 }).map((_, index) => (
                            <Card key={index}>
                                <CardHeader>
                                    <div className="h-6 w-2/3 animate-pulse rounded bg-muted" />
                                    <div className="h-4 w-1/2 animate-pulse rounded bg-muted" />
                                </CardHeader>
                                <CardContent>
                                    <div className="h-10 animate-pulse rounded bg-muted" />
                                </CardContent>
                            </Card>
                        ))}
                    </div>
                ) : collections.length > 0 ? (
                    <div className="grid gap-5 sm:grid-cols-2 lg:grid-cols-3">
                        {collections.map((collection) => (
                            <Card key={collection.id}>
                                <CardHeader>
                                    <CardTitle className="line-clamp-1">
                                        {collection.name}
                                    </CardTitle>

                                    <CardDescription>
                                        {collection.imageCount} saved images
                                        {collection.description
                                            ? ` · ${collection.description}`
                                            : ""}
                                    </CardDescription>
                                </CardHeader>

                                <CardContent className="flex gap-2">
                                    <Button asChild className="flex-1">
                                        <Link to={`/collections/${collection.id}`}>
                                            <FolderOpen className="mr-2 size-4" />
                                            Open
                                        </Link>
                                    </Button>

                                    <RenameCollectionDialog
                                        collectionId={collection.id}
                                        currentName={collection.name}
                                        currentDescription={collection.description}
                                    />

                                    <Button
                                        variant="outline"
                                        size="icon"
                                        disabled={deleteCollectionMutation.isPending}
                                        onClick={() =>
                                            handleDeleteCollection(
                                                collection.id,
                                                collection.name
                                            )
                                        }
                                    >
                                        <Trash2 className="size-4" />
                                    </Button>
                                </CardContent>
                            </Card>
                        ))}
                    </div>
                ) : (
                    <EmptyState
                        title="No collections yet"
                        description="Create a collection to save selected planetary images."
                    />
                )}
            </section>
        </div>
    );
}