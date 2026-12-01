package com.smartrecipe.dto;

public record RecognizedItemDTO(
        String name,
        double confidence,
        String engine) {
}
