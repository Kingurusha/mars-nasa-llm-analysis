package cz.cvut.fel.mars.serviceweb.repository;

import cz.cvut.fel.mars.serviceweb.domain.UserCollection;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserCollectionRepository extends JpaRepository<UserCollection, UUID> {

    List<UserCollection> findAllByUserIdOrderByCreatedAtDesc(UUID userId);

    Optional<UserCollection> findByIdAndUserId(UUID id, UUID userId);

    @EntityGraph(attributePaths = "images")
    Optional<UserCollection> findWithImagesByIdAndUserId(UUID id, UUID userId);
}
