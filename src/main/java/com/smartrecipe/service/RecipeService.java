package com.smartrecipe.service;

import com.smartrecipe.dto.CookingStepDTO;
import com.smartrecipe.dto.RecipeDetailDTO;
import com.smartrecipe.dto.RecipeIngredientDTO;
import com.smartrecipe.dto.RecipeSummaryDTO;
import com.smartrecipe.exception.NotFoundException;
import com.smartrecipe.model.CookingStep;
import com.smartrecipe.model.Recipe;
import com.smartrecipe.model.RecipeIngredient;
import com.smartrecipe.repository.CookingStepRepository;
import com.smartrecipe.repository.RecipeRepository;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RecipeService {

    private final RecipeRepository recipeRepository;
    private final CookingStepRepository cookingStepRepository;

    public RecipeService(RecipeRepository recipeRepository, CookingStepRepository cookingStepRepository) {
        this.recipeRepository = recipeRepository;
        this.cookingStepRepository = cookingStepRepository;
    }

    @Transactional(readOnly = true)
    public List<RecipeSummaryDTO> getAllRecipes() {
        List<RecipeSummaryDTO> out = new ArrayList<>();
        for (Recipe recipe : recipeRepository.findAllByOrderByNameAsc()) {
            out.add(new RecipeSummaryDTO(
                    recipe.getId(),
                    recipe.getName(),
                    recipe.getDescription(),
                    recipe.getPreparationTime(),
                    recipe.getDifficulty(),
                    recipe.getImageUrl(),
                    vegetableNames(recipe)));
        }
        return out;
    }

    @Transactional(readOnly = true)
    public Recipe getRecipeEntity(Long id) {
        return recipeRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Recipe not found with id " + id));
    }

    @Transactional(readOnly = true)
    public List<Recipe> getAllRecipeEntities() {
        return recipeRepository.findAll();
    }

    @Transactional(readOnly = true)
    public RecipeDetailDTO getRecipeDetail(Long id) {
        Recipe recipe = getRecipeEntity(id);
        List<RecipeIngredientDTO> ingredients = new ArrayList<>();
        for (RecipeIngredient ri : recipe.getIngredients()) {
            ingredients.add(toIngredientDTO(ri));
        }
        ingredients.sort((a, b) -> Boolean.compare(a.optional(), b.optional()));

        List<CookingStepDTO> steps = new ArrayList<>();
        for (CookingStep step : cookingStepRepository.findByRecipeIdOrderByStepNumberAsc(id)) {
            steps.add(new CookingStepDTO(step.getStepNumber(), step.getInstruction(), step.getDurationSeconds()));
        }

        return new RecipeDetailDTO(
                recipe.getId(),
                recipe.getName(),
                recipe.getDescription(),
                recipe.getPreparationTime(),
                recipe.getDifficulty(),
                recipe.getImageUrl(),
                ingredients,
                steps);
    }

    @Transactional(readOnly = true)
    public List<RecipeIngredientDTO> getRecipeIngredients(Long id) {
        Recipe recipe = getRecipeEntity(id);
        List<RecipeIngredientDTO> out = new ArrayList<>();
        for (RecipeIngredient ri : recipe.getIngredients()) {
            out.add(toIngredientDTO(ri));
        }
        out.sort((a, b) -> Boolean.compare(a.optional(), b.optional()));
        return out;
    }

    @Transactional(readOnly = true)
    public List<CookingStepDTO> getRecipeSteps(Long id) {
        getRecipeEntity(id);
        List<CookingStepDTO> out = new ArrayList<>();
        for (CookingStep step : cookingStepRepository.findByRecipeIdOrderByStepNumberAsc(id)) {
            out.add(new CookingStepDTO(step.getStepNumber(), step.getInstruction(), step.getDurationSeconds()));
        }
        return out;
    }

    private List<String> vegetableNames(Recipe recipe) {
        List<String> names = new ArrayList<>();
        for (RecipeIngredient ri : recipe.getIngredients()) {
            if (RecipeMatchService.CATEGORY_VEGETABLE.equalsIgnoreCase(ri.getIngredient().getCategory())
                    && !ri.isOptional()) {
                names.add(ri.getIngredient().getName());
            }
        }
        return names;
    }

    private RecipeIngredientDTO toIngredientDTO(RecipeIngredient ri) {
        return new RecipeIngredientDTO(
                ri.getIngredient().getId(),
                ri.getIngredient().getName(),
                ri.getIngredient().getCategory(),
                ri.getQuantity(),
                ri.getUnit(),
                ri.isOptional());
    }
}
