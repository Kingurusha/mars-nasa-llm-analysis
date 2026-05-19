package cz.cvut.fel.mars.servicedata.ingestion.repository;

import cz.cvut.fel.mars.servicedata.ingestion.domain.IngestionState;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface IngestionStateRepository extends JpaRepository<IngestionState, Long> {
    Optional<IngestionState> findByProfileKey(String key);
}
