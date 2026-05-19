import { useState } from "react";
import { Pencil } from "lucide-react";
import { toast } from "sonner";

import { Button } from "@/components/ui/button";
import {
    Dialog,
    DialogContent,
    DialogDescription,
    DialogHeader,
    DialogTitle,
} from "@/components/ui/dialog";
import { Input } from "@/components/ui/input";
import { ApiError } from "@/shared/api/client";
import { useUpdateCollection } from "@/features/collections/useCollections";

type RenameCollectionDialogProps = {
    collectionId: string;
    currentName: string;
    currentDescription?: string | null;
};

export function RenameCollectionDialog({
                                           collectionId,
                                           currentName,
                                           currentDescription,
                                       }: RenameCollectionDialogProps) {
    const updateCollectionMutation = useUpdateCollection(collectionId);

    const [open, setOpen] = useState(false);
    const [name, setName] = useState(currentName);
    const [description, setDescription] = useState(currentDescription ?? "");

    function handleOpenChange(nextOpen: boolean) {
        if (nextOpen) {
            setName(currentName);
            setDescription(currentDescription ?? "");
        }

        setOpen(nextOpen);
    }

    const trimmedName = name.trim();
    const trimmedDescription = description.trim();

    const canSave =
        trimmedName.length > 0 &&
        (trimmedName !== currentName ||
            trimmedDescription !== (currentDescription ?? ""));

    async function handleSaveCollection() {
        if (!canSave) {
            return;
        }

        try {
            await updateCollectionMutation.mutateAsync({
                name: trimmedName,
                description: trimmedDescription,
            });

            setOpen(false);

            toast.success("Collection updated", {
                description: `"${trimmedName}" was updated.`,
            });
        } catch (error) {
            const message =
                error instanceof ApiError
                    ? error.message
                    : "Could not update collection";

            toast.error(message);
        }
    }

    return (
        <>
            <Button variant="outline" size="icon" onClick={() => setOpen(true)}>
                <Pencil className="size-4" />
            </Button>

            <Dialog open={open} onOpenChange={handleOpenChange}>
                <DialogContent>
                    <DialogHeader>
                        <DialogTitle>Edit collection</DialogTitle>
                        <DialogDescription>
                            Update the name and description of this collection.
                        </DialogDescription>
                    </DialogHeader>

                    <div className="space-y-4">
                        <div className="space-y-2">
                            <p className="text-sm font-medium">Collection name</p>

                            <Input
                                value={name}
                                onChange={(event) => setName(event.target.value)}
                                placeholder="Example: Interesting Martian terrain"
                                disabled={updateCollectionMutation.isPending}
                            />
                        </div>

                        <div className="space-y-2">
                            <p className="text-sm font-medium">Description</p>

                            <Input
                                value={description}
                                onChange={(event) =>
                                    setDescription(event.target.value)
                                }
                                placeholder="Optional collection description"
                                disabled={updateCollectionMutation.isPending}
                            />
                        </div>

                        <div className="flex justify-end gap-2">
                            <Button
                                variant="outline"
                                onClick={() => setOpen(false)}
                                disabled={updateCollectionMutation.isPending}
                            >
                                Cancel
                            </Button>

                            <Button
                                disabled={!canSave || updateCollectionMutation.isPending}
                                onClick={handleSaveCollection}
                            >
                                {updateCollectionMutation.isPending
                                    ? "Saving..."
                                    : "Save changes"}
                            </Button>
                        </div>
                    </div>
                </DialogContent>
            </Dialog>
        </>
    );
}