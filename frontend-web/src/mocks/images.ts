import type { CatalogImage } from "@/features/images/types";

export const mockImages: CatalogImage[] = [
    {
        id: "img_001",
        title: "Layered Martian terrain",
        target: "Mars",
        mission: "Mars Reconnaissance Orbiter",
        instrument: "HiRISE",
        imageUrl:
            "https://images-assets.nasa.gov/image/PIA24472/PIA24472~orig.jpg",
        similarityScore: 0.94,
        description:
            "A planetary surface image showing layered terrain patterns and possible sedimentary structures.",
        metadata: {
            target: "Mars",
            mission: "Mars Reconnaissance Orbiter",
            instrument: "HiRISE",
            productId: "PIA24472",
            observationDate: "2020-08-12",
            sourceArchive: "NASA Image and Video Library",
            imageType: "Surface observation",
        },
    },
    {
        id: "img_002",
        title: "Cratered surface region",
        target: "Mars",
        mission: "Mars Odyssey",
        instrument: "THEMIS",
        imageUrl:
            "https://images-assets.nasa.gov/image/PIA04916/PIA04916~orig.jpg",
        similarityScore: 0.89,
        description:
            "A surface observation containing multiple crater-like formations and visible texture changes.",
        metadata: {
            target: "Mars",
            mission: "Mars Odyssey",
            instrument: "THEMIS",
            productId: "PIA04916",
            observationDate: "2003-05-20",
            sourceArchive: "NASA Image and Video Library",
            imageType: "Thermal imaging observation",
        },
    },
    {
        id: "img_003",
        title: "Dune field observation",
        target: "Mars",
        mission: "Mars Reconnaissance Orbiter",
        instrument: "HiRISE",
        imageUrl:
            "https://images-assets.nasa.gov/image/PIA15283/PIA15283~orig.jpg",
        similarityScore: 0.86,
        description:
            "An image with dark dune-like patterns that may be useful for visual similarity exploration.",
        metadata: {
            target: "Mars",
            mission: "Mars Reconnaissance Orbiter",
            instrument: "HiRISE",
            productId: "PIA15283",
            observationDate: "2012-01-18",
            sourceArchive: "NASA Image and Video Library",
            imageType: "Dune field observation",
        },
    },
];

export function getMockImageById(imageId: string) {
    return mockImages.find((image) => image.id === imageId);
}

export function getMockSimilarImages(imageId: string) {
    return mockImages
        .filter((image) => image.id !== imageId)
        .map((image, index) => ({
            ...image,
            similarityScore: Number((0.91 - index * 0.05).toFixed(2)),
        }));
}