package com.spendsense.demo;

import com.spendsense.entity.*;
import com.spendsense.repository.*;
import com.spendsense.service.RecommendationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

/**
 * Optional demonstration data initializer for lecturer presentations.
 *
 * ONLY active when the 'demo' Spring profile is explicitly specified, e.g.:
 *   --spring.profiles.active=demo
 * or
 *   $env:SPRING_PROFILES_ACTIVE="demo"
 */
@Component
@Profile("demo")
public class DemoDataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataInitializer.class);
    private static final String DEMO_EMAIL = "student.demo@spendsense.edu";

    private final UserRepository userRepository;
    private final CurrencyRepository currencyRepository;
    private final CategoryRepository categoryRepository;
    private final TransactionRepository transactionRepository;
    private final BudgetRepository budgetRepository;
    private final BudgetCategoryRepository budgetCategoryRepository;
    private final RecommendationService recommendationService;
    private final PasswordEncoder passwordEncoder;

    public DemoDataInitializer(UserRepository userRepository,
                               CurrencyRepository currencyRepository,
                               CategoryRepository categoryRepository,
                               TransactionRepository transactionRepository,
                               BudgetRepository budgetRepository,
                               BudgetCategoryRepository budgetCategoryRepository,
                               RecommendationService recommendationService,
                               PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.currencyRepository = currencyRepository;
        this.categoryRepository = categoryRepository;
        this.transactionRepository = transactionRepository;
        this.budgetRepository = budgetRepository;
        this.budgetCategoryRepository = budgetCategoryRepository;
        this.recommendationService = recommendationService;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        log.info("Checking SpendSense Demo Data status...");

        if (userRepository.existsByEmail(DEMO_EMAIL)) {
            log.info("Demo account ({}) already exists. Skipping duplicate initialization.", DEMO_EMAIL);
            return;
        }

        log.info("Initializing comprehensive demonstration data for presentation...");

        // Ensure GHS currency is available
        Currency ghs = currencyRepository.findById("GHS").orElseGet(() ->
                currencyRepository.save(new Currency("GHS", "Ghanaian Cedi", "GH₵")));

        // Demo accounts must use an operator-supplied secret; never ship a default credential.
        String demoPassword = System.getenv("DEMO_USER_PASSWORD");
        if (demoPassword == null || demoPassword.isBlank()) {
            log.warn("Demo profile is active but DEMO_USER_PASSWORD is unset; skipping demo account initialization.");
            return;
        }

        // 1. Create Demo Student
        User demoStudent = new User("Kwame Mensah (Demo Student)", DEMO_EMAIL,
                passwordEncoder.encode(demoPassword), ghs);
        demoStudent = userRepository.save(demoStudent);
        Long userId = demoStudent.getId();

        // 2. Create Categories
        Category catAllowance = categoryRepository.save(new Category(demoStudent, "Monthly Allowance", CategoryType.INCOME));
        Category catTutoring = categoryRepository.save(new Category(demoStudent, "Peer Tutoring", CategoryType.INCOME));
        Category catScholarship = categoryRepository.save(new Category(demoStudent, "Academic Bursary", CategoryType.INCOME));

        Category catFood = categoryRepository.save(new Category(demoStudent, "Campus Food & Groceries", CategoryType.EXPENSE));
        Category catRent = categoryRepository.save(new Category(demoStudent, "Hostel Accommodation", CategoryType.EXPENSE));
        Category catBooks = categoryRepository.save(new Category(demoStudent, "Books & Course Material", CategoryType.EXPENSE));
        Category catTransport = categoryRepository.save(new Category(demoStudent, "Transport & Shuttle", CategoryType.EXPENSE));
        Category catData = categoryRepository.save(new Category(demoStudent, "Internet & Airtime", CategoryType.EXPENSE));
        Category catEntertainment = categoryRepository.save(new Category(demoStudent, "Social & Entertainment", CategoryType.EXPENSE));

        // 3. Current Month Date Calculations
        LocalDate now = LocalDate.now();
        LocalDate startOfMonth = now.withDayOfMonth(1);
        LocalDate endOfMonth = now.withDayOfMonth(now.lengthOfMonth());

        // 4. Record Realistic Student Transactions
        // Incomes
        transactionRepository.save(new Transaction(demoStudent, catAllowance, new BigDecimal("1200.00"), "Monthly stipend from parents", startOfMonth));
        transactionRepository.save(new Transaction(demoStudent, catTutoring, new BigDecimal("350.00"), "Java tutoring for CS year 1 students", startOfMonth.plusDays(5)));
        transactionRepository.save(new Transaction(demoStudent, catScholarship, new BigDecimal("800.00"), "Semester faculty book allowance", startOfMonth.plusDays(10)));

        // Expenses
        transactionRepository.save(new Transaction(demoStudent, catRent, new BigDecimal("600.00"), "Monthly hostel room share", startOfMonth.plusDays(1)));
        transactionRepository.save(new Transaction(demoStudent, catBooks, new BigDecimal("180.00"), "Algorithms textbook and laboratory notebook", startOfMonth.plusDays(3)));
        transactionRepository.save(new Transaction(demoStudent, catFood, new BigDecimal("75.50"), "Campus cafeteria meal tokens", startOfMonth.plusDays(4)));
        transactionRepository.save(new Transaction(demoStudent, catTransport, new BigDecimal("45.00"), "Weekly bus transit pass", startOfMonth.plusDays(6)));
        transactionRepository.save(new Transaction(demoStudent, catFood, new BigDecimal("120.00"), "Supermarket grocery restocking", startOfMonth.plusDays(8)));
        transactionRepository.save(new Transaction(demoStudent, catData, new BigDecimal("80.00"), "Monthly campus Wi-Fi & mobile data bundle", startOfMonth.plusDays(9)));
        transactionRepository.save(new Transaction(demoStudent, catFood, new BigDecimal("95.00"), "Weekend dinner with study group", startOfMonth.plusDays(12)));
        transactionRepository.save(new Transaction(demoStudent, catEntertainment, new BigDecimal("50.00"), "Cinema ticket & snacks", startOfMonth.plusDays(14)));
        transactionRepository.save(new Transaction(demoStudent, catFood, new BigDecimal("65.00"), "Campus dining hall card top-up", startOfMonth.plusDays(16)));
        transactionRepository.save(new Transaction(demoStudent, catTransport, new BigDecimal("30.00"), "Campus taxi during heavy rain", startOfMonth.plusDays(17)));

        // 5. Create Active Semester Budget
        Budget budget = new Budget(demoStudent, "Current Month Semester Budget", new BigDecimal("1500.00"), startOfMonth, endOfMonth);
        budget = budgetRepository.save(budget);

        // Assign category spending limits
        budgetCategoryRepository.save(new BudgetCategory(demoStudent, budget, catFood, new BigDecimal("400.00")));
        budgetCategoryRepository.save(new BudgetCategory(demoStudent, budget, catRent, new BigDecimal("600.00")));
        budgetCategoryRepository.save(new BudgetCategory(demoStudent, budget, catBooks, new BigDecimal("250.00")));
        budgetCategoryRepository.save(new BudgetCategory(demoStudent, budget, catTransport, new BigDecimal("120.00")));
        budgetCategoryRepository.save(new BudgetCategory(demoStudent, budget, catData, new BigDecimal("100.00")));

        // 6. Generate Rule-Based Recommendations automatically
        try {
            recommendationService.generateBudgetRecommendations(userId, budget.getId());
        } catch (Exception e) {
            log.warn("Auto-generation of budget recommendations during demo seeding: {}", e.getMessage());
        }

        log.info("==================================================================");
        log.info("  SpendSense Student DEMO ACCOUNT READY");
        log.info("  Email:    {}", DEMO_EMAIL);
        log.info("==================================================================");
    }
}

