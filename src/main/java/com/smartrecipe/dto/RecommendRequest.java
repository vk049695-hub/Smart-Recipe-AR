package com.smartrecipe.dto;

import jakarta.validation.constraints.NotEmpty;
import java.util.List;

public record RecommendRequest(
        @NotEmpty(message = "ingredients list must not be empty")
        List<String> ingredients,
        Integer minMatchPercent) {

    public int effectiveMinMatchPercent() {
        if (minMatchPercent == null) {
            return 0;
        }
        return Math.max(0, Math.min(100, minMatchPercent));
    }
}
