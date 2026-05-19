import { Download } from "lucide-react";

import { Button } from "@/components/ui/button";
import {
    DropdownMenu,
    DropdownMenuContent,
    DropdownMenuItem,
    DropdownMenuTrigger,
} from "@/components/ui/dropdown-menu";
import {
    exportAnalysisRecord,
    type AnalysisExportFormat,
} from "@/features/analysis/exportAnalysisRecord";
import type { AnalysisRecord } from "@/features/analysis/types";

type ExportAnalysisRecordMenuProps = {
    record: AnalysisRecord;
    buttonLabel?: string;
};

export function ExportAnalysisRecordMenu({
                                             record,
                                             buttonLabel = "Export",
                                         }: ExportAnalysisRecordMenuProps) {
    function handleExport(format: AnalysisExportFormat) {
        exportAnalysisRecord(record, format);
    }

    return (
        <DropdownMenu>
            <DropdownMenuTrigger>
                <Button variant="outline" size="sm">
                    <Download className="size-4" />
                    {buttonLabel}
                </Button>
            </DropdownMenuTrigger>

            <DropdownMenuContent align="end">
                <DropdownMenuItem onClick={() => handleExport("json")}>
                    Export JSON
                </DropdownMenuItem>

                <DropdownMenuItem onClick={() => handleExport("pdf")}>
                    Export PDF
                </DropdownMenuItem>
            </DropdownMenuContent>
        </DropdownMenu>
    );
}