import { jsPDF } from "jspdf";
import { toast } from "sonner";

import type { AnalysisRecord } from "@/features/analysis/types";

export type AnalysisExportFormat = "json" | "pdf";

export function exportAnalysisRecord(
    record: AnalysisRecord,
    format: AnalysisExportFormat
) {
    if (format === "json") {
        exportAnalysisRecordAsJson(record);
        return;
    }

    exportAnalysisRecordAsPdf(record);
}

export function exportAnalysisRecordAsJson(record: AnalysisRecord) {
    const fileContent = JSON.stringify(record, null, 2);

    const blob = new Blob([fileContent], {
        type: "application/json;charset=utf-8",
    });

    const objectUrl = URL.createObjectURL(blob);

    const link = document.createElement("a");
    link.href = objectUrl;
    link.download = createAnalysisRecordFileName(record, "json");
    link.click();

    URL.revokeObjectURL(objectUrl);

    toast.success("Analysis exported", {
        description: "The analytical output record was downloaded as JSON.",
    });
}

export function exportAnalysisRecordAsPdf(record: AnalysisRecord) {
    const document = new jsPDF({
        orientation: "portrait",
        unit: "mm",
        format: "a4",
    });

    const pageWidth = document.internal.pageSize.getWidth();
    const pageHeight = document.internal.pageSize.getHeight();

    const marginX = 16;
    const marginTop = 18;
    const marginBottom = 16;
    const contentWidth = pageWidth - marginX * 2;

    let cursorY = marginTop;

    function ensureSpace(requiredHeight: number) {
        if (cursorY + requiredHeight > pageHeight - marginBottom) {
            document.addPage();
            cursorY = marginTop;
        }
    }

    function addTitle(text: string) {
        ensureSpace(14);
        document.setFont("helvetica", "bold");
        document.setFontSize(16);
        document.text(text, marginX, cursorY);
        cursorY += 10;
    }

    function addSectionTitle(text: string) {
        ensureSpace(10);
        document.setFont("helvetica", "bold");
        document.setFontSize(12);
        document.text(text, marginX, cursorY);
        cursorY += 7;
    }

    function addParagraph(text: string) {
        document.setFont("helvetica", "normal");
        document.setFontSize(10);

        const lines = document.splitTextToSize(text, contentWidth);

        for (const line of lines) {
            ensureSpace(6);
            document.text(line, marginX, cursorY);
            cursorY += 5;
        }

        cursorY += 3;
    }

    function addKeyValue(key: string, value: unknown) {
        document.setFontSize(10);

        const fullText = `${key}: ${formatValue(value)}`;
        const lines = document.splitTextToSize(fullText, contentWidth);

        for (const line of lines) {
            ensureSpace(6);
            document.setFont("helvetica", "normal");
            document.text(line, marginX, cursorY);
            cursorY += 5;
        }
    }

    addTitle("Analytical Output Record");

    addSectionTitle("Record Information");
    addKeyValue("Analysis ID", record.id);
    addKeyValue("Image ID", record.imageId);
    addKeyValue("Model", record.model);
    addKeyValue("Created at", record.createdAt);
    addKeyValue("Analyzed at", record.analyzedAt ?? "");
    addKeyValue("Response time", record.responseTimeMs ?? "");
    addKeyValue("MIME type", record.mimeType ?? "");
    cursorY += 4;

    addSectionTitle("User Prompt");
    addParagraph(record.prompt);

    addSectionTitle("Generated Answer");
    addParagraph(record.answer);

    addSectionTitle("Image Metadata");

    Object.entries(record.imageMetadata ?? {}).forEach(([key, value]) => {
        addKeyValue(formatMetadataKey(key), value);
    });

    if (record.usage) {
        cursorY += 4;
        addSectionTitle("Usage");

        Object.entries(record.usage).forEach(([key, value]) => {
            addKeyValue(formatMetadataKey(key), value);
        });
    }

    document.save(createAnalysisRecordFileName(record, "pdf"));

    toast.success("Analysis exported", {
        description: "The analytical output record was downloaded as PDF.",
    });
}

function createAnalysisRecordFileName(
    record: AnalysisRecord,
    extension: AnalysisExportFormat
) {
    const safeDate = record.createdAt.replace(/[:.]/g, "-");

    return `analysis-record-${record.imageId}-${safeDate}.${extension}`;
}

function formatMetadataKey(key: string) {
    return key
        .replace(/([A-Z])/g, " $1")
        .replace(/^./, (letter) => letter.toUpperCase());
}

function formatValue(value: unknown) {
    if (value === null || value === undefined) {
        return "";
    }

    if (typeof value === "string") {
        return value;
    }

    if (typeof value === "number" || typeof value === "boolean") {
        return String(value);
    }

    return JSON.stringify(value);
}