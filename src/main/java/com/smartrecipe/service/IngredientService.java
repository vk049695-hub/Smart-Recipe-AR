package com.smartrecipe.service;

import com.smartrecipe.dto.IngredientDTO;
import com.smartrecipe.repository.IngredientRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class IngredientService {

    private final IngredientRepository ingredientRepository;

    public IngredientService(IngredientRepository ingredientRepository) {
        this.ingredientRepository = ingredientRepository;
    }

    @Transactional(readOnly = true)
    public List<IngredientDTO> getAll() {
        return ingredientRepository.findAllByOrderByNameAsc().stream()
                .map(i -> new IngredientDTO(i.getId(), i.getName(), i.getCategory(), i.getImageUrl()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<IngredientDTO> getByCategory(String category) {
        return ingredientRepository.findByCategoryIgnoreCaseOrderByNameAsc(category).stream()
                .map(i -> new IngredientDTO(i.getId(), i.getName(), i.getCategory(), i.getImageUrl()))
                .toList();
    }
}
