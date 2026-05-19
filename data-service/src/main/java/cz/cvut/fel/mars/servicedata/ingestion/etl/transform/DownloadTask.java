package cz.cvut.fel.mars.servicedata.ingestion.etl.transform;

import cz.cvut.fel.mars.servicedata.catalog.domain.StoredObjectKind;

public record DownloadTask(
        StoredObjectKind storedObjectKind,
        String url
) {
}
