package com.spendsense.entity;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class EntityUnitTests {

    @Test
    @DisplayName("Currency should maintain proper code, name, and symbol")
    void testCurrencyAttributes() {
        Currency ghs = new Currency("GHS", "Ghanaian Cedi", "GH₵");
        assertEquals("GHS", ghs.getCurrencyCode());
        assertEquals("Ghanaian Cedi", ghs.getCurrencyName());
        assertEquals("GH₵", ghs.getSymbol());
        assertEquals(2, ghs.getDecimalPlaces());
        assertTrue(ghs.getIsActive());

        Currency anotherGhs = new Currency("GHS", "Another Name", "GH₵");
        assertEquals(ghs, anotherGhs);
        assertEquals(ghs.hashCode(), anotherGhs.hashCode());
    }

    @Test
    @DisplayName("User onCreate sets timestamps and properties match")
    void testUserCreationAndTimestamps() {
        Currency usd = new Currency("USD", "United States Dollar", "$");
        User user = new User("John Doe", "john@example.com", "hashed_pwd", usd);
        user.setId(1L);

        user.onCreate();

        assertEquals(1L, user.getId());
        assertEquals("John Doe", user.getFullName());
        assertEquals("john@example.com", user.getEmail());
        assertEquals("hashed_pwd", user.getPasswordHash());
        assertEquals(usd, user.getCurrency());
        assertNotNull(user.getCreatedAt());
        assertNotNull(user.getUpdatedAt());

        User sameUser = new User();
        sameUser.setId(1L);
        assertEquals(user, sameUser);
    }

    @Test
    @DisplayName("Category binds to user and type correctly")
    void testCategoryProperties() {
        User user = new User();
        user.setId(2L);

        Category food = new Category(user, "Food", CategoryType.EXPENSE);
        food.setId(10L);
        food.onCreate();

        assertEquals(10L, food.getId());
        assertEquals("Food", food.getName());
        assertEquals(CategoryType.EXPENSE, food.getCategoryType());
        assertEquals(user, food.getUser());
        assertNotNull(food.getCreatedAt());
    }

    @Test
    @DisplayName("Transaction holds valid student, category, and monetary amount")
    void testTransactionCreation() {
        User user = new User();
        user.setId(1L);

        Category cat = new Category(user, "Books", CategoryType.EXPENSE);
        cat.setId(5L);

        BigDecimal amount = new BigDecimal("45.50");
        LocalDate date = LocalDate.of(2026, 11, 13);
        Transaction tx = new Transaction(user, cat, amount, "Textbook", date);
        tx.setId(100L);
        tx.onCreate();

        assertEquals(100L, tx.getId());
        assertEquals(user, tx.getUser());
        assertEquals(cat, tx.getCategory());
        assertEquals(amount, tx.getAmount());
        assertEquals("Textbook", tx.getDescription());
        assertEquals(date, tx.getTransactionDate());
        assertNotNull(tx.getCreatedAt());
    }

    @Test
    @DisplayName("Budget verifies date boundaries and total limit")
    void testBudgetCreation() {
        User user = new User();
        user.setId(1L);

        LocalDate start = LocalDate.of(2026, 11, 1);
        LocalDate end = LocalDate.of(2026, 11, 30);
        BigDecimal limit = new BigDecimal("500.00");

        Budget budget = new Budget(user, "November Budget", limit, start, end);
        budget.setId(20L);
        budget.onCreate();

        assertEquals(20L, budget.getId());
        assertEquals("November Budget", budget.getName());
        assertEquals(limit, budget.getTotalLimit());
        assertEquals(start, budget.getStartDate());
        assertEquals(end, budget.getEndDate());
        assertNotNull(budget.getCreatedAt());
    }

    @Test
    @DisplayName("BudgetCategory enforces EXPENSE category type and link")
    void testBudgetCategory() {
        User user = new User();
        user.setId(1L);

        Budget budget = new Budget();
        budget.setId(20L);

        Category cat = new Category(user, "Groceries", CategoryType.EXPENSE);
        cat.setId(5L);

        BigDecimal limit = new BigDecimal("150.00");
        BudgetCategory bc = new BudgetCategory(user, budget, cat, limit);
        bc.setId(30L);

        assertEquals(30L, bc.getId());
        assertEquals(user, bc.getUser());
        assertEquals(budget, bc.getBudget());
        assertEquals(cat, bc.getCategory());
        assertEquals(CategoryType.EXPENSE, bc.getCategoryType());
        assertEquals(limit, bc.getSpendingLimit());
    }

    @Test
    @DisplayName("Recommendation stores rule code and notification details")
    void testRecommendation() {
        User user = new User();
        user.setId(1L);

        Recommendation rec = new Recommendation(
                user, null, "OVERSPENDING_RISK", RecommendationType.WARNING,
                "High Food Spending", "You spent 80% of budget", "Food spending is high"
        );
        rec.setId(40L);
        rec.onCreate();

        assertEquals(40L, rec.getId());
        assertEquals("OVERSPENDING_RISK", rec.getRuleCode());
        assertEquals(RecommendationType.WARNING, rec.getRecommendationType());
        assertEquals("High Food Spending", rec.getTitle());
        assertFalse(rec.getIsDismissed());
        assertNotNull(rec.getCreatedAt());

        rec.setIsDismissed(true);
        rec.setDismissedAt(LocalDateTime.now());
        assertTrue(rec.getIsDismissed());
        assertNotNull(rec.getDismissedAt());
    }
}

