package com.smartrecipe.dto;

import java.util.List;

public record RecognizeResponseDTO(
        String engine,
        String note,
        List<RecognizedItemDTO> recognized) {
}
