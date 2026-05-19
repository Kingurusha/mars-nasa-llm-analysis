import { Badge } from "@/components/ui/badge";
import {
    Card,
    CardContent,
    CardDescription,
    CardHeader,
    CardTitle,
} from "@/components/ui/card";

const faqSections = [
    {
        title: "Getting started",
        description: "Basic questions about the application and how to begin.",
        items: [
            {
                question: "What is this application for?",
                answer:
                    "This application helps you search, inspect, save, compare, and analyze planetary image records. You can look for images by text, filter them by mission or instrument, open detailed metadata, save useful images into collections, and generate an AI-based explanation for a selected image.",
            },
            {
                question: "Do I need an account to use the application?",
                answer:
                    "Yes. Most parts of the application require you to be logged in. Your account is used to keep your collections and analysis history separate from other users. After logging in, the application remembers your session until you log out or the session expires.",
            },
            {
                question: "What should I do if I am sent back to the login page?",
                answer:
                    "This usually means your session expired or your login token is no longer valid. Log in again and continue working. If it happens repeatedly, check that the backend server is running and that your browser can reach it.",
            },
        ],
    },
    {
        title: "Searching images",
        description: "How image search, filters, and result ranking work.",
        items: [
            {
                question: "How do I search for planetary images?",
                answer:
                    "Open the Search page, type a short description of what you want to find, and press Enter or click the Search button. For example, you can search for “layered terrain”, “crater floor”, “dust devil tracks”, or “bright deposits”. The system sends your complete request to the backend and returns matching image records.",
            },
            {
                question: "Why does the search not run while I am typing?",
                answer:
                    "The search is designed to run only when you submit it. This prevents the application from sending many unfinished requests while you are still typing or changing filters. You can freely adjust the query, mission, instrument, and result limit, then press Enter or click Search when you are ready.",
            },
            {
                question: "How do mission and instrument filters work?",
                answer:
                    "Mission and instrument filters narrow the search to a specific part of the catalog. For example, you can search only images from a selected mission or only records captured by a selected instrument. If you do not choose a filter, the backend can search across all available options.",
            },
            {
                question: "Can I search without typing text?",
                answer:
                    "Yes. You can leave the search field empty and use only filters such as mission, instrument, and number of results. In that case, the backend returns images that match the selected filters. This is useful when you want to browse available records instead of searching for a specific visual feature.",
            },
            {
                question: "What does the result score mean?",
                answer:
                    "The score shows how strongly a result matched the search request according to the backend search system. A higher score usually means the image record is more relevant to your query. The score is helpful for ranking, but you should still open the image details and check the metadata before using the result seriously.",
            },
            {
                question: "Why do some results have missing or unknown fields?",
                answer:
                    "Some archive records do not contain every metadata field, or the backend may not have received all fields from the source archive. When this happens, the interface shows a safe fallback such as “Unknown mission”, “Unknown instrument”, or an empty metadata value.",
            },
        ],
    },
    {
        title: "Image details and metadata",
        description: "Understanding the details page and archive context.",
        items: [
            {
                question: "What can I see on the image details page?",
                answer:
                    "The image details page shows the selected image, its main identifiers, metadata, and actions related to that image. You can inspect the product ID, mission, instrument, target, archive links, storage information, and other available fields returned by the backend.",
            },
            {
                question: "What is metadata?",
                answer:
                    "Metadata is structured information about an image record. It can include the product ID, mission, instrument, spacecraft, target, observation time, archive URLs, and storage keys. Metadata helps you understand where the image came from and how it should be interpreted.",
            },
            {
                question: "Why is metadata shown separately from AI analysis?",
                answer:
                    "Metadata and AI analysis are different types of information. Metadata comes from the archive record and should be treated as source information. AI analysis is generated text based on the image, prompt, and available context. The application keeps them separate so users do not confuse generated explanations with archive-provided facts.",
            },
            {
                question: "What should I do if an image does not load?",
                answer:
                    "First, try refreshing the page. If the image still does not load, the image file may be unavailable, the backend may not be running, or the image file endpoint may not be able to retrieve that record. You can still inspect metadata if the details request succeeds.",
            },
            {
                question: "What does “Find similar images” do?",
                answer:
                    "Find similar images asks the backend for records that are related to the currently selected image. This can help you discover images from similar terrain, similar observations, or related catalog records without writing a new search query manually.",
            },
        ],
    },
    {
        title: "Collections",
        description: "Saving, editing, and comparing groups of images.",
        items: [
            {
                question: "What are collections?",
                answer:
                    "Collections are personal groups of saved image records. You can use them to organize interesting images, keep images for later review, group records by topic, or prepare sets of images for comparison and analysis.",
            },
            {
                question: "How do I create a collection?",
                answer:
                    "Open the Collections page, enter a collection name, optionally add a description, and click Create. The collection is saved in the backend under your account.",
            },
            {
                question: "Can I edit a collection after creating it?",
                answer:
                    "Yes. You can edit both the collection name and description. Open the Collections page or a collection details page, click the edit button, make your changes, and save them.",
            },
            {
                question: "How do I add an image to a collection?",
                answer:
                    "Open an image details page and click Add to collection. Choose the collection where the image should be saved, then confirm the action. If the image already exists in that collection, the application will show a message instead of adding a duplicate.",
            },
            {
                question: "Can I remove an image from a collection?",
                answer:
                    "Yes. Open the collection details page and use the Remove button on the image you want to delete from that collection. This removes the image only from the collection. It does not delete the original image record from the backend catalog.",
            },
            {
                question: "What does collection comparison do?",
                answer:
                    "The Compare page lets you select two collections and see how they differ. It shows how many images are in each collection, which images are shared, and which images are unique to one collection.",
            },
        ],
    },
    {
        title: "AI image analysis",
        description: "How generated explanations and saved analysis records work.",
        items: [
            {
                question: "What is AI image analysis?",
                answer:
                    "AI image analysis generates a text response for a selected image based on your prompt. You can ask for a simple visual interpretation, a summary of visible structures, or a specific explanation related to the image.",
            },
            {
                question: "How do I generate an analysis?",
                answer:
                    "Open an image details page, type a prompt in the analysis section, and submit it. If you leave the prompt empty, the application uses a default prompt asking for a concise visual interpretation of the image.",
            },
            {
                question: "Is the AI answer guaranteed to be scientifically correct?",
                answer:
                    "No. The AI answer should be treated as generated assistance, not as verified scientific truth. Always compare the answer with the image metadata, archive information, and your own review. The AI may describe patterns or possibilities, but it can also be incomplete or wrong.",
            },
            {
                question: "Where are analysis results saved?",
                answer:
                    "Analysis results are saved in your backend analysis history. You can open the Analysis page to review previous prompts, generated answers, model information, response time, metadata context, and timestamps.",
            },
            {
                question: "Can I delete an analysis record?",
                answer:
                    "Yes. Open the Analysis page and use the delete button on the record you no longer need. This removes the saved analysis record from your account.",
            },
            {
                question: "Can I export analysis results?",
                answer:
                    "Yes. Analysis records can be exported as JSON or PDF. JSON is useful for structured data, while PDF is better for sharing or reading the generated answer as a document.",
            },
        ],
    },
    {
        title: "Troubleshooting",
        description: "Common problems and what they usually mean.",
        items: [
            {
                question: "Why do I see an error when searching?",
                answer:
                    "Search errors usually mean the backend is not available, your session expired, or the search service could not process the request. Try logging in again, refreshing the page, and checking that the backend server is running.",
            },
            {
                question: "Why can I not add an image to a collection?",
                answer:
                    "The image may already be in that collection, the selected collection may no longer exist, or your session may have expired. If the image is already saved there, the application should show a duplicate warning.",
            },
            {
                question: "Why are some archive links very long?",
                answer:
                    "Archive and storage URLs can contain long identifiers, object keys, or source paths. The application keeps these links visible because they may be useful for debugging, verification, or tracing the image back to its source.",
            },
            {
                question: "Why does the application show “Unknown” for some values?",
                answer:
                    "The backend can only display information that exists in the catalog record. If a field was missing, empty, or unavailable from the source data, the interface shows a neutral fallback instead of inventing a value.",
            },
            {
                question: "What should I do if the page looks outdated after a change?",
                answer:
                    "Try refreshing the page. Some data is cached briefly by the frontend to avoid unnecessary backend requests. After creating, editing, or deleting records, the application usually refreshes the related data automatically.",
            },
        ],
    },
];

