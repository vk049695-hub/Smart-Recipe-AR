package com.smartrecipe.dto;

import java.util.List;

public record RecipeDetailDTO(
        Long id,
        String name,
        String description,
        Integer preparationTime,
        String difficulty,
        String imageUrl,
        List<RecipeIngredientDTO> ingredients,
        List<CookingStepDTO> steps) {
}
