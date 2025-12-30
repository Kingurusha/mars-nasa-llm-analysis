package cz.cvut.fel.mars.servicedata.service;

import cz.cvut.fel.mars.servicedata.domain.IngestionState;
import cz.cvut.fel.mars.servicedata.repository.IngestionStateRepository;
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
    public IngestionState updateAfterLoadDoc(IngestionState state, String lastProductId){
        state.setLastUpdate(Instant.now());
        state.setLastProductId(lastProductId);
        return ingestionStateRepository.save(state);
    }
}
