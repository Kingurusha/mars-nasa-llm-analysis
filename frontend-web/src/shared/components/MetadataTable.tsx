type MetadataTableProps = {
    metadata: Record<string, unknown>;
};

export function MetadataTable({ metadata }: MetadataTableProps) {
    return (
        <div className="w-full overflow-x-auto rounded-lg border">
            <div className="min-w-[640px] divide-y">
                {Object.entries(metadata).map(([key, value]) => (
                    <div
                        key={key}
                        className="grid grid-cols-[150px_minmax(0,1fr)] px-3 py-3 text-sm"
                    >
                        <div className="whitespace-nowrap pr-3 text-left font-medium text-muted-foreground">
                            {formatMetadataKey(key)}:
                        </div>

                        <div className="min-w-0 whitespace-nowrap text-left">
                            {formatMetadataValue(value)}
                        </div>
                    </div>
                ))}
            </div>
        </div>
    );
}

function formatMetadataKey(key: string) {
    return key
        .replace(/([A-Z])/g, " $1")
        .replace(/^./, (letter) => letter.toUpperCase());
}

function formatMetadataValue(value: unknown) {
    if (value === null || value === undefined || value === "") {
        return "—";
    }

    if (typeof value === "string") {
        return value;
    }

    if (typeof value === "number" || typeof value === "boolean") {
        return String(value);
    }

    return JSON.stringify(value);
}