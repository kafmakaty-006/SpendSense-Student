package com.spendsense.service;

import com.spendsense.dto.RegisterRequest;
import com.spendsense.dto.ProfileUpdateRequest;
import com.spendsense.dto.UserResponse;
import com.spendsense.entity.Currency;
import com.spendsense.entity.User;
import com.spendsense.exception.BusinessRuleException;
import com.spendsense.repository.CategoryRepository;
import com.spendsense.repository.CurrencyRepository;
import com.spendsense.repository.TransactionRepository;
import com.spendsense.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private CurrencyRepository currencyRepository;

    @Mock
    private TransactionRepository transactionRepository;

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserService userService;

    private User alice;
    private Currency ghs;
    private Currency usd;

    @BeforeEach
    void setUp() {
        ghs = new Currency("GHS", "Ghanaian Cedi", "GH₵");
        usd = new Currency("USD", "United States Dollar", "$");

        alice = new User("Alice Doe", "alice@example.com", "secret_hash", ghs);
        alice.setId(1L);
    }

    @Test
    @DisplayName("Should block currency change after a student records transactions")
    void testBlockCurrencyChangeAfterTransaction() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(alice));
        when(transactionRepository.existsByUserId(1L)).thenReturn(true);

        BusinessRuleException ex = assertThrows(BusinessRuleException.class,
                () -> userService.updateCurrency(1L, "USD"));
        assertTrue(ex.getMessage().contains("first transaction"));
    }

    @Test
    @DisplayName("Should allow currency change when student has zero transactions")
    void testAllowCurrencyChangeWhenNoTransactions() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(alice));
        when(transactionRepository.existsByUserId(1L)).thenReturn(false);
        when(currencyRepository.findById("USD")).thenReturn(Optional.of(usd));
        when(userRepository.save(any(User.class))).thenReturn(alice);

        UserResponse response = userService.updateCurrency(1L, "USD");

        assertNotNull(response);
        assertEquals("USD", response.getCurrencyCode());
    }

    @Test
    @DisplayName("Should verify email uniqueness")
    void testEmailUniqueness() {
        when(userRepository.existsByEmail("taken@example.com")).thenReturn(true);
        when(userRepository.existsByEmail("free@example.com")).thenReturn(false);

        assertFalse(userService.isEmailUnique("taken@example.com"));
        assertTrue(userService.isEmailUnique("free@example.com"));
    }

    @Test
    @DisplayName("Should successfully register a new student with BCrypt hash and default categories")
    void testRegisterStudentSuccess() {
        RegisterRequest req = new RegisterRequest("Bob Smith", "bob@example.com", "PlainPass123", "GHS");

        when(userRepository.existsByEmail("bob@example.com")).thenReturn(false);
        when(currencyRepository.findById("GHS")).thenReturn(Optional.of(ghs));
        when(passwordEncoder.encode("PlainPass123")).thenReturn("$2a$10$hashedBobPassword");

        User savedBob = new User("Bob Smith", "bob@example.com", "$2a$10$hashedBobPassword", ghs);
        savedBob.setId(2L);
        when(userRepository.save(any(User.class))).thenReturn(savedBob);

        UserResponse res = userService.registerStudent(req);

        assertNotNull(res);
        assertEquals(2L, res.getId());
        assertEquals("Bob Smith", res.getFullName());
        assertEquals("bob@example.com", res.getEmail());
        assertEquals("GHS", res.getCurrencyCode());
        verify(passwordEncoder).encode("PlainPass123");
        verify(categoryRepository, atLeastOnce()).save(any());
    }

    @Test
    @DisplayName("Should reject registration if email is already taken")
    void testRegisterDuplicateEmailThrowsException() {
        RegisterRequest req = new RegisterRequest("Alice Again", "alice@example.com", "Password123", "GHS");
        when(userRepository.existsByEmail("alice@example.com")).thenReturn(true);

        BusinessRuleException ex = assertThrows(BusinessRuleException.class,
                () -> userService.registerStudent(req));
        assertTrue(ex.getMessage().contains("already exists"));
    }

    @Test
    void profileUpdateNormalizesNameAndEmail() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(alice));
        when(userRepository.findByEmail("alice@example.com")).thenReturn(Optional.of(alice));
        when(userRepository.save(alice)).thenReturn(alice);
        UserResponse response = userService.updateProfile(1L, new ProfileUpdateRequest(" Alice Doe ", " ALICE@example.com "));
        assertEquals("Alice Doe", response.getFullName());
        assertEquals("alice@example.com", response.getEmail());
    }

    @Test
    void passwordChangeChecksCurrentAndStoresEncodedReplacement() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(alice));
        when(passwordEncoder.matches("old-password", "secret_hash")).thenReturn(true);
        when(passwordEncoder.matches("new-password", "secret_hash")).thenReturn(false);
        when(passwordEncoder.encode("new-password")).thenReturn("new_hash");
        userService.changePassword(1L, "old-password", "new-password", "new-password");
        assertEquals("new_hash", alice.getPasswordHash());
        verify(userRepository).save(alice);
    }

    @Test
    void passwordChangeRejectsIncorrectCurrentPassword() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(alice));
        when(passwordEncoder.matches("wrong", "secret_hash")).thenReturn(false);
        assertThrows(BusinessRuleException.class,
                () -> userService.changePassword(1L, "wrong", "new-password", "new-password"));
        verify(passwordEncoder, never()).encode(any());
    }
}
