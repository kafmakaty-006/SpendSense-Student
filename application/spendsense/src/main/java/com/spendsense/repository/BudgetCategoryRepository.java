package com.spendsense.repository;

import com.spendsense.entity.BudgetCategory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface BudgetCategoryRepository extends JpaRepository<BudgetCategory, Long> {

    List<BudgetCategory> findByBudgetIdAndUserId(Long budgetId, Long userId);

    Optional<BudgetCategory> findByIdAndUserId(Long id, Long userId);

    Optional<BudgetCategory> findByBudgetIdAndCategoryIdAndUserId(Long budgetId, Long categoryId, Long userId);

    boolean existsByCategoryId(Long categoryId);
}

