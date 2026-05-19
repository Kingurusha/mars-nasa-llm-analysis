package cz.cvut.fel.mars.servicedata.ingestion.etl.transform;

import cz.cvut.fel.mars.servicedata.catalog.domain.AtlasProduct;

import java.util.List;

public record TransformedAtlasProduct(
        AtlasProduct atlasProduct,
        List<DownloadTask> downloadTasks
) {
}
