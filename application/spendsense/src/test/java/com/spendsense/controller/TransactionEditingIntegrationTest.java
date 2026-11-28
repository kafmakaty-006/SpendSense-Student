package com.spendsense.controller;

import com.spendsense.entity.Category;
import com.spendsense.entity.CategoryType;
import com.spendsense.entity.Budget;
import com.spendsense.entity.Currency;
import com.spendsense.entity.Transaction;
import com.spendsense.entity.User;
import com.spendsense.repository.CategoryRepository;
import com.spendsense.repository.CurrencyRepository;
import com.spendsense.repository.TransactionRepository;
import com.spendsense.repository.BudgetRepository;
import com.spendsense.repository.RecommendationRepository;
import com.spendsense.repository.UserRepository;
import com.spendsense.security.CustomUserDetails;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.transaction.annotation.Transactional;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.webAppContextSetup;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class TransactionEditingIntegrationTest {

    @Autowired private WebApplicationContext webApplicationContext;
    private MockMvc mockMvc;
    @Autowired private UserRepository userRepository;
    @Autowired private CurrencyRepository currencyRepository;
    @Autowired private CategoryRepository categoryRepository;
    @Autowired private TransactionRepository transactionRepository;
    @Autowired private BudgetRepository budgetRepository;
    @Autowired private RecommendationRepository recommendationRepository;

    private User alice;
    private Category food;
    private Transaction transaction;
    private CustomUserDetails alicePrincipal;

    @BeforeEach
    void setUp() {
        mockMvc = webAppContextSetup(webApplicationContext).apply(springSecurity()).build();
        Currency ghs = currencyRepository.findById("GHS")
                .orElseGet(() -> currencyRepository.save(new Currency("GHS", "Ghana Cedi", "GH₵")));
        alice = userRepository.save(new User("Alice", "alice-edit@example.test", "test-hash", ghs));
        alicePrincipal = new CustomUserDetails(alice);
        food = categoryRepository.save(new Category(alice, "Food", CategoryType.EXPENSE));
        transaction = transactionRepository.save(new Transaction(alice, food, new BigDecimal("25.00"),
                "Original lunch", LocalDate.of(2026, 11, 10)));
    }

    @Test
    void transactionListRendersWorkingEditLinkAndEditFormWithExistingValues() throws Exception {
        mockMvc.perform(get("/transactions").with(SecurityMockMvcRequestPostProcessors.user(alicePrincipal)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("href=\"/transactions/" + transaction.getId() + "/edit\"")));

        mockMvc.perform(get("/transactions/{id}/edit", transaction.getId())
                        .with(SecurityMockMvcRequestPostProcessors.user(alicePrincipal)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("<h3>Edit Transaction</h3>")))
                .andExpect(content().string(containsString("action=\"/transactions/" + transaction.getId() + "\"")))
                .andExpect(content().string(containsString("value=\"25.00\"")))
                .andExpect(content().string(containsString("value=\"2026-11-10\"")))
                .andExpect(content().string(containsString("Original lunch")))
                .andExpect(content().string(containsString("value=\"" + food.getId() + "\" selected")));
    }

    @Test
    void validEditUpdatesExistingRecordAndKeepsRecordCount() throws Exception {
        mockMvc.perform(post("/transactions/{id}", transaction.getId())
                        .with(SecurityMockMvcRequestPostProcessors.user(alicePrincipal))
                        .with(csrf())
                        .param("description", "Updated lunch")
                        .param("amount", "42.75")
                        .param("categoryId", food.getId().toString())
                        .param("transactionDate", "2026-11-12"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/transactions"))
                .andExpect(flash().attribute("successMessage", "Transaction updated successfully."));

        List<Transaction> transactions = transactionRepository.findByUserIdOrderByTransactionDateDesc(alice.getId());
        assertEquals(1, transactions.size(), "editing must not insert a duplicate");
        assertEquals(transaction.getId(), transactions.getFirst().getId());
        assertEquals("Updated lunch", transactions.getFirst().getDescription());
        assertEquals(new BigDecimal("42.75"), transactions.getFirst().getAmount());
        assertEquals(LocalDate.of(2026, 11, 12), transactions.getFirst().getTransactionDate());

        mockMvc.perform(get("/transactions").with(SecurityMockMvcRequestPostProcessors.user(alicePrincipal)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Updated lunch")))
                .andExpect(content().string(containsString("GH₵ 42.75")));

        mockMvc.perform(get("/dashboard").with(SecurityMockMvcRequestPostProcessors.user(alicePrincipal)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("GH₵ 42.75")));
    }

    @Test
    void recordingTransactionAtWarningThresholdCreatesOneInAppAlert() throws Exception {
        LocalDate today = LocalDate.now();
        Budget budget = budgetRepository.save(new Budget(alice, "Current month", new BigDecimal("100.00"),
                today.withDayOfMonth(1), today.withDayOfMonth(today.lengthOfMonth())));

        mockMvc.perform(post("/transactions")
                        .with(SecurityMockMvcRequestPostProcessors.user(alicePrincipal))
                        .with(csrf())
                        .param("description", "Current spending")
                        .param("amount", "55.00")
                        .param("categoryId", food.getId().toString())
                        .param("transactionDate", today.toString()))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attribute("infoMessage", org.hamcrest.Matchers.containsString("new budget alert")));

        var alerts = recommendationRepository.findByUserIdAndIsDismissedFalseOrderByCreatedAtDesc(alice.getId());
        assertEquals(1, alerts.stream().filter(alert -> alert.getBudget().getId().equals(budget.getId())
                && "BUDGET_APPROACHING_LIMIT".equals(alert.getRuleCode())).count());
    }

    @Test
    void invalidEditIsRedirectedWithSafeMessageAndDoesNotChangeRecord() throws Exception {
        mockMvc.perform(post("/transactions/{id}", transaction.getId())
                        .with(SecurityMockMvcRequestPostProcessors.user(alicePrincipal))
                        .with(csrf())
                        .param("description", "Invalid update")
                        .param("amount", "0")
                        .param("categoryId", food.getId().toString())
                        .param("transactionDate", "2026-11-12"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/transactions/" + transaction.getId() + "/edit"))
                .andExpect(flash().attributeExists("errorMessage"))
                .andExpect(flash().attributeExists("transactionRequest"));

        Transaction unchanged = transactionRepository.findById(transaction.getId()).orElseThrow();
        assertEquals("Original lunch", unchanged.getDescription());
        assertEquals(new BigDecimal("25.00"), unchanged.getAmount());
    }

    @Test
    void studentCannotEditAnotherStudentsTransaction() throws Exception {
        User bob = userRepository.save(new User("Bob", "bob-edit@example.test", "test-hash",
                alice.getCurrency()));
        Category bobCategory = categoryRepository.save(new Category(bob, "Transport", CategoryType.EXPENSE));
        Transaction bobTransaction = transactionRepository.save(new Transaction(bob, bobCategory,
                new BigDecimal("12.00"), "Bob fare", LocalDate.of(2026, 11, 11)));

        mockMvc.perform(post("/transactions/{id}", bobTransaction.getId())
                        .with(SecurityMockMvcRequestPostProcessors.user(alicePrincipal))
                        .with(csrf())
                        .param("description", "Attempted edit")
                        .param("amount", "99.00")
                        .param("categoryId", food.getId().toString())
                        .param("transactionDate", "2026-11-12"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/transactions"));

        Transaction unchanged = transactionRepository.findById(bobTransaction.getId()).orElseThrow();
        assertEquals("Bob fare", unchanged.getDescription());
        assertEquals(new BigDecimal("12.00"), unchanged.getAmount());
    }
}
