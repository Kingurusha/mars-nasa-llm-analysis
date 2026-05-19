import { Link } from "react-router-dom";
import { Images } from "lucide-react";
import { useMemo, useState } from "react";

import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import {
    Card,
    CardContent,
    CardDescription,
    CardHeader,
    CardTitle,
} from "@/components/ui/card";
import {
    Select,
    SelectContent,
    SelectItem,
    SelectTrigger,
} from "@/components/ui/select";
import {
    useCollectionDetails,
    useCollections,
} from "@/features/collections/useCollections";
import type {
    CollectionDetails,
    CollectionImage,
    CollectionSummary,
} from "@/features/collections/types";
import { getCollectionImageFileUrl } from "@/features/images/mappers";
import { CatalogImagePreview } from "@/shared/components/CatalogImagePreview";
import { EmptyState } from "@/shared/components/EmptyState";
import { ErrorState } from "@/shared/components/ErrorState";

const EMPTY_VALUE = "none";

type CollectionComparison = {
    commonImageIds: string[];
    leftOnlyImageIds: string[];
    rightOnlyImageIds: string[];
};

export function CompareCollectionsPage() {
    const collectionsResult = useCollections();

    const collections = collectionsResult.data ?? [];

    const [leftCollectionId, setLeftCollectionId] = useState(EMPTY_VALUE);
    const [rightCollectionId, setRightCollectionId] = useState(EMPTY_VALUE);

    const leftDetailsResult = useCollectionDetails(
        leftCollectionId === EMPTY_VALUE ? undefined : leftCollectionId
    );

    const rightDetailsResult = useCollectionDetails(
        rightCollectionId === EMPTY_VALUE ? undefined : rightCollectionId
    );

    const leftCollection = leftDetailsResult.data;
    const rightCollection = rightDetailsResult.data;

    const comparison = useMemo<CollectionComparison | undefined>(() => {
        if (!leftCollection || !rightCollection) {
            return undefined;
        }

        const leftImageIds = leftCollection.images.map((image) => image.imageId);
        const rightImageIds = rightCollection.images.map((image) => image.imageId);

        const leftIds = new Set(leftImageIds);
        const rightIds = new Set(rightImageIds);

        return {
            commonImageIds: leftImageIds.filter((imageId) => rightIds.has(imageId)),
            leftOnlyImageIds: leftImageIds.filter(
                (imageId) => !rightIds.has(imageId)
            ),
            rightOnlyImageIds: rightImageIds.filter(
                (imageId) => !leftIds.has(imageId)
            ),
        };
    }, [leftCollection, rightCollection]);

    function handleLeftCollectionChange(value: string | null) {
        setLeftCollectionId(value ?? EMPTY_VALUE);
    }

    function handleRightCollectionChange(value: string | null) {
        setRightCollectionId(value ?? EMPTY_VALUE);
    }

    const isDetailsLoading =
        leftDetailsResult.isLoading || rightDetailsResult.isLoading;

    const isDetailsError = leftDetailsResult.isError || rightDetailsResult.isError;

    return (
        <div className="space-y-8">
            <section className="rounded-2xl border bg-card p-8 shadow-sm">
                <Badge variant="secondary">Collection comparison</Badge>

                <h1 className="mt-4 text-3xl font-bold tracking-tight">
                    Compare curated planetary image collections
                </h1>

                <p className="mt-3 max-w-3xl text-muted-foreground">
                    Select two backend collections to compare their saved images,
                    identify shared records, and inspect unique items.
                </p>

                <div className="mt-6 grid gap-4 md:grid-cols-2">
                    <CollectionSelect
                        label="First collection"
                        value={leftCollectionId}
                        onValueChange={handleLeftCollectionChange}
                        collections={collections}
                        disabled={collectionsResult.isLoading}
                    />

                    <CollectionSelect
                        label="Second collection"
                        value={rightCollectionId}
                        onValueChange={handleRightCollectionChange}
                        collections={collections}
                        disabled={collectionsResult.isLoading}
                    />
                </div>
            </section>

            {collectionsResult.isError ? (
                <ErrorState
                    title="Collections request failed"
                    description="The application could not load your collections. Check the backend connection and your login session."
                    onAction={() => collectionsResult.refetch()}
                />
            ) : isDetailsError ? (
                <ErrorState
                    title="Collection details request failed"
                    description="The application could not load one of the selected collections."
                    onAction={() => {
                        leftDetailsResult.refetch();
                        rightDetailsResult.refetch();
                    }}
                />
            ) : isDetailsLoading ? (
                <div className="grid gap-5 md:grid-cols-4">
                    {Array.from({ length: 4 }).map((_, index) => (
                        <Card key={index}>
                            <CardHeader>
                                <div className="h-4 w-24 animate-pulse rounded bg-muted" />
                                <div className="h-8 w-16 animate-pulse rounded bg-muted" />
                            </CardHeader>
                        </Card>
                    ))}
                </div>
            ) : !leftCollection || !rightCollection || !comparison ? (
                <EmptyState
                    title="Select two collections"
                    description="Create at least two collections and choose them above to see a side-by-side comparison."
                />
            ) : (
                <CollectionsComparisonContent
                    leftCollection={leftCollection}
                    rightCollection={rightCollection}
                    comparison={comparison}
                />
            )}
        </div>
    );
}

type CollectionSelectProps = {
    label: string;
    value: string;
    onValueChange: (value: string | null) => void;
    collections: CollectionSummary[];
    disabled?: boolean;
};

