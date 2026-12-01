package com.smartrecipe.service;

import com.smartrecipe.dto.MatchResultDTO;
import com.smartrecipe.dto.RecipeIngredientDTO;
import com.smartrecipe.model.Recipe;
import com.smartrecipe.model.RecipeIngredient;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;

/**
 * Recipe matching algorithm.
 *
 * Rules implemented (per project specification):
 *  - Only VEGETABLE-category ingredients count towards the match percentage.
 *  - Optional ingredients never count as mandatory requirements.
 *  - Non-vegetable ingredients (spices, oil, etc.) are reported as
 *    "additional ingredients needed" but do not lower the match percentage.
 *  - Recipes are ranked by match percentage (highest first).
 */
@Service
public class RecipeMatchService {

    public static final String CATEGORY_VEGETABLE = "VEGETABLE";

    /**
     * Common regional/English aliases mapped to the canonical ingredient
     * names stored in the database. Matching is case-insensitive.
     */
    private static final Map<String, String> SYNONYMS = buildSynonyms();

    private static Map<String, String> buildSynonyms() {
        Map<String, String> m = new HashMap<>();
        m.put("aloo", "potato");
        m.put("alu", "potato");
        m.put("batata", "potato");
        m.put("tamatar", "tomato");
        m.put("pyaz", "onion");
        m.put("pyaaz", "onion");
        m.put("gajar", "carrot");
        m.put("gobi", "cauliflower");
        m.put("phool gobi", "cauliflower");
        m.put("patta gobi", "cabbage");
        m.put("bandh gobi", "cabbage");
        m.put("band gobhi", "cabbage");
        m.put("bell pepper", "capsicum");
        m.put("bell peppers", "capsicum");
        m.put("shimla mirch", "capsicum");
        m.put("baingan", "brinjal");
        m.put("eggplant", "brinjal");
        m.put("aubergine", "brinjal");
        m.put("kheera", "cucumber");
        m.put("green beans", "beans");
        m.put("french beans", "beans");
        m.put("string beans", "beans");
        m.put("green chili", "green chili");
        m.put("green chilli", "green chili");
        m.put("hari mirch", "green chili");
        m.put("palak", "spinach");
        m.put("matar", "peas");
        m.put("green peas", "peas");
        m.put("dhania", "coriander leaves");
        m.put("cilantro", "coriander leaves");
        m.put("coriander", "coriander leaves");
        m.put("nimbu", "lemon");
        return m;
    }

    /** Normalizes a raw ingredient string into its canonical database name. */
    public String canonicalName(String raw) {
        if (raw == null) {
            return "";
        }
        String cleaned = raw.trim().toLowerCase().replaceAll("\\s+", " ");
        if (cleaned.isEmpty()) {
            return "";
        }
        return SYNONYMS.getOrDefault(cleaned, cleaned);
    }

    public Set<String> canonicalSet(List<String> rawNames) {
        Set<String> out = new LinkedHashSet<>();
        if (rawNames != null) {
            for (String raw : rawNames) {
                String canonical = canonicalName(raw);
                if (!canonical.isEmpty()) {
                    out.add(canonical);
                }
            }
        }
        return out;
    }

    /**
     * Evaluates a single recipe against the set of available (canonical)
     * ingredient names.
     */
    public MatchResultDTO evaluate(Recipe recipe, Set<String> available) {
        List<String> matched = new ArrayList<>();
        List<String> missing = new ArrayList<>();
        List<RecipeIngredientDTO> additional = new ArrayList<>();

        int requiredVegetables = 0;

        for (RecipeIngredient ri : recipe.getIngredients()) {
            String category = ri.getIngredient().getCategory();
            String name = ri.getIngredient().getName();

            boolean isVegetable = CATEGORY_VEGETABLE.equalsIgnoreCase(category);

            if (isVegetable && !ri.isOptional()) {
                requiredVegetables++;
                if (available.contains(name.toLowerCase())) {
                    matched.add(name);
                } else {
                    missing.add(name);
                }
            } else if (!isVegetable && !ri.isOptional()) {
                additional.add(new RecipeIngredientDTO(
                        ri.getIngredient().getId(),
                        name,
                        category,
                        ri.getQuantity(),
                        ri.getUnit(),
                        ri.isOptional()));
            }
        }

        int matchPercent = 0;
        if (requiredVegetables > 0) {
            matchPercent = (int) Math.round(100.0 * matched.size() / requiredVegetables);
        }

        return new MatchResultDTO(
                recipe.getId(),
                recipe.getName(),
                recipe.getDescription(),
                recipe.getPreparationTime(),
                recipe.getDifficulty(),
                recipe.getImageUrl(),
                matchPercent,
                matched,
                missing,
                additional);
    }

    /**
     * Ranks all recipes for the given available ingredients. A recipe is
     * recommended only if at least one required vegetable matches and its
     * match percentage is at least {@code minMatchPercent}.
     */
    public List<MatchResultDTO> recommend(List<Recipe> recipes, List<String> availableIngredients, int minMatchPercent) {
        Set<String> available = canonicalSet(availableIngredients);
        List<MatchResultDTO> results = new ArrayList<>();

        for (Recipe recipe : recipes) {
            MatchResultDTO result = evaluate(recipe, available);
            if (!result.matchedVegetables().isEmpty() && result.matchPercent() >= minMatchPercent) {
                results.add(result);
            }
        }

        results.sort((a, b) -> {
            int byPercent = Integer.compare(b.matchPercent(), a.matchPercent());
            if (byPercent != 0) {
                return byPercent;
            }
            int byMatchedCount = Integer.compare(b.matchedVegetables().size(), a.matchedVegetables().size());
            if (byMatchedCount != 0) {
                return byMatchedCount;
            }
            int byMissing = Integer.compare(a.missingVegetables().size(), b.missingVegetables().size());
            if (byMissing != 0) {
                return byMissing;
            }
            return Integer.compare(a.preparationTime(), b.preparationTime());
        });
        return results;
    }
}
