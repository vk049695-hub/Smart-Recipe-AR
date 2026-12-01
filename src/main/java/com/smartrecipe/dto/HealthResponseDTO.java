package com.smartrecipe.dto;

public record HealthResponseDTO(
        String status,
        String database,
        long recipeCount,
        long ingredientCount) {
}
