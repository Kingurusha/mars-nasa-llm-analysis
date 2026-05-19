package cz.cvut.fel.mars.servicedata.catalog.service;

import cz.cvut.fel.mars.servicedata.catalog.domain.AtlasProduct;
import cz.cvut.fel.mars.servicedata.catalog.repository.AtlasProductRepository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
@Transactional
public class AtlasProductService {
    private final AtlasProductRepository atlasProductRepository;

    public AtlasProductService(AtlasProductRepository atlasProductRepository) {
        this.atlasProductRepository = atlasProductRepository;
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
