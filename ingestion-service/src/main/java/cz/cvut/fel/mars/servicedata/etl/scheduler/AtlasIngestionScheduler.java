package cz.cvut.fel.mars.servicedata.etl.scheduler;

import com.fasterxml.jackson.databind.JsonNode;
import cz.cvut.fel.mars.servicedata.domain.IngestionState;
import cz.cvut.fel.mars.servicedata.etl.extract.AtlasExtractPage;
import cz.cvut.fel.mars.servicedata.etl.extract.AtlasExtractRequest;
import cz.cvut.fel.mars.servicedata.etl.extract.AtlasIngestionProperties;
import cz.cvut.fel.mars.servicedata.etl.extract.AtlasSearchExtractor;
import cz.cvut.fel.mars.servicedata.etl.load.AtlasLoadService;
import cz.cvut.fel.mars.servicedata.etl.transfer.AtlasProductTransformer;
import cz.cvut.fel.mars.servicedata.etl.transfer.TransformedAtlasProduct;
import cz.cvut.fel.mars.servicedata.service.IngestionStateService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.Set;

@Component
public class AtlasIngestionScheduler {
    private final AtlasSearchExtractor atlasSearchExtractor;
    private final AtlasProductTransformer atlasProductTransformer;
    private final AtlasLoadService  atlasLoadService;
    private final IngestionStateService ingestionStateService;
    private final AtlasIngestionProperties atlasIngestionProperties;

    public AtlasIngestionScheduler(AtlasSearchExtractor atlasSearchExtractor, AtlasProductTransformer atlasProductTransformer, AtlasLoadService atlasLoadService, IngestionStateService ingestionStateService, AtlasIngestionProperties atlasIngestionProperties) {
        this.atlasSearchExtractor = atlasSearchExtractor;
        this.atlasProductTransformer = atlasProductTransformer;
        this.atlasLoadService = atlasLoadService;
        this.ingestionStateService = ingestionStateService;
        this.atlasIngestionProperties = atlasIngestionProperties;
    }

    @Scheduled(fixedDelayString = "${atlas.ingestion.schedule-ms:600000}")
    public void runAllProfiles(){
        Set<String> profilesToRun = atlasIngestionProperties.getProfiles().keySet();
        for (String profileName : profilesToRun){
            runProfile(profileName);
        }
    }

    public void runProfile(String profileName){
        IngestionState state = ingestionStateService.findByProfileKey(profileName);
        String after = state.getLastProductId();

        int pagesProcessed = 0;
        int productsProcessed = 0;

        int maxPages = Math.max(1, atlasIngestionProperties.getMaxPagesPerRun());
        int maxProducts = atlasIngestionProperties.getMaxProductsPerRun();

        while (pagesProcessed < maxPages) {
            AtlasExtractRequest atlasExtractRequest = new AtlasExtractRequest(
                    profileName,
                    null,
                    after,
                    List.of(),
                    java.util.Map.of()
            );
            AtlasExtractPage atlasExtractPage = atlasSearchExtractor.extract(atlasExtractRequest);
            if (atlasExtractPage.docs() == null || atlasExtractPage.docs().isEmpty()){
                break;
            }
            for (JsonNode doc : atlasExtractPage.docs()){
                Optional<TransformedAtlasProduct> opt = atlasProductTransformer.transform(doc);
                if (opt.isEmpty()){
                    continue;
                }
                atlasLoadService.loadProduct(profileName, opt.get());
                productsProcessed++;

                if (maxProducts > 0 && productsProcessed >= maxProducts) {
                    return;
                }
            }
            if (atlasExtractPage.lastProductIdOnPage() != null && !atlasExtractPage.lastProductIdOnPage().isBlank() && !atlasExtractPage.lastProductIdOnPage().equals(after)) {
                after = atlasExtractPage.lastProductIdOnPage();
                ingestionStateService.updateAfterLoadDoc(state, after);
                pagesProcessed++;
            } else {
                break;
            }
        }
    }
}
