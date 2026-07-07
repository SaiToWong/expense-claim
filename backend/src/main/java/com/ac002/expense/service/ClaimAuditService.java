package com.ac002.expense.service;

import com.ac002.expense.dto.ActionLogItemResponse;
import com.ac002.expense.entity.ClaimActionLogEntity;
import com.ac002.expense.repo.ClaimActionLogRepository;
import com.ac002.expense.util.Jsons;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.util.List;

@Service
public class ClaimAuditService {
    private final ClaimActionLogRepository claimActionLogRepository;
    private final Jsons jsons;

    public ClaimAuditService(ClaimActionLogRepository claimActionLogRepository, Jsons jsons) {
        this.claimActionLogRepository = claimActionLogRepository;
        this.jsons = jsons;
    }

    public void log(Long claimId, String actionType, String actor, String actionComment, Object payload) {
        ClaimActionLogEntity entity = new ClaimActionLogEntity();
        entity.setClaimId(claimId);
        entity.setActionType(actionType);
        entity.setActor(actor);
        entity.setActionComment(actionComment);
        entity.setPayloadJson(payload == null ? null : jsons.write(payload));
        entity.setCreatedAt(OffsetDateTime.now());
        claimActionLogRepository.save(entity);
    }

    public List<ActionLogItemResponse> history(Long claimId) {
        return claimActionLogRepository.findAllByClaimIdOrderByCreatedAtDescIdDesc(claimId).stream()
                .map(log -> new ActionLogItemResponse(
                        log.getId(),
                        log.getActionType(),
                        log.getActor(),
                        log.getActionComment(),
                        jsons.readValue(log.getPayloadJson()),
                        log.getCreatedAt()
                ))
                .toList();
    }
}
