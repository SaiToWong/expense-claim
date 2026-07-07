package com.ac002.expense.repo;

import com.ac002.expense.entity.ClaimFieldSuggestionEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ClaimFieldSuggestionRepository extends JpaRepository<ClaimFieldSuggestionEntity, Long> {
    List<ClaimFieldSuggestionEntity> findAllByClaimIdAndAnalysisRunIdOrderByIdAsc(Long claimId, Long analysisRunId);
}
