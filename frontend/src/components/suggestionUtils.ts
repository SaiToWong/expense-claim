import { FieldSuggestionResponse } from '../types/claimAnalysis.types';

export function buildSuggestionMap(suggestions: FieldSuggestionResponse[] | undefined | null): Record<string, FieldSuggestionResponse> {
  if (!suggestions?.length) return {};
  return suggestions.reduce<Record<string, FieldSuggestionResponse>>((acc, item) => {
    acc[item.fieldKey] = item;
    return acc;
  }, {});
}

export function hasSuggestionForField(fieldKey: string, suggestionMap: Record<string, FieldSuggestionResponse>): boolean {
  return !!suggestionMap[fieldKey];
}
