package cz.cvut.fel.mars.servicedata.ingestion.etl.extract;

import com.fasterxml.jackson.databind.JsonNode;

import java.util.List;

public record AtlasExtractPage (
        List<JsonNode> docs,
        String lastProductIdOnPage,
        long numFound
){}
