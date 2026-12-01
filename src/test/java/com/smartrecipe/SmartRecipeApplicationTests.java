package com.smartrecipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.smartrecipe.repository.IngredientRepository;
import com.smartrecipe.repository.RecipeRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/**
 * Boots the full application context against the in-memory H2 database
 * (profile "h2") and verifies the automatic seeding of sample data.
 * These tests never need a real MySQL server.
 */
@SpringBootTest
@ActiveProfiles("h2")
class SmartRecipeApplicationTests {

    @Autowired
    private RecipeRepository recipeRepository;

    @Autowired
    private IngredientRepository ingredientRepository;

    @Test
    void contextLoads() {
    }

    @Test
    void seederLoadsSampleData() {
        assertTrue(recipeRepository.count() >= 20, "at least 20 recipes must be seeded");
        assertEquals(43, ingredientRepository.count(), "43 ingredients must be seeded");
    }
}
