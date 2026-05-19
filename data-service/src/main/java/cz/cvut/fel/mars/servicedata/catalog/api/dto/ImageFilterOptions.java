package cz.cvut.fel.mars.servicedata.catalog.api.dto;

import java.util.List;

public record ImageFilterOptions(
        List<String> missions,
        List<String> instruments
) {
}
