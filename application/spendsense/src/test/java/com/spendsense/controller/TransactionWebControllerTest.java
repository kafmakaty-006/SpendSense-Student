package com.spendsense.controller;

import com.spendsense.dto.CategoryResponse;
import com.spendsense.dto.TransactionRequest;
import com.spendsense.dto.TransactionResponse;
import com.spendsense.dto.UserResponse;
import com.spendsense.entity.CategoryType;
import com.spendsense.entity.Currency;
import com.spendsense.entity.User;
import com.spendsense.security.CustomUserDetails;
import com.spendsense.service.CategoryService;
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
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class TransactionWebControllerTest {

    @Mock
    private TransactionService transactionService;

    @Mock
    private CategoryService categoryService;

    @Mock
    private UserService userService;

    @InjectMocks
    private TransactionWebController transactionWebController;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        InternalResourceViewResolver viewResolver = new InternalResourceViewResolver();
        viewResolver.setPrefix("/templates/");
        viewResolver.setSuffix(".html");

        mockMvc = MockMvcBuilders.standaloneSetup(transactionWebController)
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
    @DisplayName("GET /transactions should load transactions and categories")
    void testListTransactions() throws Exception {
        UserResponse userResponse = new UserResponse(1L, "Alice", "alice@example.com", "GHS", "GH₵", LocalDateTime.now());
        when(userService.getUserById(1L)).thenReturn(userResponse);
        when(categoryService.getCategoriesByUserId(1L)).thenReturn(List.of(
                new CategoryResponse(10L, 1L, "Food", CategoryType.EXPENSE, LocalDateTime.now())
        ));
        when(transactionService.searchTransactions(1L, null, null, null, null)).thenReturn(List.of(
                new TransactionResponse(100L, 1L, 10L, "Food", CategoryType.EXPENSE, new BigDecimal("25.00"), "Lunch", LocalDate.now(), LocalDateTime.now())
        ));

        mockMvc.perform(get("/transactions"))
                .andExpect(status().isOk())
                .andExpect(view().name("transactions"))
                .andExpect(model().attributeExists("transactions"))
                .andExpect(model().attributeExists("categories"))
                .andExpect(model().attributeExists("student"));
    }

    @Test
    @DisplayName("POST /transactions with valid data should record transaction and redirect")
    void testRecordTransactionSuccess() throws Exception {
        TransactionResponse txRes = new TransactionResponse(101L, 1L, 10L, "Food", CategoryType.EXPENSE, new BigDecimal("50.00"), "Grocery", LocalDate.now(), LocalDateTime.now());
        when(transactionService.recordTransaction(eq(1L), any(TransactionRequest.class))).thenReturn(txRes);

        mockMvc.perform(post("/transactions")
                        .param("categoryId", "10")
                        .param("amount", "50.00")
                        .param("transactionDate", LocalDate.now().toString())
                        .param("description", "Supermarket"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/transactions"))
                .andExpect(flash().attributeExists("successMessage"));

        verify(transactionService).recordTransaction(eq(1L), any(TransactionRequest.class));
    }
}
