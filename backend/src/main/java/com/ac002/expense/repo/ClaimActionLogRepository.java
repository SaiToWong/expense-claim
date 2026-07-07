package com.ac002.expense.repo;

import com.ac002.expense.entity.ClaimActionLogEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ClaimActionLogRepository extends JpaRepository<ClaimActionLogEntity, Long> {
    List<ClaimActionLogEntity> findAllByClaimIdOrderByCreatedAtDescIdDesc(Long claimId);

    @Query("""
            SELECT DISTINCT l.claimId FROM ClaimActionLogEntity l
            WHERE l.actionType = 'CREATE_CLAIM' AND l.actor = :actor
            """)
    List<Long> findClaimIdsCreatedBy(@Param("actor") String actor);
}
