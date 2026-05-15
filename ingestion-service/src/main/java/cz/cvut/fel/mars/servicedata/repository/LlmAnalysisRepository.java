package cz.cvut.fel.mars.servicedata.repository;

import cz.cvut.fel.mars.servicedata.domain.LlmAnalysis;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface LlmAnalysisRepository extends JpaRepository<LlmAnalysis, Integer> {

}
