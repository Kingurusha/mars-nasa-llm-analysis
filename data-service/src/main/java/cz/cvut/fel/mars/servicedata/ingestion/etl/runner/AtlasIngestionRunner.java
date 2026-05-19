package cz.cvut.fel.mars.servicedata.ingestion.etl.runner;

import com.fasterxml.jackson.databind.JsonNode;
import cz.cvut.fel.mars.servicedata.ingestion.domain.IngestionProfile;
import cz.cvut.fel.mars.servicedata.ingestion.domain.IngestionState;
import cz.cvut.fel.mars.servicedata.ingestion.etl.extract.AtlasExtractPage;
import cz.cvut.fel.mars.servicedata.ingestion.etl.extract.AtlasExtractRequest;
import cz.cvut.fel.mars.servicedata.ingestion.etl.extract.AtlasSearchExtractor;
import cz.cvut.fel.mars.servicedata.ingestion.etl.load.AtlasLoadService;
import cz.cvut.fel.mars.servicedata.ingestion.etl.transform.AtlasProductTransformer;
import cz.cvut.fel.mars.servicedata.ingestion.etl.transform.TransformedAtlasProduct;
import cz.cvut.fel.mars.servicedata.ingestion.service.IngestionProfileService;
import cz.cvut.fel.mars.servicedata.ingestion.service.IngestionStateService;
import org.springframework.stereotype.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@Component
public class AtlasIngestionRunner {

    private final AtlasSearchExtractor atlasSearchExtractor;
    private final AtlasProductTransformer atlasProductTransformer;
    private final AtlasLoadService atlasLoadService;
    private final IngestionStateService ingestionStateService;
    private final IngestionProfileService ingestionProfileService;
    private static final Logger log = LoggerFactory.getLogger(AtlasIngestionRunner.class);

    public AtlasIngestionRunner(
            AtlasSearchExtractor atlasSearchExtractor,
            AtlasProductTransformer atlasProductTransformer,
            AtlasLoadService atlasLoadService,
            IngestionStateService ingestionStateService,
            IngestionProfileService ingestionProfileService
    ) {
        this.atlasSearchExtractor = atlasSearchExtractor;
        this.atlasProductTransformer = atlasProductTransformer;
        this.atlasLoadService = atlasLoadService;
        this.ingestionStateService = ingestionStateService;
        this.ingestionProfileService = ingestionProfileService;
    }

    public void runAllProfiles() {
        List<IngestionProfile> profilesToRun = ingestionProfileService.findEnabledProfiles();

        if (profilesToRun.isEmpty()) {
            log.info("No enabled ingestion profiles found");
            return;
        }

        for (IngestionProfile profile : profilesToRun) {
            runProfile(profile);
        }
    }

    public void runProfile(IngestionProfile profile) {
        String profileKey = profile.getProfileKey();

        IngestionState state = ingestionStateService.findByProfileKey(profileKey);
        int nextStart = state.getNextStart() == null ? 0 : Math.max(0, state.getNextStart());

        int pagesProcessed = 0;
        int productsProcessed = 0;

        int maxPages = normalizeMaxPages(profile.getMaxPagesPerRun());
        int maxProducts = normalizeMaxProducts(profile.getMaxProductsPerRun());

        while (pagesProcessed < maxPages) {
            if (!isProfileStillEnabled(profileKey)) {
                log.info("Stopping ingestion for disabled profile: {}", profileKey);
                return;
            }

            int pageStart = nextStart;

            AtlasExtractRequest atlasExtractRequest = new AtlasExtractRequest(
                    profile,
                    null,
                    pageStart,
                    List.of(),
                    Map.of()
            );

            AtlasExtractPage atlasExtractPage = atlasSearchExtractor.extract(atlasExtractRequest);

            if (atlasExtractPage.docs() == null || atlasExtractPage.docs().isEmpty()) {
                break;
            }

            for (int i = 0; i < atlasExtractPage.docs().size(); i++) {
                JsonNode doc = atlasExtractPage.docs().get(i);

                if (!isProfileStillEnabled(profileKey)) {
                    log.info("Stopping ingestion for disabled profile: {}", profileKey);
                    return;
                }

                Optional<TransformedAtlasProduct> opt = atlasProductTransformer.transform(doc);

                String processedProductId = null;

                if (opt.isPresent()) {
                    TransformedAtlasProduct transformedProduct = opt.get();
                    processedProductId = transformedProduct.atlasProduct().getProductId();

                    atlasLoadService.loadProduct(profileKey, transformedProduct);
                    productsProcessed++;
                }

                nextStart = pageStart + i + 1;

                ingestionStateService.updateAfterProcessedDoc(
                        state,
                        processedProductId,
                        nextStart
                );

                if (maxProducts > 0 && productsProcessed >= maxProducts) {
                    return;
                }
            }

            pagesProcessed++;
        }
    }

    public void runProfile(String profileKey) {
        ingestionProfileService.findByProfileKey(profileKey)
                .filter(IngestionProfile::isEnabled)
                .ifPresentOrElse(
                        this::runProfile,
                        () -> log.warn("Enabled ingestion profile not found: {}", profileKey)
                );
    }

    private boolean isProfileStillEnabled(String profileKey) {
        return ingestionProfileService.findByProfileKey(profileKey)
                .map(IngestionProfile::isEnabled)
                .orElse(false);
    }

    private int normalizeMaxPages(Integer maxPagesPerRun) {
        if (maxPagesPerRun == null || maxPagesPerRun <= 0) {
            return 1;
        }

        return maxPagesPerRun;
    }

    private int normalizeMaxProducts(Integer maxProductsPerRun) {
        if (maxProductsPerRun == null) {
            return 0;
        }

        return Math.max(0, maxProductsPerRun);
    }
}
