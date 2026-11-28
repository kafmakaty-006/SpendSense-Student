package com.spendsense.service;

import com.spendsense.dto.CategoryRequest;
import com.spendsense.dto.CategoryResponse;
import com.spendsense.entity.Category;
import com.spendsense.entity.CategoryType;
import com.spendsense.entity.User;
import com.spendsense.exception.BusinessRuleException;
import com.spendsense.exception.UnauthorizedOperationException;
import com.spendsense.repository.BudgetCategoryRepository;
import com.spendsense.repository.CategoryRepository;
import com.spendsense.repository.TransactionRepository;
import com.spendsense.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CategoryServiceTest {

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private TransactionRepository transactionRepository;

    @Mock
    private BudgetCategoryRepository budgetCategoryRepository;

    @InjectMocks
    private CategoryService categoryService;

    private User alice;
    private User bob;

    @BeforeEach
    void setUp() {
        alice = new User();
        alice.setId(1L);
        alice.setFullName("Alice");

        bob = new User();
        bob.setId(2L);
        bob.setFullName("Bob");
    }

    @Test
    @DisplayName("Should successfully create a valid category")
    void testCreateCategorySuccess() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(alice));
        when(categoryRepository.existsByUserIdAndCategoryTypeAndNameIgnoreCase(1L, CategoryType.EXPENSE, "Books")).thenReturn(false);

        Category category = new Category(alice, "Books", CategoryType.EXPENSE);
        category.setId(10L);
        when(categoryRepository.save(any(Category.class))).thenReturn(category);

        CategoryRequest request = new CategoryRequest("Books", CategoryType.EXPENSE);
        CategoryResponse response = categoryService.createCategory(1L, request);

        assertNotNull(response);
        assertEquals(10L, response.getId());
        assertEquals("Books", response.getName());
    }

    @Test
    @DisplayName("Should throw BusinessRuleException on duplicate category name")
    void testCreateCategoryDuplicateThrowsException() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(alice));
        when(categoryRepository.existsByUserIdAndCategoryTypeAndNameIgnoreCase(1L, CategoryType.EXPENSE, "Food")).thenReturn(true);

        CategoryRequest request = new CategoryRequest("Food", CategoryType.EXPENSE);

        assertThrows(BusinessRuleException.class, () -> categoryService.createCategory(1L, request));
    }

    @Test
    @DisplayName("Should throw UnauthorizedOperationException when accessing another student's category")
    void testCategoryOwnershipValidation() {
        Category bobsCategory = new Category(bob, "Entertainment", CategoryType.EXPENSE);
        bobsCategory.setId(50L);

        when(categoryRepository.findById(50L)).thenReturn(Optional.of(bobsCategory));

        assertThrows(UnauthorizedOperationException.class, () -> categoryService.findCategoryEntity(1L, 50L));
    }

    @Test
    @DisplayName("Should prevent category type change when category has existing transactions")
    void testPreventCategoryTypeChangeWhenUsed() {
        Category food = new Category(alice, "Food", CategoryType.EXPENSE);
        food.setId(5L);

        when(categoryRepository.findById(5L)).thenReturn(Optional.of(food));
        when(transactionRepository.existsByCategoryId(5L)).thenReturn(true);

        CategoryRequest request = new CategoryRequest("Food", CategoryType.INCOME);

        BusinessRuleException ex = assertThrows(BusinessRuleException.class,
                () -> categoryService.updateCategory(1L, 5L, request));
        assertTrue(ex.getMessage().contains("Cannot change category type"));
    }
}

