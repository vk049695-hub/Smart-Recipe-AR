package com.smartrecipe.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/**
 * REST API smoke tests against the H2 profile (auto-seeded data).
 */
@SpringBootTest
@ActiveProfiles("h2")
@AutoConfigureMockMvc
class RecipeApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void getAllRecipesReturnsSeededData() throws Exception {
        mockMvc.perform(get("/api/recipes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(20)))
                .andExpect(jsonPath("$[0].id").exists())
                .andExpect(jsonPath("$[0].name").exists());
    }

    @Test
    void recommendPutsFullMatchFirst() throws Exception {
        mockMvc.perform(post("/api/recipes/recommend")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ingredients\":[\"tomato\",\"onion\",\"potato\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Potato Tomato Curry"))
                .andExpect(jsonPath("$[0].matchPercent").value(100))
                .andExpect(jsonPath("$[0].missingVegetables.length()").value(0));
    }

    @Test
    void recommendUnderstandsRegionalSynonyms() throws Exception {
        mockMvc.perform(post("/api/recipes/recommend")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ingredients\":[\"aloo\",\"pyaz\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Aloo Masala"));
    }

    @Test
    void getRecipeIngredientsAndSteps() throws Exception {
        mockMvc.perform(get("/api/recipes/1/ingredients"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(org.hamcrest.Matchers.greaterThan(0)));
        mockMvc.perform(get("/api/recipes/1/steps"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(org.hamcrest.Matchers.greaterThan(0)));
    }

    @Test
    void unknownRecipeReturns404WithJsonError() throws Exception {
        mockMvc.perform(get("/api/recipes/99999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void emptyIngredientListIsRejected() throws Exception {
        mockMvc.perform(post("/api/recipes/recommend")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ingredients\":[]}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void ingredientsEndpointFiltersByCategory() throws Exception {
        mockMvc.perform(get("/api/ingredients").param("category", "VEGETABLE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(10)));
    }
}
