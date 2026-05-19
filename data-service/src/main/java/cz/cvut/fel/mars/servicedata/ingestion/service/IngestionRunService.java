package cz.cvut.fel.mars.servicedata.ingestion.service;

import cz.cvut.fel.mars.servicedata.ingestion.etl.runner.AtlasIngestionRunner;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskExecutor;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.atomic.AtomicBoolean;

@Service
public class IngestionRunService {

    private final AtlasIngestionRunner atlasIngestionRunner;
    private final TaskExecutor ingestionTaskExecutor;
    private static final Logger log = LoggerFactory.getLogger(IngestionRunService.class);

    private final AtomicBoolean running = new AtomicBoolean(false);
    private volatile String currentRunDescription;

    public IngestionRunService(
            AtlasIngestionRunner atlasIngestionRunner,
            @Qualifier("ingestionTaskExecutor") TaskExecutor ingestionTaskExecutor
    ) {
        this.atlasIngestionRunner = atlasIngestionRunner;
        this.ingestionTaskExecutor = ingestionTaskExecutor;
    }

    public boolean tryRunProfileAsync(String profileKey) {
        if (profileKey == null || profileKey.isBlank()) {
            return false;
        }

        return tryStartRun(
                "profile:" + profileKey.trim(),
                () -> atlasIngestionRunner.runProfile(profileKey.trim())
        );
    }

    public boolean tryRunAllProfilesAsync() {
        return tryStartRun(
                "all-enabled-profiles",
                atlasIngestionRunner::runAllProfiles
        );
    }

    public boolean isRunning() {
        return running.get();
    }

    public String getCurrentRunDescription() {
        return currentRunDescription;
    }

    private boolean tryStartRun(String description, Runnable runTask) {
        if (!running.compareAndSet(false, true)) {
            return false;
        }

        currentRunDescription = description;

        ingestionTaskExecutor.execute(() -> {
            try {
                runTask.run();
            } catch (Exception e) {
                log.error("Failed ingestion run: {}", description, e);
            } finally {
                currentRunDescription = null;
                running.set(false);
            }
        });

        return true;
    }
}
