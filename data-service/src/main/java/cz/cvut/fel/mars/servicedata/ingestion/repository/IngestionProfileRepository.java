package cz.cvut.fel.mars.servicedata.ingestion.repository;

import cz.cvut.fel.mars.servicedata.ingestion.domain.IngestionProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface IngestionProfileRepository extends JpaRepository<IngestionProfile, Long> {

    Optional<IngestionProfile> findByProfileKey(String profileKey);

    boolean existsByProfileKey(String profileKey);

    List<IngestionProfile> findByEnabledTrueOrderByProfileKeyAsc();

    List<IngestionProfile> findAllByOrderByProfileKeyAsc();
}
