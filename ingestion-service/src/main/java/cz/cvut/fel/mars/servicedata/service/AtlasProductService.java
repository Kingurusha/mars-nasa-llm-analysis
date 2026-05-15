package cz.cvut.fel.mars.servicedata.service;

import cz.cvut.fel.mars.servicedata.domain.AtlasProduct;
import cz.cvut.fel.mars.servicedata.repository.AtlasProductRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Service
@Transactional
public class AtlasProductService {
    private final AtlasProductRepository atlasProductRepository;

    public AtlasProductService(AtlasProductRepository atlasProductRepository) {
        this.atlasProductRepository = atlasProductRepository;
    }
    @Transactional(readOnly = true)
    public List<AtlasProduct> findAll() {
        return atlasProductRepository.findAll();
    }
    @Transactional(readOnly = true)
    public AtlasProduct findById(Long id) {
        return atlasProductRepository.findById(id).orElseThrow(() -> new EntityNotFoundException("AtlasProduct not found: " + id));
    }
    public AtlasProduct save(AtlasProduct atlasProduct) {
        return atlasProductRepository.save(atlasProduct);
    }
    public void deleteById(Long id) {
        atlasProductRepository.deleteById(id);
    }
    public AtlasProduct update(AtlasProduct atlasProduct) {
        return atlasProductRepository.save(atlasProduct);
    }
    public AtlasProduct upsertByProductId(AtlasProduct atlasProduct) {
        if (atlasProduct.getProductId() == null || atlasProduct.getProductId().isBlank()) {
            throw new IllegalArgumentException("productId must not be blank");
        }

        return atlasProductRepository.findByProductId(atlasProduct.getProductId())
                .map(existing -> {
                    existing.setAtlasProductType(atlasProduct.getAtlasProductType());
                    existing.setInstrumentId(atlasProduct.getInstrumentId());
                    existing.setInstrumentHostId(atlasProduct.getInstrumentHostId());
                    existing.setAtlasSpacecraftName(atlasProduct.getAtlasSpacecraftName());
                    existing.setAtlasMissionName(atlasProduct.getAtlasMissionName());
                    existing.setTargetName(atlasProduct.getTargetName());
                    existing.setStartTime(atlasProduct.getStartTime());
                    existing.setStopTime(atlasProduct.getStopTime());
                    existing.setAtlasLabelUrl(atlasProduct.getAtlasLabelUrl());
                    existing.setAtlasDataUrl(atlasProduct.getAtlasDataUrl());
                    existing.setAtlasBrowseUrl(atlasProduct.getAtlasBrowseUrl());
                    existing.setAtlasThumbnailUrl(atlasProduct.getAtlasThumbnailUrl());
                    existing.setFetchedAt(Instant.now());
                    return atlasProductRepository.save(existing);
                })
                .orElseGet(() -> {
                    atlasProduct.setFetchedAt(Instant.now());
                    return atlasProductRepository.save(atlasProduct);
                });
    }
}
