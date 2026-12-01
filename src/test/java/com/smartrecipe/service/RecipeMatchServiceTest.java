package com.smartrecipe.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.smartrecipe.dto.MatchResultDTO;
import com.smartrecipe.model.Ingredient;
import com.smartrecipe.model.Recipe;
import com.smartrecipe.model.RecipeIngredient;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * Pure unit tests for the recipe matching algorithm (no Spring context,
 * no database needed).
 */
class RecipeMatchServiceTest {

    private final RecipeMatchService service = new RecipeMatchService();

    private Ingredient ingredient(String name, String category) {
        return new Ingredient(name, category);
    }

    private RecipeIngredient link(Recipe recipe, Ingredient ing, boolean optional) {
        RecipeIngredient ri = new RecipeIngredient();
        ri.setRecipe(recipe);
        ri.setIngredient(ing);
        ri.setQuantity("1");
        ri.setUnit("piece");
        ri.setOptional(optional);
        recipe.getIngredients().add(ri);
        return ri;
    }

    /** Recipe: required veg tomato+onion+potato, optional green chili, required oil+salt. */
    private Recipe sampleRecipe() {
        Recipe recipe = new Recipe("Potato Tomato Curry", "desc", 35, "Medium");
        link(recipe, ingredient("Tomato", "VEGETABLE"), false);
        link(recipe, ingredient("Onion", "VEGETABLE"), false);
        link(recipe, ingredient("Potato", "VEGETABLE"), false);
        link(recipe, ingredient("Green Chili", "AROMATIC"), true);
        link(recipe, ingredient("Cooking Oil", "OIL"), false);
        link(recipe, ingredient("Salt", "SPICE"), false);
        return recipe;
    }

    @Test
    void canonicalNameNormalizesSynonymsAndCase() {
        assertEquals("potato", service.canonicalName("  Aloo  "));
        assertEquals("onion", service.canonicalName("Pyaz"));
        assertEquals("brinjal", service.canonicalName("eggplant"));
        assertEquals("carrot", service.canonicalName("CARROT"));
        assertEquals("mystery", service.canonicalName("mystery"));
    }

    @Test
    void fullMatchGivesHundredPercentAndListsAdditional() {
        Recipe recipe = sampleRecipe();
        MatchResultDTO result = service.evaluate(recipe, Set.of("tomato", "onion", "potato"));

        assertEquals(100, result.matchPercent());
        assertEquals(List.of("Tomato", "Onion", "Potato"), result.matchedVegetables());
        assertTrue(result.missingVegetables().isEmpty());

        List<String> additionalNames = result.additionalIngredients().stream()
                .map(i -> i.name()).toList();
        // Optional green chili must NOT appear as a mandatory additional ingredient.
        assertEquals(List.of("Cooking Oil", "Salt"), additionalNames);
    }

    @Test
    void partialMatchComputesPercentage() {
        Recipe recipe = sampleRecipe();
        MatchResultDTO result = service.evaluate(recipe, Set.of("tomato"));
        assertEquals(33, result.matchPercent());
        assertEquals(List.of("Tomato"), result.matchedVegetables());
        assertEquals(List.of("Onion", "Potato"), result.missingVegetables());
    }

    @Test
    void optionalVegetablesNeverCountAsRequirements() {
        Recipe recipe = new Recipe("Aloo Masala", "desc", 25, "Easy");
        link(recipe, ingredient("Potato", "VEGETABLE"), false);
        link(recipe, ingredient("Green Chili", "AROMATIC"), true);
        link(recipe, ingredient("Salt", "SPICE"), false);

        MatchResultDTO result = service.evaluate(recipe, Set.of("potato"));
        assertEquals(100, result.matchPercent());
        assertTrue(result.missingVegetables().isEmpty());
    }

    @Test
    void recommendRanksByMatchPercentAndDropsZeroMatches() {
        Recipe full = sampleRecipe();

        Recipe partial = new Recipe("Aloo Masala", "desc", 25, "Easy");
        link(partial, ingredient("Potato", "VEGETABLE"), false);
        link(partial, ingredient("Onion", "VEGETABLE"), false);
        link(partial, ingredient("Carrot", "VEGETABLE"), false);

        Recipe unrelated = new Recipe("Cucumber Raita", "desc", 10, "Easy");
        link(unrelated, ingredient("Cucumber", "VEGETABLE"), false);

        List<MatchResultDTO> results = service.recommend(
                List.of(unrelated, partial, full),
                List.of("Tomato", "Aloo", "Pyaz"),
                0);

        assertEquals(2, results.size(), "unrelated recipe (no matching veg) must be excluded");
        assertEquals("Potato Tomato Curry", results.get(0).name());
        assertEquals(100, results.get(0).matchPercent());
        assertEquals("Aloo Masala", results.get(1).name());
        assertEquals(67, results.get(1).matchPercent());
        assertFalse(results.stream().anyMatch(r -> r.name().equals("Cucumber Raita")));
    }

    @Test
    void emptyAvailableMatchesNothing() {
        MatchResultDTO result = service.evaluate(sampleRecipe(), Set.of());
        assertEquals(0, result.matchPercent());
    }
}
