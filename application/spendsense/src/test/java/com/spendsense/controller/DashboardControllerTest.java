package com.spendsense.controller;

import com.spendsense.dto.FinancialSummaryResponse;
import com.spendsense.dto.UserResponse;
import com.spendsense.entity.Currency;
import com.spendsense.entity.User;
import com.spendsense.security.CustomUserDetails;
import com.spendsense.service.BudgetService;
import com.spendsense.service.RecommendationService;
import com.spendsense.service.TransactionService;
import com.spendsense.service.UserService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.servlet.view.InternalResourceViewResolver;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class DashboardControllerTest {

    @Mock
    private UserService userService;

    @Mock
    private TransactionService transactionService;

    @Mock
    private BudgetService budgetService;

    @Mock
    private RecommendationService recommendationService;

    @InjectMocks
    private DashboardController dashboardController;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        InternalResourceViewResolver viewResolver = new InternalResourceViewResolver();
        viewResolver.setPrefix("/templates/");
        viewResolver.setSuffix(".html");

        mockMvc = MockMvcBuilders.standaloneSetup(dashboardController)
                .setViewResolvers(viewResolver)
                .build();

        Currency ghs = new Currency("GHS", "Ghana Cedi", "GH₵");
        User user = new User("Alice", "alice@example.com", "hash", ghs);
        user.setId(1L);

        CustomUserDetails principal = new CustomUserDetails(user);
        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("GET /dashboard should load student financial metrics and render dashboard view")
    void testDashboardViewSuccess() throws Exception {
        UserResponse userResponse = new UserResponse(1L, "Alice", "alice@example.com", "GHS", "GH₵", LocalDateTime.now());
        when(userService.getUserById(1L)).thenReturn(userResponse);

        FinancialSummaryResponse summary = new FinancialSummaryResponse(
                new BigDecimal("1000.00"),
                new BigDecimal("400.00"),
                new BigDecimal("600.00"),
                LocalDate.now().withDayOfMonth(1),
                LocalDate.now(),
                5
        );
        when(transactionService.calculateFinancialSummary(eq(1L), any(), any())).thenReturn(summary);
        when(transactionService.getTransactionsByUserId(1L)).thenReturn(Collections.emptyList());
        when(budgetService.getBudgetsByUserId(1L)).thenReturn(Collections.emptyList());
        when(recommendationService.getRecommendations(1L, false)).thenReturn(Collections.emptyList());

        mockMvc.perform(get("/dashboard"))
                .andExpect(status().isOk())
                .andExpect(view().name("dashboard"))
                .andExpect(model().attributeExists("student"))
                .andExpect(model().attributeExists("summary"))
                .andExpect(model().attributeExists("recentTransactions"));
    }

    @Test
    @DisplayName("Dashboard period parameter selects the year-to-date calculation range")
    void yearPeriodUsesYearToDateRange() throws Exception {
        UserResponse userResponse = new UserResponse(1L, "Alice", "alice@example.com", "GHS", "GHâ‚µ", LocalDateTime.now());
        when(userService.getUserById(1L)).thenReturn(userResponse);
        when(transactionService.calculateFinancialSummary(eq(1L), any(), any())).thenReturn(
                new FinancialSummaryResponse(BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                        LocalDate.now().withDayOfYear(1), LocalDate.now(), 0));
        when(transactionService.getTransactionsByUserId(1L)).thenReturn(Collections.emptyList());
        when(budgetService.getBudgetsByUserId(1L)).thenReturn(Collections.emptyList());
        when(recommendationService.getRecommendations(1L, false)).thenReturn(Collections.emptyList());

        mockMvc.perform(get("/dashboard").param("period", "YEAR"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("selectedPeriod", "YEAR"));
        LocalDate today = LocalDate.now();
        verify(transactionService).calculateFinancialSummary(1L, today.withDayOfYear(1), today);
    }
}
