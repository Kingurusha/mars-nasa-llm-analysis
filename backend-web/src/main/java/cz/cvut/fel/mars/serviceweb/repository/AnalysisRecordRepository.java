package cz.cvut.fel.mars.serviceweb.repository;

import cz.cvut.fel.mars.serviceweb.domain.AnalysisRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AnalysisRecordRepository extends JpaRepository<AnalysisRecord, UUID> {

    List<AnalysisRecord> findAllByUserIdOrderByCreatedAtDesc(UUID userId);

    Optional<AnalysisRecord> findByIdAndUserId(UUID id, UUID userId);
}
