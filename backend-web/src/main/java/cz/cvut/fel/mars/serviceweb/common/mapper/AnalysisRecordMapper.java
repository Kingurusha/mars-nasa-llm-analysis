package cz.cvut.fel.mars.serviceweb.common.mapper;

import cz.cvut.fel.mars.serviceweb.controller.dto.analyze.AnalysisRecordResponse;
import cz.cvut.fel.mars.serviceweb.domain.AnalysisRecord;
import org.springframework.stereotype.Component;

@Component
public class AnalysisRecordMapper {

    public AnalysisRecordResponse toResponse(AnalysisRecord record) {
        return new AnalysisRecordResponse(
                record.getId(),
                record.getUser().getId(),
                record.getImageId(),
                record.getPrompt(),
                record.getAnswer(),
                record.getModel(),
                record.getResponseTimeMs(),
                record.getOpenAiResponseId(),
                record.getAnalyzedAt(),
                record.getMimeType(),
                record.getImageMetadata(),
                record.getUsage(),
                record.getCreatedAt()
        );
    }
}