function CollectionSelect({
                              label,
                              value,
                              onValueChange,
                              collections,
                              disabled,
                          }: CollectionSelectProps) {
    const selectedCollection = collections.find(
        (collection) => collection.id === value
    );

    return (
        <div className="space-y-2">
            <p className="text-sm font-medium">{label}</p>

            <Select
                value={value}
                disabled={disabled}
                onValueChange={(nextValue) =>
                    onValueChange(nextValue ?? EMPTY_VALUE)
                }
            >
                <SelectTrigger>
                    <span className="truncate">
                        {selectedCollection
                            ? selectedCollection.name
                            : "No collection selected"}
                    </span>
                </SelectTrigger>

                <SelectContent>
                    <SelectItem value={EMPTY_VALUE}>
                        No collection selected
                    </SelectItem>

                    {collections.map((collection) => (
                        <SelectItem key={collection.id} value={collection.id}>
                            {collection.name}
                        </SelectItem>
                    ))}
                </SelectContent>
            </Select>
        </div>
    );
}

type CollectionsComparisonContentProps = {
    leftCollection: CollectionDetails;
    rightCollection: CollectionDetails;
    comparison: CollectionComparison;
};

function CollectionsComparisonContent({
                                          leftCollection,
                                          rightCollection,
                                          comparison,
                                      }: CollectionsComparisonContentProps) {
    return (
        <>
            <section className="grid gap-5 md:grid-cols-4">
                <SummaryCard
                    title="Images in first"
                    value={leftCollection.images.length}
                />

                <SummaryCard
                    title="Images in second"
                    value={rightCollection.images.length}
                />

                <SummaryCard
                    title="Common images"
                    value={comparison.commonImageIds.length}
                />

                <SummaryCard
                    title="Unique total"
                    value={
                        comparison.leftOnlyImageIds.length +
                        comparison.rightOnlyImageIds.length
                    }
                />
            </section>

            <section className="grid gap-6 lg:grid-cols-2">
                <CollectionComparisonColumn
                    title={leftCollection.name}
                    description={`${comparison.leftOnlyImageIds.length} unique images in this collection`}
                    images={leftCollection.images}
                    uniqueImageIds={comparison.leftOnlyImageIds}
                    commonImageIds={comparison.commonImageIds}
                />

                <CollectionComparisonColumn
                    title={rightCollection.name}
                    description={`${comparison.rightOnlyImageIds.length} unique images in this collection`}
                    images={rightCollection.images}
                    uniqueImageIds={comparison.rightOnlyImageIds}
                    commonImageIds={comparison.commonImageIds}
                />
            </section>
        </>
    );
}

type SummaryCardProps = {
    title: string;
    value: number;
};

function SummaryCard({ title, value }: SummaryCardProps) {
    return (
        <Card>
            <CardHeader>
                <CardDescription>{title}</CardDescription>
                <CardTitle className="text-3xl">{value}</CardTitle>
            </CardHeader>
        </Card>
    );
}

type CollectionComparisonColumnProps = {
    title: string;
    description: string;
    images: CollectionImage[];
    uniqueImageIds: string[];
    commonImageIds: string[];
};

function CollectionComparisonColumn({
                                        title,
                                        description,
                                        images,
                                        uniqueImageIds,
                                        commonImageIds,
                                    }: CollectionComparisonColumnProps) {
    return (
        <Card>
            <CardHeader>
                <CardTitle className="flex items-center gap-2">
                    <Images className="size-5 text-muted-foreground" />
                    {title}
                </CardTitle>
                <CardDescription>{description}</CardDescription>
            </CardHeader>

            <CardContent>
                {images.length > 0 ? (
                    <div className="space-y-4">
                        {images.map((image) => {
                            const isCommon = commonImageIds.includes(image.imageId);
                            const isUnique = uniqueImageIds.includes(image.imageId);

                            return (
                                <div
                                    key={image.id}
                                    className="grid gap-4 rounded-xl border p-3 sm:grid-cols-[140px_minmax(0,1fr)]"
                                >
                                    <div className="aspect-video overflow-hidden rounded-lg bg-muted">
                                        <CatalogImagePreview
                                            src={getCollectionImageFileUrl(image)}
                                            alt={image.imageId}
                                            className="h-full w-full object-cover"
                                        />
                                    </div>

                                    <div className="min-w-0 space-y-2">
                                        <div className="flex flex-wrap gap-2">
                                            {isCommon && (
                                                <Badge variant="secondary">
                                                    Common
                                                </Badge>
                                            )}
                                            {isUnique && (
                                                <Badge variant="outline">
                                                    Unique
                                                </Badge>
                                            )}
                                            <Badge variant="outline">
                                                {image.instrument ??
                                                    "Unknown instrument"}
                                            </Badge>
                                            <Badge variant="outline">
                                                {image.mission ??
                                                    "Unknown mission"}
                                            </Badge>
                                        </div>

                                        <p className="line-clamp-1 font-medium">
                                            {image.imageId}
                                        </p>

                                        <p className="line-clamp-2 text-sm text-muted-foreground">
                                            {image.target ?? "Unknown target"}
                                        </p>

                                        <Button asChild size="sm" variant="outline">
                                            <Link to={`/images/${image.imageId}`}>
                                                Open details
                                            </Link>
                                        </Button>
                                    </div>
                                </div>
                            );
                        })}
                    </div>
                ) : (
                    <p className="text-sm text-muted-foreground">
                        This collection does not contain any images yet.
                    </p>
                )}
            </CardContent>
        </Card>
    );
}