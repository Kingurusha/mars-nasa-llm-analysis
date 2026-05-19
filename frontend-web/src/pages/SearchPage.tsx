import { useState } from "react";
import { Link } from "react-router-dom";
import { RotateCcw, Search } from "lucide-react";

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
import { Input } from "@/components/ui/input";
import {
    Select,
    SelectContent,
    SelectItem,
    SelectTrigger,
    SelectValue,
} from "@/components/ui/select";
import {
    useImageSearch,
    useSearchFilterOptions,
} from "@/features/search/hooks";
import { CatalogImagePreview } from "@/shared/components/CatalogImagePreview";
import { EmptyState } from "@/shared/components/EmptyState";
import { ErrorState } from "@/shared/components/ErrorState";
import { LoadingGrid } from "@/shared/components/LoadingGrid";

const ALL_VALUE = "all";

type SubmittedSearchFilters = {
    query: string;
    mission: string;
    instrument: string;
    limit: number;
};

const DEFAULT_SUBMITTED_FILTERS: SubmittedSearchFilters = {
    query: "",
    mission: ALL_VALUE,
    instrument: ALL_VALUE,
    limit: 3,
};

export function SearchPage() {
    const [draftQuery, setDraftQuery] = useState("");
    const [draftMission, setDraftMission] = useState(ALL_VALUE);
    const [draftInstrument, setDraftInstrument] = useState(ALL_VALUE);
    const [draftLimit, setDraftLimit] = useState("3");

    const [submittedFilters, setSubmittedFilters] =
        useState<SubmittedSearchFilters>(DEFAULT_SUBMITTED_FILTERS);

    const searchResult = useImageSearch(submittedFilters);
    const filterOptionsResult = useSearchFilterOptions();

    const images = searchResult.data ?? [];
    const filterOptions = filterOptionsResult.data;

    const hasActiveFilters =
        draftQuery.trim().length > 0 ||
        draftMission !== ALL_VALUE ||
        draftInstrument !== ALL_VALUE ||
        draftLimit !== "3" ||
        submittedFilters.query.trim().length > 0 ||
        submittedFilters.mission !== ALL_VALUE ||
        submittedFilters.instrument !== ALL_VALUE ||
        submittedFilters.limit !== 3;

    function handleSearchSubmit(event: React.FormEvent<HTMLFormElement>) {
        event.preventDefault();

        setSubmittedFilters({
            query: draftQuery.trim(),
            mission: draftMission,
            instrument: draftInstrument,
            limit: Number(draftLimit),
        });
    }

    function resetFilters() {
        setDraftQuery("");
        setDraftMission(ALL_VALUE);
        setDraftInstrument(ALL_VALUE);
        setDraftLimit("3");
        setSubmittedFilters(DEFAULT_SUBMITTED_FILTERS);
    }

    return (
        <div className="space-y-8">
            <section className="rounded-2xl border bg-card p-6 shadow-sm sm:p-8">
                <div className="space-y-6">
                    <div className="flex flex-col gap-2">
                        <h1 className="text-2xl font-bold tracking-tight">
                            Search planetary images
                        </h1>

                        <p className="max-w-3xl text-sm text-muted-foreground">
                            Choose mission and instrument filters if you want to narrow
                            the catalog, then enter a short description of the image you
                            are looking for. Search is performed only after pressing Enter
                            in the search field or clicking the Search button.
                        </p>
                    </div>

                    <form onSubmit={handleSearchSubmit} className="space-y-5">
                        <div className="grid gap-4 md:grid-cols-3">
                            <div className="space-y-2">
                                <label className="text-sm font-medium">Mission</label>

                                <Select
                                    value={draftMission}
                                    onValueChange={(value) =>
                                        setDraftMission(value ?? ALL_VALUE)
                                    }
                                >
                                    <SelectTrigger>
                                        <SelectValue placeholder="All missions" />
                                    </SelectTrigger>

                                    <SelectContent>
                                        <SelectItem value={ALL_VALUE}>
                                            All missions
                                        </SelectItem>

                                        {filterOptions?.missions.map((missionValue) => (
                                            <SelectItem
                                                key={missionValue}
                                                value={missionValue}
                                            >
                                                {missionValue}
                                            </SelectItem>
                                        ))}
                                    </SelectContent>
                                </Select>
                            </div>

                            <div className="space-y-2">
                                <label className="text-sm font-medium">
                                    Instrument
                                </label>

                                <Select
                                    value={draftInstrument}
                                    onValueChange={(value) =>
                                        setDraftInstrument(value ?? ALL_VALUE)
                                    }
                                >
                                    <SelectTrigger>
                                        <SelectValue placeholder="All instruments" />
                                    </SelectTrigger>

                                    <SelectContent>
                                        <SelectItem value={ALL_VALUE}>
                                            All instruments
                                        </SelectItem>

                                        {filterOptions?.instruments.map(
                                            (instrumentValue) => (
                                                <SelectItem
                                                    key={instrumentValue}
                                                    value={instrumentValue}
                                                >
                                                    {instrumentValue}
                                                </SelectItem>
                                            )
                                        )}
                                    </SelectContent>
                                </Select>
                            </div>

                            <div className="space-y-2">
                                <label className="text-sm font-medium">
                                    Number of results
                                </label>

                                <Select
                                    value={draftLimit}
                                    onValueChange={(value) =>
                                        setDraftLimit(value ?? "3")
                                    }
                                >
                                    <SelectTrigger>
                                        <SelectValue placeholder="Top results" />
                                    </SelectTrigger>

                                    <SelectContent>
                                        {Array.from(
                                            { length: 8 },
                                            (_, index) => index + 3
                                        ).map((value) => (
                                            <SelectItem
                                                key={value}
                                                value={String(value)}
                                            >
                                                Top {value} results
                                            </SelectItem>
                                        ))}
                                    </SelectContent>
                                </Select>
                            </div>
                        </div>

                        <div className="grid gap-3 lg:grid-cols-[minmax(0,1fr)_auto_auto]">
                            <div className="space-y-2">
                                <label className="text-sm font-medium">
                                    Search query
                                </label>

                                <div className="relative">
                                    <Search className="absolute left-3 top-1/2 size-4 -translate-y-1/2 text-muted-foreground" />

                                    <Input
                                        value={draftQuery}
                                        onChange={(event) =>
                                            setDraftQuery(event.target.value)
                                        }
                                        className="pl-9"
                                        placeholder="Example: layered terrain on Mars"
                                    />
                                </div>
                            </div>

                            <div className="flex items-end">
                                <Button type="submit" className="w-full lg:w-auto">
                                    <Search className="mr-2 size-4" />
                                    Search
                                </Button>
                            </div>

                            <div className="flex items-end">
                                <Button
                                    type="button"
                                    variant="outline"
                                    disabled={!hasActiveFilters}
                                    onClick={resetFilters}
                                    className="w-full lg:w-auto"
                                >
                                    <RotateCcw className="mr-2 size-4" />
                                    Reset
                                </Button>
                            </div>
                        </div>

                        <div className="rounded-xl border bg-muted/30 p-4">
                            <p className="text-sm text-muted-foreground">
                                Changing filters does not send a request immediately.
                                Press Enter in the search field or click Search to apply
                                the selected filters.
                            </p>
                        </div>
                    </form>
                </div>
            </section>

            <section>
                <div className="mb-4 flex items-end justify-between">
                    <div>
                        <h2 className="text-xl font-semibold">Search results</h2>
                        <p className="text-sm text-muted-foreground">
                            Results are loaded from the backend image search API.
                        </p>
                    </div>

                    <Badge variant="outline">{images.length} images</Badge>
                </div>

                {searchResult.isError ? (
                    <ErrorState
                        title="Search request failed"
                        description="The application could not load image search results. Check the backend connection and your login session."
                        onAction={() => searchResult.refetch()}
                    />
                ) : searchResult.isLoading ? (
                    <LoadingGrid items={3} />
                ) : images.length > 0 ? (
                    <div className="grid gap-5 sm:grid-cols-2 lg:grid-cols-3">
                        {images.map((image) => (
                            <Card key={image.id} className="overflow-hidden">
                                <div className="aspect-video bg-muted">
                                    <CatalogImagePreview
                                        src={image.imageUrl}
                                        alt={image.title}
                                        className="h-full w-full object-cover"
                                    />
                                </div>

                                <CardHeader>
                                    <CardTitle className="line-clamp-1 text-base">
                                        {image.title}
                                    </CardTitle>

                                    <CardDescription>
                                        {image.mission} · {image.instrument}
                                    </CardDescription>
                                </CardHeader>

                                <CardContent className="space-y-3">
                                    <div className="flex flex-wrap gap-2">
                                        <Badge variant="secondary">
                                            {image.target}
                                        </Badge>

                                        <Badge variant="outline">
                                            score {image.similarityScore.toFixed(2)}
                                        </Badge>
                                    </div>

                                    <p className="line-clamp-2 text-sm text-muted-foreground">
                                        {image.description}
                                    </p>
                                </CardContent>

                                <CardFooter className="flex gap-2">
                                    <Button asChild size="sm" className="flex-1">
                                        <Link to={`/images/${image.id}`}>
                                            View details
                                        </Link>
                                    </Button>

                                    <Button asChild size="sm" variant="outline">
                                        <Link to={`/images/${image.id}#similar-images`}>
                                            Similar
                                        </Link>
                                    </Button>
                                </CardFooter>
                            </Card>
                        ))}
                    </div>
                ) : (
                    <EmptyState
                        title="No images found"
                        description="Try changing the search query or resetting metadata filters."
                        action={
                            <Button variant="outline" onClick={resetFilters}>
                                Reset filters
                            </Button>
                        }
                    />
                )}
            </section>
        </div>
    );
}