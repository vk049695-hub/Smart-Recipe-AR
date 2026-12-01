package com.smartrecipe.dto;

public record CookingStepDTO(
        Integer stepNumber,
        String instruction,
        Integer durationSeconds) {
}
