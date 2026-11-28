package com.spendsense.repository;

import com.spendsense.entity.Category;
import com.spendsense.entity.CategoryType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface CategoryRepository extends JpaRepository<Category, Long> {

    List<Category> findByUserIdOrderByNameAsc(Long userId);

    List<Category> findByUserIdAndCategoryTypeOrderByNameAsc(Long userId, CategoryType categoryType);

    Optional<Category> findByIdAndUserId(Long id, Long userId);

    boolean existsByUserIdAndNameIgnoreCase(Long userId, String name);

    boolean existsByUserIdAndCategoryTypeAndNameIgnoreCase(Long userId, CategoryType categoryType, String name);
}

