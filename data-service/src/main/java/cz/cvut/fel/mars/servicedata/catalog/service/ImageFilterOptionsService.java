package cz.cvut.fel.mars.servicedata.catalog.service;

import cz.cvut.fel.mars.servicedata.catalog.repository.StoredObjectRepository;
import cz.cvut.fel.mars.servicedata.catalog.api.dto.ImageFilterOptions;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ImageFilterOptionsService {

    private final StoredObjectRepository storedObjectRepository;

    public ImageFilterOptionsService(StoredObjectRepository storedObjectRepository) {
        this.storedObjectRepository = storedObjectRepository;
    }

    @Transactional(readOnly = true)
    public ImageFilterOptions getFilterOptions() {
        return new ImageFilterOptions(
                storedObjectRepository.findAvailableMissions(),
                storedObjectRepository.findAvailableInstruments()
        );
    }
}
