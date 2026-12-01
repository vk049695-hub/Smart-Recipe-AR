package com.smartrecipe.repository;

import com.smartrecipe.model.CookingStep;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CookingStepRepository extends JpaRepository<CookingStep, Long> {

    List<CookingStep> findByRecipeIdOrderByStepNumberAsc(Long recipeId);
}
