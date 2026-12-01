package com.smartrecipe.service.recognition;

import com.smartrecipe.dto.RecognizedItemDTO;
import java.awt.image.BufferedImage;
import java.util.List;

/**
 * Modular contract for vegetable recognition engines.
 *
 * The application ships with a simple color-heuristic engine. To plug in a
 * real trained model later (e.g. TensorFlow SavedModel served over HTTP, or
 * a browser-side TensorFlow.js model), implement this interface and register
 * it as a Spring @Primary bean - no other code has to change.
 */
public interface RecognitionEngine {

    /** Human-readable engine identifier returned in API responses. */
    String name();

    /** Analyzes the given image and returns ranked recognition candidates. */
    List<RecognizedItemDTO> recognize(BufferedImage image);
}
