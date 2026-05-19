package cz.cvut.fel.mars.serviceweb.repository;

import cz.cvut.fel.mars.serviceweb.domain.CollectionImage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface CollectionImageRepository extends JpaRepository<CollectionImage, UUID> {

    boolean existsByCollectionIdAndImageId(UUID collectionId, String imageId);

    Optional<CollectionImage> findByCollectionIdAndImageId(UUID collectionId, String imageId);
}
