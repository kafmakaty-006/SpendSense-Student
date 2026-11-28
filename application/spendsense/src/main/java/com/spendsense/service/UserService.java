package com.spendsense.service;

import com.spendsense.dto.RegisterRequest;
import com.spendsense.dto.ProfileUpdateRequest;
import com.spendsense.dto.UserResponse;
import com.spendsense.entity.Category;
import com.spendsense.entity.CategoryType;
import com.spendsense.entity.Currency;
import com.spendsense.entity.User;
import com.spendsense.exception.BusinessRuleException;
import com.spendsense.exception.ResourceNotFoundException;
import com.spendsense.repository.CategoryRepository;
import com.spendsense.repository.CurrencyRepository;
import com.spendsense.repository.TransactionRepository;
import com.spendsense.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.nio.charset.StandardCharsets;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final CurrencyRepository currencyRepository;
    private final TransactionRepository transactionRepository;
    private final CategoryRepository categoryRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository,
                       CurrencyRepository currencyRepository,
                       TransactionRepository transactionRepository,
                       CategoryRepository categoryRepository,
                       PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.currencyRepository = currencyRepository;
        this.transactionRepository = transactionRepository;
        this.categoryRepository = categoryRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public UserResponse registerStudent(RegisterRequest request) {
        String email = request.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmail(email)) {
            throw new BusinessRuleException("A student account with email '" + email + "' already exists.");
        }

        String currencyCode = request.getCurrencyCode() != null ? request.getCurrencyCode().trim().toUpperCase() : "GHS";
        Currency currency = currencyRepository.findById(currencyCode)
                .orElseThrow(() -> new ResourceNotFoundException("Currency not supported: " + currencyCode));

        if (!Boolean.TRUE.equals(currency.getIsActive())) {
            throw new BusinessRuleException("Currency is currently inactive: " + currencyCode);
        }

        String hashedPassword = passwordEncoder.encode(request.getPassword());
        User user = new User(request.getFullName().trim(), email, hashedPassword, currency);
        User savedUser = userRepository.save(user);

        // Seed initial essential student categories
        seedDefaultCategories(savedUser);

        return mapToResponse(savedUser);
    }

    private void seedDefaultCategories(User student) {
        if (categoryRepository == null) {
            return;
        }
        // Income categories
        categoryRepository.save(new Category(student, "Allowance", CategoryType.INCOME));
        categoryRepository.save(new Category(student, "Part-Time Job", CategoryType.INCOME));
        categoryRepository.save(new Category(student, "Scholarship / Grants", CategoryType.INCOME));

        // Expense categories
        categoryRepository.save(new Category(student, "Food & Groceries", CategoryType.EXPENSE));
        categoryRepository.save(new Category(student, "Accommodation & Rent", CategoryType.EXPENSE));
        categoryRepository.save(new Category(student, "Transportation", CategoryType.EXPENSE));
        categoryRepository.save(new Category(student, "Books & Stationery", CategoryType.EXPENSE));
        categoryRepository.save(new Category(student, "Utilities & Internet", CategoryType.EXPENSE));
        categoryRepository.save(new Category(student, "Entertainment", CategoryType.EXPENSE));
    }

    @Transactional(readOnly = true)
    public User findUserEntityById(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));
    }

    @Transactional(readOnly = true)
    public UserResponse getUserById(Long userId) {
        User user = findUserEntityById(userId);
        return mapToResponse(user);
    }

    @Transactional(readOnly = true)
    public UserResponse getUserByEmail(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with email: " + email));
        return mapToResponse(user);
    }

    @Transactional(readOnly = true)
    public boolean isEmailUnique(String email) {
        return !userRepository.existsByEmail(email);
    }

    @Transactional
    public UserResponse updateCurrency(Long userId, String newCurrencyCode) {
        User user = findUserEntityById(userId);

        if (user.getCurrency().getCurrencyCode().equalsIgnoreCase(newCurrencyCode)) {
            return mapToResponse(user);
        }

        // Business Rule: Currency cannot be changed after the student's first transaction
        if (transactionRepository.existsByUserId(userId)) {
            throw new BusinessRuleException("Currency cannot be changed after your first transaction has been recorded.");
        }

        Currency currency = currencyRepository.findById(newCurrencyCode.toUpperCase())
                .orElseThrow(() -> new ResourceNotFoundException("Currency not supported: " + newCurrencyCode));

        if (!Boolean.TRUE.equals(currency.getIsActive())) {
            throw new BusinessRuleException("Currency is currently inactive: " + newCurrencyCode);
        }

        user.setCurrency(currency);
        User savedUser = userRepository.save(user);
        return mapToResponse(savedUser);
    }

    @Transactional
    public UserResponse updateProfile(Long userId, ProfileUpdateRequest request) {
        User user = findUserEntityById(userId);
        String name = request.getFullName() == null ? "" : request.getFullName().trim();
        String email = request.getEmail() == null ? "" : request.getEmail().trim().toLowerCase();
        if (name.isBlank() || name.length() > 100) throw new BusinessRuleException("Enter a name of 1 to 100 characters.");
        if (email.isBlank() || email.length() > 254 || !email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$"))
            throw new BusinessRuleException("Enter a valid email address.");
        userRepository.findByEmail(email).filter(existing -> !existing.getId().equals(userId))
                .ifPresent(existing -> { throw new BusinessRuleException("An account already uses that email address."); });
        user.setFullName(name);
        user.setEmail(email);
        return mapToResponse(userRepository.save(user));
    }

    @Transactional
    public String changePassword(Long userId, String currentPassword, String newPassword, String confirmation) {
        User user = findUserEntityById(userId);
        if (currentPassword == null || !passwordEncoder.matches(currentPassword, user.getPasswordHash()))
            throw new BusinessRuleException("Current password is incorrect.");
        if (newPassword == null || newPassword.length() < 8 || newPassword.getBytes(StandardCharsets.UTF_8).length > 72)
            throw new BusinessRuleException("New password must be between 8 and 72 characters.");
        if (!newPassword.equals(confirmation)) throw new BusinessRuleException("New password confirmation does not match.");
        if (passwordEncoder.matches(newPassword, user.getPasswordHash()))
            throw new BusinessRuleException("Choose a password different from your current password.");
        String encoded = passwordEncoder.encode(newPassword);
        user.setPasswordHash(encoded);
        userRepository.save(user);
        return encoded;
    }

    private UserResponse mapToResponse(User user) {
        String symbol = user.getCurrency() != null ? user.getCurrency().getSymbol() : "";
        String code = user.getCurrency() != null ? user.getCurrency().getCurrencyCode() : "";
        return new UserResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                code,
                symbol,
                user.getCreatedAt()
        );
    }
}
