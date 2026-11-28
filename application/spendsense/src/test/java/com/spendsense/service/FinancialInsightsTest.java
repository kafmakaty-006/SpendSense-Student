package com.spendsense.service;

import com.spendsense.entity.Category;
import com.spendsense.entity.CategoryType;
import com.spendsense.entity.Transaction;
import com.spendsense.entity.User;
import com.spendsense.repository.RecommendationRepository;
import com.spendsense.repository.TransactionRepository;
import com.spendsense.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FinancialInsightsTest {
    @Mock RecommendationRepository recommendations;
    @Mock BudgetService budgetService;
    @Mock UserRepository users;
    @Mock TransactionRepository transactions;
    @InjectMocks RecommendationService service;

    @Test void comparesComparablePeriodsAndFindsTopAndRisingCategories() {
        User user = new User(); user.setId(2L);
        Category food = category(user, 11L, "Food");
        Category travel = category(user, 12L, "Travel");
        LocalDate today = LocalDate.of(2026, 11, 15);
        List<Transaction> current = List.of(
                new Transaction(user, food, new BigDecimal("100.00"), "groceries", today),
                new Transaction(user, travel, new BigDecimal("50.00"), "bus", today));
        List<Transaction> previous = List.of(
                new Transaction(user, food, new BigDecimal("60.00"), "groceries", today.minusMonths(1)),
                new Transaction(user, travel, new BigDecimal("50.00"), "bus", today.minusMonths(1)));
        when(transactions.findByUserIdAndTransactionDateBetweenOrderByTransactionDateDesc(2L,
                LocalDate.of(2026, 11, 1), today)).thenReturn(current);
        when(transactions.findByUserIdAndTransactionDateBetweenOrderByTransactionDateDesc(2L,
                LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 15))).thenReturn(previous);

        var insights = service.getCurrentMonthInsights(2L, today);
        assertTrue(insights.isHasPreviousMonthData());
        assertEquals("Food", insights.getHighestSpendingCategory());
        assertEquals(0, insights.getCurrentMonthExpense().compareTo(new BigDecimal("150.00")));
        assertEquals(0, insights.getPercentageChange().compareTo(new BigDecimal("36.36")));
        assertEquals(1, insights.getIncreasedCategories().size());
        assertEquals("Food", insights.getIncreasedCategories().get(0).getCategoryName());
    }

    @Test void marksComparisonUnavailableWithoutPreviousExpenseHistory() {
        LocalDate today = LocalDate.of(2026, 11, 15);
        when(transactions.findByUserIdAndTransactionDateBetweenOrderByTransactionDateDesc(3L,
                LocalDate.of(2026, 11, 1), today)).thenReturn(List.of());
        when(transactions.findByUserIdAndTransactionDateBetweenOrderByTransactionDateDesc(3L,
                LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 15))).thenReturn(List.of());
        var insights = service.getCurrentMonthInsights(3L, today);
        assertFalse(insights.isHasPreviousMonthData());
        assertNull(insights.getHighestSpendingCategory());
        assertTrue(insights.getIncreasedCategories().isEmpty());
    }

    private Category category(User owner, long id, String name) {
        Category category = new Category(owner, name, CategoryType.EXPENSE);
        category.setId(id);
        return category;
    }
}
