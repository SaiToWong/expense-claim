package com.ac002.expense.service;

import com.ac002.expense.dto.WorkflowPermissionsResponse;
import com.ac002.expense.entity.ClaimEntity;
import com.ac002.expense.entity.ClaimStatus;
import com.ac002.expense.repo.ClaimActionLogRepository;
import com.ac002.expense.repo.ClaimRepository;
import com.ac002.expense.security.UserContext;
import com.ac002.expense.security.UserRole;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.Objects;

/**
 * Single-responsibility gateway for claim lookup, optimistic locking, workflow permissions,
 * and role-based authorization at the service layer.
 */
@Service
public class ClaimAccessService {
    private final ClaimRepository claimRepository;
    private final ClaimActionLogRepository claimActionLogRepository;

    public ClaimAccessService(ClaimRepository claimRepository,
                              ClaimActionLogRepository claimActionLogRepository) {
        this.claimRepository = claimRepository;
        this.claimActionLogRepository = claimActionLogRepository;
    }

    public ClaimEntity requireClaim(Long claimId) {
        if (claimId == null) {
            throw new IllegalArgumentException("claimId must not be null");
        }
        return claimRepository.findById(claimId)
                .orElseThrow(() -> new IllegalArgumentException("Claim not found: " + claimId));
    }

    public void requireExists(Long claimId) {
        if (claimId == null || !claimRepository.existsById(claimId)) {
            throw new IllegalArgumentException("Claim not found: " + claimId);
        }
    }

    public void requireVersion(ClaimEntity claim, Long expectedVersion) {
        if (expectedVersion != null && !Objects.equals(claim.getVersion(), expectedVersion)) {
            throw new IllegalStateException(
                    "Claim version mismatch, expected=" + expectedVersion + ", actual=" + claim.getVersion());
        }
    }

    public void requireApplicantEditable(ClaimEntity claim) {
        requireStatus(claim, ClaimStatus.DRAFT, ClaimStatus.RETURNED);
    }

    public void requireStatus(ClaimEntity claim, ClaimStatus... allowed) {
        if (claim.getStatus() == null) {
            throw new IllegalStateException("Claim status is not set");
        }
        boolean ok = Arrays.stream(allowed).anyMatch(s -> s == claim.getStatus());
        if (!ok) {
            throw new IllegalStateException(
                    "Claim status " + claim.getStatus() + " is not allowed; expected one of " + Arrays.toString(allowed));
        }
    }

    /**
     * Ensures a non-null authenticated user is present and holds the required role.
     */
    public UserContext requireRole(UserContext userContext, UserRole requiredRole) {
        UserContext user = requireAuthenticated(userContext);
        user.requireRole(requiredRole);
        return user;
    }

    /**
     * Returns the stable actor id for audit trails; never falls back to hard-coded demo identities.
     */
    public String requireActor(UserContext userContext) {
        return requireAuthenticated(userContext).actorId();
    }

    public WorkflowPermissionsResponse permissions(ClaimEntity claim) {
        boolean applicantEditable = claim.getStatus() == ClaimStatus.DRAFT
                || claim.getStatus() == ClaimStatus.RETURNED;
        boolean approverActionable = claim.getStatus() == ClaimStatus.SUBMITTED;
        boolean accountsEditable = claim.getStatus() == ClaimStatus.APPROVED;
        boolean completedLocked = claim.getStatus() == ClaimStatus.COMPLETED;
        return new WorkflowPermissionsResponse(
                applicantEditable, applicantEditable, applicantEditable,
                approverActionable, accountsEditable, completedLocked);
    }

    public ClaimEntity save(ClaimEntity claim) {
        return claimRepository.save(claim);
    }

    public void requireApplicantOwnership(String actor, Long claimId) {
        if (actor == null || actor.isBlank()) {
            throw new AccessDeniedException("Authentication required");
        }
        if (claimId == null || !claimActionLogRepository.findClaimIdsCreatedBy(actor).contains(claimId)) {
            throw new AccessDeniedException("Claim does not belong to the current applicant");
        }
    }

    /**
     * Allows applicants to access only their own claims, while workflow roles
     * (approver, accounts / finance) may read claims that exist in the system.
     */
    public void requireClaimReadAccess(UserContext userContext, Long claimId) {
        UserContext user = requireAuthenticated(userContext);
        if (user.hasRole(UserRole.APPROVER) || user.hasRole(UserRole.ACCOUNTS)) {
            requireExists(claimId);
            return;
        }
        if (user.hasRole(UserRole.APPLICANT)) {
            requireApplicantOwnership(user.actorId(), claimId);
            return;
        }
        throw new AccessDeniedException("Access denied");
    }

    private UserContext requireAuthenticated(UserContext userContext) {
        if (userContext == null) {
            throw new AccessDeniedException("Authentication required");
        }
        return userContext;
    }
}
