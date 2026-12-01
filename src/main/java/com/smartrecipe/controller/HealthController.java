package com.smartrecipe.controller;

import com.smartrecipe.dto.HealthResponseDTO;
import com.smartrecipe.repository.IngredientRepository;
import com.smartrecipe.repository.RecipeRepository;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class HealthController {

    private final RecipeRepository recipeRepository;
    private final IngredientRepository ingredientRepository;

    public HealthController(RecipeRepository recipeRepository, IngredientRepository ingredientRepository) {
        this.recipeRepository = recipeRepository;
        this.ingredientRepository = ingredientRepository;
    }

    @GetMapping("/health")
    public ResponseEntity<HealthResponseDTO> health() {
        String database = "UP";
        long recipes = 0;
        long ingredients = 0;
        try {
            recipes = recipeRepository.count();
            ingredients = ingredientRepository.count();
        } catch (DataAccessResourceFailureException e) {
            database = "DOWN";
        }
        return ResponseEntity.ok(new HealthResponseDTO("OK", database, recipes, ingredients));
    }
}
