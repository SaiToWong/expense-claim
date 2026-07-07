package com.ac002.expense.repo;

import com.ac002.expense.entity.ClaimAnalysisTaskEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ClaimAnalysisTaskRepository extends JpaRepository<ClaimAnalysisTaskEntity, Long> {
    Optional<ClaimAnalysisTaskEntity> findByRequestId(String requestId);
}
