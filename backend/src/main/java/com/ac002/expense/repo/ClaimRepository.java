package com.ac002.expense.repo;

import com.ac002.expense.entity.ClaimEntity;
import com.ac002.expense.entity.ClaimStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ClaimRepository extends JpaRepository<ClaimEntity, Long> {
    Optional<ClaimEntity> findByClaimNo(String claimNo);
    List<ClaimEntity> findAllByStatusOrderByUpdatedAtDesc(ClaimStatus status);
    List<ClaimEntity> findAllByStatusInOrderByUpdatedAtDesc(Collection<ClaimStatus> statuses);
    List<ClaimEntity> findAllByIdInOrderByUpdatedAtDesc(Collection<Long> ids);
    boolean existsByStatusAndIdIn(ClaimStatus status, Collection<Long> ids);
}
