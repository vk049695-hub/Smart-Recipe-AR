package com.smartrecipe.service.recognition;

import com.smartrecipe.dto.RecognizedItemDTO;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

/**
 * Simple demonstration engine that guesses vegetables from dominant image
 * colors. This is NOT a trained model - it gives low-confidence guesses that
 * the user must confirm manually, exactly as documented in the README.
 */
@Component
public class ColorHeuristicRecognitionEngine implements RecognitionEngine {

    private static final int ANALYSIS_SIZE = 64;

    // Dominant hue bucket (degrees) -> candidate vegetables with base confidence.
    private static final Map<String, List<RecognizedItemDTO>> HUE_CANDIDATES = buildHueCandidates();

    private static Map<String, List<RecognizedItemDTO>> buildHueCandidates() {
        Map<String, List<RecognizedItemDTO>> m = new LinkedHashMap<>();
        m.put("red", List.of(
                new RecognizedItemDTO("Tomato", 0.75, "color-heuristic"),
                new RecognizedItemDTO("Capsicum", 0.35, "color-heuristic")));
        m.put("orange", List.of(
                new RecognizedItemDTO("Carrot", 0.80, "color-heuristic")));
        m.put("yellow", List.of(
                new RecognizedItemDTO("Potato", 0.45, "color-heuristic"),
                new RecognizedItemDTO("Capsicum", 0.35, "color-heuristic")));
        m.put("green", List.of(
                new RecognizedItemDTO("Capsicum", 0.50, "color-heuristic"),
                new RecognizedItemDTO("Cucumber", 0.45, "color-heuristic"),
                new RecognizedItemDTO("Cabbage", 0.40, "color-heuristic"),
                new RecognizedItemDTO("Beans", 0.35, "color-heuristic"),
                new RecognizedItemDTO("Peas", 0.30, "color-heuristic")));
        m.put("purple", List.of(
                new RecognizedItemDTO("Brinjal", 0.70, "color-heuristic"),
                new RecognizedItemDTO("Cabbage", 0.25, "color-heuristic")));
        m.put("white", List.of(
                new RecognizedItemDTO("Onion", 0.50, "color-heuristic"),
                new RecognizedItemDTO("Cauliflower", 0.50, "color-heuristic"),
                new RecognizedItemDTO("Potato", 0.40, "color-heuristic"),
                new RecognizedItemDTO("Garlic", 0.30, "color-heuristic")));
        return m;
    }

    @Override
    public String name() {
        return "color-heuristic";
    }

    @Override
    public List<RecognizedItemDTO> recognize(BufferedImage image) {
        BufferedImage small = downscale(image, ANALYSIS_SIZE, ANALYSIS_SIZE);

        Map<String, Integer> buckets = new LinkedHashMap<>();
        int colorfulPixels = 0;
        int neutralPixels = 0;

        for (int y = 0; y < small.getHeight(); y++) {
            for (int x = 0; x < small.getWidth(); x++) {
                int rgb = small.getRGB(x, y);
                int r = (rgb >> 16) & 0xFF;
                int g = (rgb >> 8) & 0xFF;
                int b = rgb & 0xFF;

                float[] hsb = java.awt.Color.RGBtoHSB(r, g, b, null);
                float hue = hsb[0] * 360f;
                float sat = hsb[1];
                float bright = hsb[2];

                if (bright < 0.15f || bright > 0.98f) {
                    continue;
                }
                if (sat < 0.15f) {
                    neutralPixels++;
                    continue;
                }
                colorfulPixels++;
                String bucket = hueBucket(hue);
                buckets.merge(bucket, 1, Integer::sum);
            }
        }

        List<RecognizedItemDTO> results = new ArrayList<>();
        int total = colorfulPixels + neutralPixels;

        if (total == 0) {
            return results;
        }

        // Image dominated by white/brown tones (onion, cauliflower, potato family).
        if (neutralPixels > colorfulPixels * 3) {
            for (RecognizedItemDTO c : HUE_CANDIDATES.get("white")) {
                results.add(new RecognizedItemDTO(c.name(), round(c.confidence() * 0.8), c.engine()));
            }
            return results;
        }

        String dominantBucket = null;
        int dominantCount = 0;
        for (Map.Entry<String, Integer> e : buckets.entrySet()) {
            if (e.getValue() > dominantCount) {
                dominantCount = e.getValue();
                dominantBucket = e.getKey();
            }
        }

        if (dominantBucket != null && colorfulPixels > total * 0.08) {
            double share = (double) dominantCount / Math.max(1, colorfulPixels);
            double strength = Math.min(1.0, share * 2.5);
            for (RecognizedItemDTO c : HUE_CANDIDATES.get(dominantBucket)) {
                results.add(new RecognizedItemDTO(c.name(), round(c.confidence() * strength), c.engine()));
            }
        }

        results.sort(Comparator.comparingDouble(RecognizedItemDTO::confidence).reversed());
        return results.size() > 3 ? results.subList(0, 3) : results;
    }

    private String hueBucket(float hueDegrees) {
        if (hueDegrees < 20 || hueDegrees >= 340) {
            return "red";
        }
        if (hueDegrees < 45) {
            return "orange";
        }
        if (hueDegrees < 70) {
            return "yellow";
        }
        if (hueDegrees < 170) {
            return "green";
        }
        if (hueDegrees < 270) {
            return "green";
        }
        return "purple";
    }

    private BufferedImage downscale(BufferedImage src, int w, int h) {
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        java.awt.Graphics2D g = out.createGraphics();
        g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION,
                java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(src, 0, 0, w, h, null);
        g.dispose();
        return out;
    }

    private double round(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
