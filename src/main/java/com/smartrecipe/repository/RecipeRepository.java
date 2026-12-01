package com.smartrecipe.repository;

import com.smartrecipe.model.Recipe;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RecipeRepository extends JpaRepository<Recipe, Long> {

    List<Recipe> findAllByOrderByNameAsc();

    boolean existsByNameIgnoreCase(String name);
}
