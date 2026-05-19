package cz.cvut.fel.mars.servicedata.ingestion.etl.transform;

import com.fasterxml.jackson.databind.JsonNode;
import cz.cvut.fel.mars.servicedata.catalog.domain.AtlasProduct;
import cz.cvut.fel.mars.servicedata.catalog.domain.StoredObjectKind;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.apache.commons.lang3.StringUtils.firstNonBlank;

@Component
public class AtlasProductTransformer {

    public Optional<TransformedAtlasProduct> transform(JsonNode jsonNode) {
        AtlasProduct atlasProduct = new AtlasProduct();

        String productId = readFirstText(jsonNode, "PRODUCT_ID");

        if (productId == null) {
            return Optional.empty();
        }

        String atlasProductType = readFirstText(jsonNode, "ATLAS_PRODUCT_TYPE");
        String instrumentId = readFirstText(jsonNode, "INSTRUMENT_ID");
        String rawInstrumentHostId = readFirstText(jsonNode, "INSTRUMENT_HOST_ID");
        String rawMissionName = readFirstText(jsonNode, "ATLAS_MISSION_NAME");

        String normalizedInstrumentHostId = normalizeInstrumentHostId(
                rawInstrumentHostId,
                rawMissionName
        );

        String normalizedMissionName = normalizeMissionName(
                rawMissionName,
                normalizedInstrumentHostId
        );

        atlasProduct.setProductId(productId);
        atlasProduct.setAtlasProductType(atlasProductType);
        atlasProduct.setInstrumentId(instrumentId);
        atlasProduct.setInstrumentHostId(normalizedInstrumentHostId);

        atlasProduct.setAtlasSpacecraftName(readFirstText(jsonNode, "ATLAS_SPACECRAFT_NAME"));
        atlasProduct.setAtlasMissionName(normalizedMissionName);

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

        downloadTasks.add(
                new DownloadTask(
                        StoredObjectKind.BROWSE,
                        atlasProduct.getAtlasBrowseUrl()
                )
        );

        return Optional.of(new TransformedAtlasProduct(atlasProduct, downloadTasks));
    }

    private String normalizeMissionName(String missionName, String instrumentHostId) {
        String normalizedMissionName = normalizeBlank(missionName);
        String normalizedInstrumentHostId = normalizeBlank(instrumentHostId);

        if (normalizedInstrumentHostId == null) {
            return normalizedMissionName;
        }

        if ("MRO".equalsIgnoreCase(normalizedInstrumentHostId)
                && "Mars Reconnaissance Orbiter".equalsIgnoreCase(normalizedMissionName)) {
            return "MRO";
        }

        if ("ODY".equalsIgnoreCase(normalizedInstrumentHostId)
                && "2001 Mars Odyssey".equalsIgnoreCase(normalizedMissionName)) {
            return "ODY";
        }

        return normalizedMissionName;
    }

    private String readFirstText(JsonNode doc, String fieldName) {
        JsonNode node = doc.get(fieldName);

        if (node == null || node.isNull()) {
            return null;
        }

        String value;

        if (node.isArray()) {
            if (node.isEmpty()) {
                return null;
            }

            value = node.get(0).asText(null);
        } else {
            value = node.asText(null);
        }

        return normalizeBlank(value);
    }

    private String normalizeBlank(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }

        return value.trim();
    }

    private Instant parseInstantOrNull(String time) {
        if (time == null) {
            return null;
        }

        try {
            return Instant.parse(time);
        } catch (DateTimeParseException e) {
            return null;
        }
    }
    private String normalizeInstrumentHostId(String instrumentHostId, String missionName) {
        String normalizedInstrumentHostId = normalizeBlank(instrumentHostId);
        String normalizedMissionName = normalizeBlank(missionName);

        if (normalizedInstrumentHostId != null) {
            return normalizedInstrumentHostId;
        }

        if ("Mars Reconnaissance Orbiter".equalsIgnoreCase(normalizedMissionName)) {
            return "MRO";
        }

        if ("2001 Mars Odyssey".equalsIgnoreCase(normalizedMissionName)) {
            return "ODY";
        }

        return null;
    }
}
