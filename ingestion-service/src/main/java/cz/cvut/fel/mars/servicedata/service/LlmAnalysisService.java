package cz.cvut.fel.mars.servicedata.service;

import cz.cvut.fel.mars.servicedata.repository.LlmAnalysisRepository;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

@Service
@Transactional
public class LlmAnalysisService {
    private final LlmAnalysisRepository llmAnalysisRepository;

    public LlmAnalysisService(LlmAnalysisRepository llmAnalysisRepository) {
        this.llmAnalysisRepository = llmAnalysisRepository;
    }
}
