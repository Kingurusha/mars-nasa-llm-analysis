package cz.cvut.fel.mars.serviceweb.service;

import cz.cvut.fel.mars.serviceweb.client.AnalysisClient;
import cz.cvut.fel.mars.serviceweb.common.mapper.AnalysisRecordMapper;
import cz.cvut.fel.mars.serviceweb.controller.dto.analyze.AnalyzeImageRequest;
import cz.cvut.fel.mars.serviceweb.controller.dto.analyze.AnalysisRecordResponse;
import cz.cvut.fel.mars.serviceweb.controller.dto.analyze.ExternalAnalyzeRequest;
import cz.cvut.fel.mars.serviceweb.controller.dto.analyze.ExternalAnalyzeResponse;
import cz.cvut.fel.mars.serviceweb.domain.AnalysisRecord;
import cz.cvut.fel.mars.serviceweb.domain.AppUser;
import cz.cvut.fel.mars.serviceweb.repository.AnalysisRecordRepository;
import cz.cvut.fel.mars.serviceweb.controller.dto.image.ImageDetails;
import cz.cvut.fel.mars.serviceweb.controller.dto.image.ImageFileResponse;
import cz.cvut.fel.mars.serviceweb.repository.AppUserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.springframework.http.HttpStatus.NOT_FOUND;
import static org.springframework.http.HttpStatus.UNAUTHORIZED;

@Service
public class AnalysisFacadeService {

    private final ImageFacadeService imageFacadeService;
    private final AnalysisClient analysisClient;
    private final AnalysisRecordRepository analysisRecordRepository;
    private final AnalysisRecordMapper analysisRecordMapper;
    private final AppUserRepository appUserRepository;
    private final AnalysisRecordPersistenceService analysisRecordPersistenceService;

    public AnalysisFacadeService(
            ImageFacadeService imageFacadeService,
            AnalysisClient analysisClient,
            AnalysisRecordRepository analysisRecordRepository,
            AnalysisRecordMapper analysisRecordMapper,
            AppUserRepository appUserRepository,
            AnalysisRecordPersistenceService analysisRecordPersistenceService
    ) {
        this.imageFacadeService = imageFacadeService;
        this.analysisClient = analysisClient;
        this.analysisRecordRepository = analysisRecordRepository;
        this.analysisRecordMapper = analysisRecordMapper;
        this.appUserRepository = appUserRepository;
        this.analysisRecordPersistenceService = analysisRecordPersistenceService;
    }

    public AnalysisRecordResponse analyzeImage(UUID userId, AnalyzeImageRequest request) {
        AppUser user = appUserRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(UNAUTHORIZED, "User not found"));

        ImageDetails imageDetails = imageFacadeService.getImageDetails(request.imageId());
        ImageFileResponse imageFile = imageFacadeService.getImageFile(request.imageId());

        Map<String, Object> metadata = buildMetadata(imageDetails);

        ExternalAnalyzeRequest externalRequest = new ExternalAnalyzeRequest(
                imageFile.content(),
                request.prompt(),
                metadata,
                imageFile.contentType().toString()
        );

        ExternalAnalyzeResponse externalResponse = analysisClient.analyze(externalRequest);

        return analysisRecordPersistenceService.save(
                user,
                request,
                imageFile,
                metadata,
                externalResponse
        );
    }

    @Transactional(readOnly = true)
    public List<AnalysisRecordResponse> findAllForUser(UUID userId) {
        return analysisRecordRepository.findAllByUserIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(analysisRecordMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public AnalysisRecordResponse getByIdForUser(UUID userId, UUID recordId) {
        AnalysisRecord record = analysisRecordRepository.findByIdAndUserId(recordId, userId)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Analysis record not found"));

        return analysisRecordMapper.toResponse(record);
    }

    @Transactional
    public void deleteForUser(UUID userId, UUID recordId) {
        AnalysisRecord record = analysisRecordRepository.findByIdAndUserId(recordId, userId)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Analysis record not found"));

        analysisRecordRepository.delete(record);
    }

    private Map<String, Object> buildMetadata(ImageDetails details) {
        Map<String, Object> metadata = new LinkedHashMap<>();

        metadata.put("productId", details.productId());
        metadata.put("productType", details.productType());
        metadata.put("mission", details.mission());
        metadata.put("instrument", details.instrument());
        metadata.put("instrumentHost", details.instrumentHost());
        metadata.put("spacecraft", details.spacecraft());
        metadata.put("target", details.target());
        metadata.put("startTime", details.startTime());
        metadata.put("stopTime", details.stopTime());
        metadata.put("labelUrl", details.labelUrl());
        metadata.put("dataUrl", details.dataUrl());
        metadata.put("browseUrl", details.browseUrl());
        metadata.put("thumbnailUrl", details.thumbnailUrl());
        metadata.put("fetchedAt", details.fetchedAt());
        metadata.put("bucket", details.bucket());
        metadata.put("objectKey", details.objectKey());

        return metadata;
    }
}
