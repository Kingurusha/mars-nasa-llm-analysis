package cz.cvut.fel.mars.servicedata.etl.transfer;

import cz.cvut.fel.mars.servicedata.domain.StoredObjectKind;

public record DownloadTask (
        StoredObjectKind storedObjectKind,
        String url
){}
