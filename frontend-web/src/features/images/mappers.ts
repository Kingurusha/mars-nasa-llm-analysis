import { API_BASE_URL } from "@/shared/api/config";
import type { CatalogImage } from "@/features/images/types";
import type { CollectionImage } from "@/features/collections/types";

export type ImageSearchSource = "SEMANTIC" | "RANDOM" | "SIMILAR";

export type ImageSearchResultDto = {
    productId: string;
    bucket: string | null;
    objectKey: string | null;
    kind: string | null;
    mission: string | null;
    instrument: string | null;
    score: number | null;
    source: ImageSearchSource;
};

export type ImageDetailsDto = {
    productId: string;
    productType: string | null;
    mission: string | null;
    instrument: string | null;
    instrumentHost: string | null;
    spacecraft: string | null;
    target: string | null;
    startTime: string | null;
    stopTime: string | null;
    labelUrl: string | null;
    dataUrl: string | null;
    browseUrl: string | null;
    thumbnailUrl: string | null;
    fetchedAt: string | null;
    bucket: string | null;
    objectKey: string | null;
};

export function buildImageFileUrl(productId: string): string {
    return `${API_BASE_URL}/api/v1/images/${encodeURIComponent(productId)}/file`;
}

export function mapSearchResultToCatalogImage(
    dto: ImageSearchResultDto
): CatalogImage {
    const mission = dto.mission ?? "Unknown mission";
    const instrument = dto.instrument ?? "Unknown instrument";
    const kind = dto.kind ?? "Planetary image";

    return {
        id: dto.productId,
        title: dto.productId,
        target: "Unknown target",
        mission,
        instrument,
        imageUrl: buildImageFileUrl(dto.productId),
        similarityScore: dto.score ?? 0,
        description: `${kind} from ${mission}`,
        metadata: {
            productId: dto.productId,
            target: "Unknown",
            mission,
            instrument,
            observationDate: "",
            sourceArchive: dto.bucket ?? "",
            imageType: kind,
        },
    };
}

export function mapImageDetailsToCatalogImage(dto: ImageDetailsDto): CatalogImage {
    const mission = dto.mission ?? "Unknown mission";
    const instrument = dto.instrument ?? "Unknown instrument";
    const target = dto.target ?? "Unknown target";
    const imageType = dto.productType ?? "Planetary image";

    return {
        id: dto.productId,
        title: dto.productId,
        target,
        mission,
        instrument,
        imageUrl: buildImageFileUrl(dto.productId),
        similarityScore: 1,
        description:
            [dto.productType, dto.spacecraft, dto.instrumentHost]
                .filter(Boolean)
                .join(" · ") || "Planetary catalog image",
        metadata: {
            productId: dto.productId,
            productType: dto.productType ?? "",
            mission: dto.mission ?? "",
            instrument: dto.instrument ?? "",
            instrumentHost: dto.instrumentHost ?? "",
            spacecraft: dto.spacecraft ?? "",
            target: dto.target ?? "",
            startTime: dto.startTime ?? "",
            stopTime: dto.stopTime ?? "",
            labelUrl: dto.labelUrl ?? "",
            dataUrl: dto.dataUrl ?? "",
            browseUrl: dto.browseUrl ?? "",
            thumbnailUrl: dto.thumbnailUrl ?? "",
            fetchedAt: dto.fetchedAt ?? "",
            bucket: dto.bucket ?? "",
            objectKey: dto.objectKey ?? "",
            observationDate: dto.startTime ?? "",
            sourceArchive: dto.bucket ?? "",
            imageType,
        },
    };
}
export function getCollectionImageFileUrl(image: CollectionImage): string {
    return image.imageFileUrl || buildImageFileUrl(image.imageId);
}