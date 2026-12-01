package com.smartrecipe.dto;

public record RecipeIngredientDTO(
        Long ingredientId,
        String name,
        String category,
        String quantity,
        String unit,
        boolean optional) {
}
