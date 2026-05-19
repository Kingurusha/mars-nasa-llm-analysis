import { ImageOff } from "lucide-react";
import { useState } from "react";

import { cn } from "@/shared/lib/cn";

type CatalogImagePreviewProps = {
    src: string;
    alt: string;
    className?: string;
};

export function CatalogImagePreview({
                                        src,
                                        alt,
                                        className,
                                    }: CatalogImagePreviewProps) {
    const [hasError, setHasError] = useState(false);

    if (hasError) {
        return (
            <div
                className={cn(
                    "flex h-full w-full items-center justify-center bg-muted text-muted-foreground",
                    className
                )}
            >
                <div className="text-center">
                    <ImageOff className="mx-auto size-8" />
                    <p className="mt-2 text-xs">Image unavailable</p>
                </div>
            </div>
        );
    }

    return (
        <img
            src={src}
            alt={alt}
            className={className}
            onError={() => setHasError(true)}
        />
    );
}