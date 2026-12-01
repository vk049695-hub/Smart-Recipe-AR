package com.smartrecipe.dto;

public record IngredientDTO(
        Long id,
        String name,
        String category,
        String imageUrl) {
}
