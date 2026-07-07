package com.ac002.expense.service;

import com.ac002.expense.dto.AnalysisRunResponse;
import com.ac002.expense.dto.FieldSuggestionResponse;
import com.ac002.expense.dto.FieldSuggestionsResponse;
import com.ac002.expense.entity.ClaimAnalysisRunEntity;
import com.ac002.expense.entity.ClaimFieldSuggestionEntity;
import com.ac002.expense.repo.ClaimAnalysisRunRepository;
import com.ac002.expense.repo.ClaimFieldSuggestionRepository;
import com.ac002.expense.util.Jsons;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AnalysisQueryService {
    private final ClaimAnalysisRunRepository runRepository;
    private final ClaimFieldSuggestionRepository suggestionRepository;
    private final ClaimAccessService claimAccess;
    private final Jsons jsons;

    public AnalysisQueryService(ClaimAnalysisRunRepository runRepository,
                                ClaimFieldSuggestionRepository suggestionRepository,
                                ClaimAccessService claimAccess,
                                Jsons jsons) {
        this.runRepository = runRepository;
        this.suggestionRepository = suggestionRepository;
        this.claimAccess = claimAccess;
        this.jsons = jsons;
    }

    public AnalysisRunResponse latestRun(Long claimId) {
        claimAccess.requireExists(claimId);
        RunWithSuggestions bundle = loadLatest(claimId);
        return new AnalysisRunResponse(
                bundle.run().getId(),
                bundle.run().getClaimId(),
                bundle.run().getAnalysisType(),
                bundle.run().getTriggeredBy(),
                bundle.run().getTriggeredAt(),
                jsons.readMap(bundle.run().getRawResultJson()),
                bundle.suggestions().size(),
                bundle.suggestions());
    }

    public FieldSuggestionsResponse latestSuggestions(Long claimId) {
        claimAccess.requireExists(claimId);
        RunWithSuggestions bundle = loadLatest(claimId);
        return new FieldSuggestionsResponse(
                claimId, bundle.run().getId(), bundle.suggestions().size(), bundle.suggestions());
    }

    private RunWithSuggestions loadLatest(Long claimId) {
        ClaimAnalysisRunEntity run = runRepository.findTopByClaimIdOrderByTriggeredAtDesc(claimId)
                .orElseThrow(() -> new IllegalArgumentException("No analysis run found"));
        List<ClaimFieldSuggestionEntity> entities =
                suggestionRepository.findAllByClaimIdAndAnalysisRunIdOrderByIdAsc(claimId, run.getId());
        List<FieldSuggestionResponse> suggestions = entities.stream().map(this::toSuggestion).toList();
        return new RunWithSuggestions(run, suggestions);
    }

    private FieldSuggestionResponse toSuggestion(ClaimFieldSuggestionEntity entity) {
        return new FieldSuggestionResponse(
                entity.getId(), entity.getClaimId(), entity.getAnalysisRunId(), entity.getFieldKey(),
                jsons.readValue(entity.getSuggestedValueJson()), entity.getSourceSnippet(),
                entity.getConfidence(), entity.getSourceAttachmentId(), entity.getSourcePage(),
                entity.getCreatedBy(), entity.getCreatedAt());
    }

    private record RunWithSuggestions(ClaimAnalysisRunEntity run, List<FieldSuggestionResponse> suggestions) {}
}
