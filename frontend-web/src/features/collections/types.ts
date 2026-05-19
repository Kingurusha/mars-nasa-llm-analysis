export type CollectionSummary = {
    id: string;
    name: string;
    description?: string | null;
    imageCount: number;
    createdAt: string;
    updatedAt: string;
};

export type CollectionImage = {
    id: string;
    imageId: string;
    mission?: string | null;
    instrument?: string | null;
    target?: string | null;
    thumbnailUrl?: string | null;
    browseUrl?: string | null;
    imageFileUrl?: string | null;
    addedAt: string;
};

export type CollectionDetails = {
    id: string;
    name: string;
    description?: string | null;
    images: CollectionImage[];
    createdAt: string;
    updatedAt: string;
};

export type CreateCollectionRequest = {
    name: string;
    description?: string;
};

export type UpdateCollectionRequest = {
    name: string;
    description: string;
};

export type AddImageToCollectionRequest = {
    imageId: string;
};