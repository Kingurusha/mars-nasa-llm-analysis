package cz.cvut.fel.mars.servicedata.etl.transfer;

import cz.cvut.fel.mars.servicedata.domain.AtlasProduct;

import java.util.List;

public record TransformedAtlasProduct (
        AtlasProduct atlasProduct,
        List<DownloadTask> downloadTasks
){}