export function HelpPage() {
    return (
        <div className="space-y-8">
            <section className="rounded-2xl border bg-card p-6 shadow-sm sm:p-8">
                <Badge variant="secondary">Help center</Badge>

                <h1 className="mt-4 text-3xl font-bold tracking-tight">
                    How to use Planetary Image Catalog
                </h1>

                <p className="mt-3 max-w-4xl text-muted-foreground">
                    This page explains the main parts of the application in plain
                    language: search, image details, metadata, collections,
                    comparison, AI analysis, and common problems.
                </p>
            </section>

            <section className="grid gap-6">
                {faqSections.map((section) => (
                    <Card key={section.title}>
                        <CardHeader>
                            <CardTitle>{section.title}</CardTitle>
                            <CardDescription>
                                {section.description}
                            </CardDescription>
                        </CardHeader>

                        <CardContent className="space-y-3">
                            {section.items.map((item) => (
                                <details
                                    key={item.question}
                                    className="group rounded-xl border bg-background text-left transition-colors open:bg-muted/30"
                                >
                                    <summary className="flex cursor-pointer list-none items-center justify-between gap-4 p-4 text-left text-sm font-medium">
                                        <span>{item.question}</span>

                                        <span className="shrink-0 text-muted-foreground transition-transform group-open:rotate-90">
                                            ›
                                        </span>
                                    </summary>

                                    <div className="border-t px-4 pb-4 pt-3">
                                        <p className="text-left text-sm leading-6 text-muted-foreground">
                                            {item.answer}
                                        </p>
                                    </div>
                                </details>
                            ))}
                        </CardContent>
                    </Card>
                ))}
            </section>
        </div>
    );
}