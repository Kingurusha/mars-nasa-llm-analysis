package cz.cvut.fel.mars.servicedata.repository;

import cz.cvut.fel.mars.servicedata.domain.IngestionState;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface IngestionStateRepository extends JpaRepository<IngestionState, Long> {
    Optional<IngestionState> findByProfileKey(String key);
}
