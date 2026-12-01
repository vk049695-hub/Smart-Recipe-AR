package com.smartrecipe.controller;

import com.smartrecipe.dto.MatchResultDTO;
import com.smartrecipe.dto.RecipeDetailDTO;
import com.smartrecipe.dto.RecipeIngredientDTO;
import com.smartrecipe.dto.RecipeSummaryDTO;
import com.smartrecipe.dto.RecommendRequest;
import com.smartrecipe.dto.CookingStepDTO;
import com.smartrecipe.service.RecipeMatchService;
import com.smartrecipe.service.RecipeService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/recipes")
public class RecipeController {

    private final RecipeService recipeService;
    private final RecipeMatchService recipeMatchService;

    public RecipeController(RecipeService recipeService, RecipeMatchService recipeMatchService) {
        this.recipeService = recipeService;
        this.recipeMatchService = recipeMatchService;
    }

    @GetMapping
    public List<RecipeSummaryDTO> getAllRecipes() {
        return recipeService.getAllRecipes();
    }

    @GetMapping("/{id}")
    public RecipeDetailDTO getRecipe(@PathVariable Long id) {
        return recipeService.getRecipeDetail(id);
    }

    @PostMapping("/recommend")
    public List<MatchResultDTO> recommend(@Valid @RequestBody RecommendRequest request) {
        return recipeMatchService.recommend(
                recipeService.getAllRecipeEntities(),
                request.ingredients(),
                request.effectiveMinMatchPercent());
    }

    @GetMapping("/{id}/ingredients")
    public List<RecipeIngredientDTO> getRecipeIngredients(@PathVariable Long id) {
        return recipeService.getRecipeIngredients(id);
    }

    @GetMapping("/{id}/steps")
    public List<CookingStepDTO> getRecipeSteps(@PathVariable Long id) {
        return recipeService.getRecipeSteps(id);
    }
}
