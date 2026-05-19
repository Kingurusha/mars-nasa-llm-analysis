package cz.cvut.fel.mars.servicedata.ingestion.service;

import cz.cvut.fel.mars.servicedata.ingestion.domain.IngestionState;
import cz.cvut.fel.mars.servicedata.ingestion.repository.IngestionStateRepository;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
@Transactional
public class IngestionStateService {
    private final IngestionStateRepository ingestionStateRepository;

    public IngestionStateService(IngestionStateRepository ingestionStateRepository) {
        this.ingestionStateRepository = ingestionStateRepository;
    }

    public IngestionState findByProfileKey(String profileKey){
        return ingestionStateRepository.findByProfileKey(profileKey).orElseGet(()->{
            IngestionState ingestionState = new IngestionState();
            ingestionState.setProfileKey(profileKey);
            ingestionState.setLastProductId(null);
            ingestionState.setLastUpdate(Instant.now());
            return ingestionStateRepository.save(ingestionState);
        });
    }

    @Transactional
    public IngestionState updateAfterProcessedDoc(
            IngestionState state,
            String lastProductId,
            int nextStart
    ) {
        state.setLastProductId(lastProductId);
        state.setNextStart(Math.max(0, nextStart));
        state.setLastUpdate(Instant.now());

        return ingestionStateRepository.save(state);
    }
}
