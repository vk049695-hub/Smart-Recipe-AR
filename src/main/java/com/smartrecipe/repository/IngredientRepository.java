package com.smartrecipe.repository;

import com.smartrecipe.model.Ingredient;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IngredientRepository extends JpaRepository<Ingredient, Long> {

    Optional<Ingredient> findByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCase(String name);

    List<Ingredient> findAllByOrderByNameAsc();

    List<Ingredient> findByCategoryIgnoreCaseOrderByNameAsc(String category);
}
