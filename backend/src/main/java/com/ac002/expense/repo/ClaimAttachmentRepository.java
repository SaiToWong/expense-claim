package com.ac002.expense.repo;

import com.ac002.expense.entity.ClaimAttachmentEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ClaimAttachmentRepository extends JpaRepository<ClaimAttachmentEntity, Long> {
    List<ClaimAttachmentEntity> findAllByClaimIdAndDeletedFlagFalseOrderByUploadedAtDesc(Long claimId);
    List<ClaimAttachmentEntity> findAllByClaimIdAndIdInAndDeletedFlagFalse(Long claimId, Collection<Long> ids);
    Optional<ClaimAttachmentEntity> findByIdAndClaimIdAndDeletedFlagFalse(Long id, Long claimId);
}
