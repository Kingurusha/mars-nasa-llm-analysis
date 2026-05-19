import { useState } from "react";
import { Plus } from "lucide-react";
import { toast } from "sonner";

import { Button } from "@/components/ui/button";
import {
    Dialog,
    DialogContent,
    DialogDescription,
    DialogHeader,
    DialogTitle,
} from "@/components/ui/dialog";
import {
    Select,
    SelectContent,
    SelectItem,
    SelectTrigger,
} from "@/components/ui/select";
import { ApiError } from "@/shared/api/client";
import {
    useAddImageToCollection,
    useCollections,
} from "@/features/collections/useCollections";

type AddToCollectionDialogProps = {
    imageId: string;
};

export function AddToCollectionDialog({ imageId }: AddToCollectionDialogProps) {
    const collectionsResult = useCollections();
    const addImageToCollectionMutation = useAddImageToCollection();

    const collections = collectionsResult.data ?? [];

    const [open, setOpen] = useState(false);
    const [selectedCollectionId, setSelectedCollectionId] = useState("");

    const selectedCollection = collections.find(
        (collection) => collection.id === selectedCollectionId
    );

    async function handleAddToCollection() {
        if (!selectedCollectionId || !selectedCollection) {
            return;
        }

        try {
            await addImageToCollectionMutation.mutateAsync({
                collectionId: selectedCollectionId,
                request: {
                    imageId,
                },
            });

            toast.success("Image added to collection", {
                description: `Saved to "${selectedCollection.name}".`,
            });

            setOpen(false);
        } catch (error) {
            if (error instanceof ApiError && error.status === 409) {
                toast.error("Image is already in this collection");
                return;
            }

            const message =
                error instanceof ApiError
                    ? error.message
                    : "Could not add image to collection";

            toast.error(message);
        }
    }

    function handleOpenChange(nextOpen: boolean) {
        setOpen(nextOpen);

        if (!nextOpen) {
            setSelectedCollectionId("");
        }
    }

    return (
        <>
            <Button
                variant="outline"
                className="justify-start"
                onClick={() => setOpen(true)}
            >
                <Plus className="mr-2 size-4" />
                Add to collection
            </Button>

            <Dialog open={open} onOpenChange={handleOpenChange}>
                <DialogContent>
                    <DialogHeader>
                        <DialogTitle>Add image to collection</DialogTitle>
                        <DialogDescription>
                            Select a backend collection where this planetary image should
                            be saved.
                        </DialogDescription>
                    </DialogHeader>

                    <div className="space-y-4">
                        {collectionsResult.isLoading ? (
                            <p className="text-sm text-muted-foreground">
                                Loading collections...
                            </p>
                        ) : collectionsResult.isError ? (
                            <p className="text-sm text-destructive">
                                Could not load collections.
                            </p>
                        ) : collections.length > 0 ? (
                            <>
                                <div className="space-y-2">
                                    <p className="text-sm font-medium">Collection</p>

                                    <Select
                                        value={selectedCollectionId}
                                        onValueChange={(value) =>
                                            setSelectedCollectionId(value ?? "")
                                        }
                                    >
                                        <SelectTrigger>
                                            <span className="truncate">
                                                {selectedCollection
                                                    ? selectedCollection.name
                                                    : "Select collection"}
                                            </span>
                                        </SelectTrigger>

                                        <SelectContent>
                                            {collections.map((collection) => (
                                                <SelectItem
                                                    key={collection.id}
                                                    value={collection.id}
                                                >
                                                    {collection.name}
                                                </SelectItem>
                                            ))}
                                        </SelectContent>
                                    </Select>
                                </div>

                                <div className="flex justify-end gap-2">
                                    <Button
                                        variant="outline"
                                        onClick={() => setOpen(false)}
                                        disabled={addImageToCollectionMutation.isPending}
                                    >
                                        Close
                                    </Button>

                                    <Button
                                        disabled={
                                            !selectedCollectionId ||
                                            addImageToCollectionMutation.isPending
                                        }
                                        onClick={handleAddToCollection}
                                    >
                                        {addImageToCollectionMutation.isPending
                                            ? "Adding..."
                                            : "Add image"}
                                    </Button>
                                </div>
                            </>
                        ) : (
                            <p className="text-sm text-muted-foreground">
                                No collections exist yet. Open the Collections page and
                                create one before saving images.
                            </p>
                        )}
                    </div>
                </DialogContent>
            </Dialog>
        </>
    );
}