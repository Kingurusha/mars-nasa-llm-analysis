package cz.cvut.fel.mars.serviceweb.common.mapper;

import cz.cvut.fel.mars.serviceweb.controller.dto.collection.CollectionDetailsResponse;
import cz.cvut.fel.mars.serviceweb.controller.dto.collection.CollectionImageResponse;
import cz.cvut.fel.mars.serviceweb.controller.dto.collection.CollectionSummaryResponse;
import cz.cvut.fel.mars.serviceweb.domain.CollectionImage;
import cz.cvut.fel.mars.serviceweb.domain.UserCollection;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class CollectionMapper {

    public CollectionSummaryResponse toSummary(UserCollection collection) {
        return new CollectionSummaryResponse(
                collection.getId(),
                collection.getName(),
                collection.getDescription(),
                collection.getImages().size(),
                collection.getCreatedAt(),
                collection.getUpdatedAt()
        );
    }

    public CollectionDetailsResponse toDetails(UserCollection collection) {
        List<CollectionImageResponse> images = collection.getImages()
                .stream()
                .map(this::toImageResponse)
                .toList();

        return new CollectionDetailsResponse(
                collection.getId(),
                collection.getName(),
                collection.getDescription(),
                images,
                collection.getCreatedAt(),
                collection.getUpdatedAt()
        );
    }

    public CollectionImageResponse toImageResponse(CollectionImage image) {
        return new CollectionImageResponse(
                image.getId(),
                image.getImageId(),
                image.getMission(),
                image.getInstrument(),
                image.getTarget(),
                image.getThumbnailUrl(),
                image.getBrowseUrl(),
                image.getImageFileUrl(),
                image.getAddedAt()
        );
    }
}
