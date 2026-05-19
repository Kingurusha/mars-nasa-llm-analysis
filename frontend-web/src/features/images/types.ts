export type ImageMetadata = Record<string, string>;

export type CatalogImage = {
    id: string;
    title: string;
    target: string;
    mission: string;
    instrument: string;
    imageUrl: string;
    similarityScore: number;
    description: string;
    metadata: ImageMetadata;
};