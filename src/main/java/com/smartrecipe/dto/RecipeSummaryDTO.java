package com.smartrecipe.dto;

import java.util.List;

public record RecipeSummaryDTO(
        Long id,
        String name,
        String description,
        Integer preparationTime,
        String difficulty,
        String imageUrl,
        List<String> vegetables) {
}
