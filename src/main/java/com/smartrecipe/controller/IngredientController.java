package com.smartrecipe.controller;

import com.smartrecipe.dto.IngredientDTO;
import com.smartrecipe.service.IngredientService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ingredients")
public class IngredientController {

    private final IngredientService ingredientService;

    public IngredientController(IngredientService ingredientService) {
        this.ingredientService = ingredientService;
    }

    @GetMapping
    public List<IngredientDTO> getIngredients(
            @RequestParam(value = "category", required = false) String category) {
        if (category != null && !category.isBlank()) {
            return ingredientService.getByCategory(category.trim());
        }
        return ingredientService.getAll();
    }
}
