package com.smartrecipe.dto;

import java.util.List;

public record MatchResultDTO(
        Long id,
        String name,
        String description,
        Integer preparationTime,
        String difficulty,
        String imageUrl,
        Integer matchPercent,
        List<String> matchedVegetables,
        List<String> missingVegetables,
        List<RecipeIngredientDTO> additionalIngredients) {
}
