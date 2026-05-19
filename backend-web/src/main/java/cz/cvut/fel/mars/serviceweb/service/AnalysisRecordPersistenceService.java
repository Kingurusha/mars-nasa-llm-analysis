package cz.cvut.fel.mars.serviceweb.service;

import cz.cvut.fel.mars.serviceweb.common.mapper.AnalysisRecordMapper;
import cz.cvut.fel.mars.serviceweb.controller.dto.analyze.AnalysisRecordResponse;
import cz.cvut.fel.mars.serviceweb.controller.dto.analyze.AnalyzeImageRequest;
import cz.cvut.fel.mars.serviceweb.controller.dto.analyze.ExternalAnalyzeResponse;
import cz.cvut.fel.mars.serviceweb.controller.dto.image.ImageFileResponse;
import cz.cvut.fel.mars.serviceweb.domain.AnalysisRecord;
import cz.cvut.fel.mars.serviceweb.domain.AppUser;
import cz.cvut.fel.mars.serviceweb.repository.AnalysisRecordRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Map;

@Service
public class AnalysisRecordPersistenceService {

    private final AnalysisRecordRepository analysisRecordRepository;
    private final AnalysisRecordMapper analysisRecordMapper;

    public AnalysisRecordPersistenceService(
            AnalysisRecordRepository analysisRecordRepository,
            AnalysisRecordMapper analysisRecordMapper
    ) {
        this.analysisRecordRepository = analysisRecordRepository;
        this.analysisRecordMapper = analysisRecordMapper;
    }

    @Transactional
    public AnalysisRecordResponse save(
            AppUser user,
            AnalyzeImageRequest request,
            ImageFileResponse imageFile,
            Map<String, Object> metadata,
            ExternalAnalyzeResponse externalResponse
    ) {
        AnalysisRecord record = new AnalysisRecord(
                user,
                request.imageId(),
                request.prompt(),
                externalResponse.answer(),
                externalResponse.model(),
                externalResponse.responseTimeMs(),
                externalResponse.openAiResponseId(),
                externalResponse.analyzedAt() == null ? Instant.now() : externalResponse.analyzedAt(),
                imageFile.contentType().toString(),
                metadata,
                externalResponse.usage()
        );

        AnalysisRecord savedRecord = analysisRecordRepository.save(record);

        return analysisRecordMapper.toResponse(savedRecord);
    }
}
