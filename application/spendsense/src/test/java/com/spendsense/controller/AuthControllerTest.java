package com.spendsense.controller;

import com.spendsense.dto.RegisterRequest;
import com.spendsense.dto.UserResponse;
import com.spendsense.entity.Currency;
import com.spendsense.exception.BusinessRuleException;
import com.spendsense.repository.CurrencyRepository;
import com.spendsense.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.servlet.view.InternalResourceViewResolver;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private UserService userService;

    @Mock
    private CurrencyRepository currencyRepository;

    @InjectMocks
    private AuthController authController;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        InternalResourceViewResolver viewResolver = new InternalResourceViewResolver();
        viewResolver.setPrefix("/templates/");
        viewResolver.setSuffix(".html");

        mockMvc = MockMvcBuilders.standaloneSetup(authController)
                .setViewResolvers(viewResolver)
                .build();
    }

    @Test
    @DisplayName("GET /login should display login view")
    void testShowLoginForm() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(view().name("login"));
    }

    @Test
    @DisplayName("GET /register should display registration view and load currencies")
    void testShowRegistrationForm() throws Exception {
        when(currencyRepository.findByIsActiveTrue()).thenReturn(List.of(
                new Currency("GHS", "Ghanaian Cedi", "GH₵"),
                new Currency("USD", "United States Dollar", "$")
        ));

        mockMvc.perform(get("/register"))
                .andExpect(status().isOk())
                .andExpect(view().name("register"))
                .andExpect(model().attributeExists("currencies"))
                .andExpect(model().attributeExists("registerRequest"));
    }

    @Test
    @DisplayName("POST /register with valid data should redirect to /login with success message")
    void testProcessRegistrationSuccess() throws Exception {
        UserResponse response = new UserResponse(1L, "Kwame Mensah", "kwame@spendsense.edu", "GHS", "GH₵", LocalDateTime.now());
        when(userService.registerStudent(any(RegisterRequest.class))).thenReturn(response);

        mockMvc.perform(post("/register")
                        .param("fullName", "Kwame Mensah")
                        .param("email", "kwame@spendsense.edu")
                        .param("password", "SecurePass123!")
                        .param("currencyCode", "GHS"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"))
                .andExpect(flash().attributeExists("successMessage"));

        verify(userService).registerStudent(any(RegisterRequest.class));
    }

    @Test
    @DisplayName("POST /register with duplicate email should return to register view with error")
    void testProcessRegistrationDuplicateEmail() throws Exception {
        when(userService.registerStudent(any(RegisterRequest.class)))
                .thenThrow(new BusinessRuleException("A student account with email 'kwame@spendsense.edu' already exists."));
        when(currencyRepository.findByIsActiveTrue()).thenReturn(List.of(
                new Currency("GHS", "Ghanaian Cedi", "GH₵")
        ));

        mockMvc.perform(post("/register")
                        .param("fullName", "Kwame Mensah")
                        .param("email", "kwame@spendsense.edu")
                        .param("password", "SecurePass123!")
                        .param("currencyCode", "GHS"))
                .andExpect(status().isOk())
                .andExpect(view().name("register"))
                .andExpect(model().attributeExists("errorMessage"));
    }

    @Test
    @DisplayName("POST /register with invalid email format should stay on register view with validation error")
    void testProcessRegistrationInvalidEmail() throws Exception {
        when(currencyRepository.findByIsActiveTrue()).thenReturn(List.of(
                new Currency("GHS", "Ghanaian Cedi", "GH₵")
        ));

        mockMvc.perform(post("/register")
                        .param("fullName", "Kwame Mensah")
                        .param("email", "invalid-email-format")
                        .param("password", "123456")
                        .param("currencyCode", "GHS"))
                .andExpect(status().isOk())
                .andExpect(view().name("register"))
                .andExpect(model().hasErrors());

        verify(userService, never()).registerStudent(any());
    }
}
