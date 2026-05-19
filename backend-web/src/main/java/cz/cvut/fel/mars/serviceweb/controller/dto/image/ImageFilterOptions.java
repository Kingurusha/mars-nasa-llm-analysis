package cz.cvut.fel.mars.serviceweb.controller.dto.image;

import java.util.List;

public record ImageFilterOptions(
        List<String> missions,
        List<String> instruments
) {
}
