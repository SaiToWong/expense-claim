package com.ac002.expense.repo;

import com.ac002.expense.entity.ClaimAnalysisRunEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ClaimAnalysisRunRepository extends JpaRepository<ClaimAnalysisRunEntity, Long> {
    Optional<ClaimAnalysisRunEntity> findTopByClaimIdOrderByTriggeredAtDesc(Long claimId);
}
