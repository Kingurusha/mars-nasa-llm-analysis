package cz.cvut.fel.mars.servicedata.etl.transfer;

import com.fasterxml.jackson.databind.JsonNode;
import cz.cvut.fel.mars.servicedata.domain.AtlasProduct;
import cz.cvut.fel.mars.servicedata.domain.StoredObjectKind;
import cz.cvut.fel.mars.servicedata.service.AtlasProductService;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.apache.commons.lang3.StringUtils.firstNonBlank;

@Component
public class AtlasProductTransformer {

    private final AtlasProductService atlasProductService;

    public AtlasProductTransformer(AtlasProductService atlasProductService) {
        this.atlasProductService = atlasProductService;
    }

    public Optional<TransformedAtlasProduct> transform(JsonNode jsonNode) {
        AtlasProduct atlasProduct = new AtlasProduct();
        String productId = readFirstText(jsonNode, "PRODUCT_ID");
        if (productId == null) {return Optional.empty();}

        String atlasProductType = readFirstText(jsonNode, "ATLAS_PRODUCT_TYPE");
        String instrumentId = readFirstText(jsonNode, "INSTRUMENT_ID");
        String instrumentHostId = readFirstText(jsonNode, "INSTRUMENT_HOST_ID");

        atlasProduct.setProductId(productId);
        atlasProduct.setAtlasProductType(atlasProductType);
        atlasProduct.setInstrumentId(instrumentId);
        atlasProduct.setInstrumentHostId(instrumentHostId);

        atlasProduct.setAtlasSpacecraftName(readFirstText(jsonNode, "ATLAS_SPACECRAFT_NAME"));
        atlasProduct.setAtlasMissionName(readFirstText(jsonNode, "ATLAS_MISSION_NAME"));
        atlasProduct.setTargetName(firstNonBlank(
                readFirstText(jsonNode, "TARGET_NAME"),
                readFirstText(jsonNode, "TARGET"),
                readFirstText(jsonNode, "target")
        ));

        atlasProduct.setStartTime(parseInstantOrNull(firstNonBlank(
                readFirstText(jsonNode, "START_TIME"),
                readFirstText(jsonNode, "start-time"),
                readFirstText(jsonNode, "OBSERVATION_START_TIME")
        )));
        atlasProduct.setStopTime(parseInstantOrNull(firstNonBlank(
                readFirstText(jsonNode, "STOP_TIME"),
                readFirstText(jsonNode, "stop-time")
        )));

        atlasProduct.setAtlasLabelUrl(readFirstText(jsonNode, "ATLAS_LABEL_URL"));
        atlasProduct.setAtlasDataUrl(readFirstText(jsonNode, "ATLAS_DATA_URL"));
        atlasProduct.setAtlasBrowseUrl(readFirstText(jsonNode, "ATLAS_BROWSE_URL"));
        atlasProduct.setAtlasThumbnailUrl(readFirstText(jsonNode, "ATLAS_THUMBNAIL_URL"));

        List<DownloadTask> downloadTasks = new ArrayList<>();

        downloadTasks.add(new DownloadTask(StoredObjectKind.BROWSE, atlasProduct.getAtlasBrowseUrl()));

        return Optional.of(new TransformedAtlasProduct(atlasProduct, downloadTasks));
    }

    private String readFirstText(JsonNode doc, String fieldName) {
        JsonNode node = doc.get(fieldName);
        if (node == null || node.isNull()) {return null;}
        String v;
        if (node.isArray() && !node.isEmpty()) {
            v = node.get(0).asText();
        } else {
            v = node.asText(null);
        }
        return v.trim();
    }
    private Instant parseInstantOrNull(String time) {
        if (time == null) {return null;}
        try {
            return Instant.parse(time);
        } catch (DateTimeParseException e) {
            return null;
        }
    }
}
