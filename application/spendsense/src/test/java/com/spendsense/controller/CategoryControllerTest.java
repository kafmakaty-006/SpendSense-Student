package com.spendsense.controller;

import com.spendsense.dto.CategoryRequest;
import com.spendsense.dto.CategoryResponse;
import com.spendsense.entity.CategoryType;
import com.spendsense.exception.BusinessRuleException;
import com.spendsense.exception.GlobalExceptionHandler;
import com.spendsense.exception.ResourceNotFoundException;
import com.spendsense.exception.UnauthorizedOperationException;
import com.spendsense.entity.User;
import com.spendsense.security.CustomUserDetails;
import com.spendsense.service.CategoryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import java.time.LocalDateTime;
import java.util.List;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Unit tests for {@link CategoryController}.
 *
 * Uses standalone MockMvc with the GlobalExceptionHandler — no Spring context
 * is loaded, so no database connection or DB_PASSWORD is required.
 */
@ExtendWith(MockitoExtension.class)
class CategoryControllerTest {

    @Mock
    private CategoryService categoryService;

    @InjectMocks
    private CategoryController categoryController;

    private MockMvc mockMvc;

    private static final String BASE_URL = "/api/users/1/categories";
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 11, 20, 12, 0, 0);

    @BeforeEach
    void setUp() {
        User student = new User();
        student.setId(1L);
        CustomUserDetails principal = new CustomUserDetails(student);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, "", principal.getAuthorities()));
        mockMvc = MockMvcBuilders.standaloneSetup(categoryController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    @DisplayName("Rejects a URL student ID that differs from the authenticated student")
    void testCannotSubstituteAnotherStudentId() throws Exception {
        mockMvc.perform(get("/api/users/2/categories"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message", is("The requested student does not match the authenticated account.")));
    }

    // ==================== POST — create category ====================

    @Test
    @DisplayName("POST /api/users/{userId}/categories — creates category, returns 201")
    void testCreateCategorySuccess() throws Exception {
        CategoryResponse response = new CategoryResponse(10L, 1L, "Food", CategoryType.EXPENSE, NOW);

        when(categoryService.createCategory(eq(1L), any(CategoryRequest.class)))
                .thenReturn(response);

        String json = """
                {"name": "Food", "categoryType": "EXPENSE"}
                """;

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", is(10)))
                .andExpect(jsonPath("$.userId", is(1)))
                .andExpect(jsonPath("$.name", is("Food")))
                .andExpect(jsonPath("$.categoryType", is("EXPENSE")));
    }

    @Test
    @DisplayName("POST with blank name — returns 400 with validation error")
    void testCreateCategoryBlankName() throws Exception {
        String json = """
                {"name": "", "categoryType": "EXPENSE"}
                """;

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", is("Validation failed")))
                .andExpect(jsonPath("$.errors").isArray());
    }

    @Test
    @DisplayName("POST with null category type — returns 400 with validation error")
    void testCreateCategoryNullType() throws Exception {
        String json = """
                {"name": "Food", "categoryType": null}
                """;

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", is("Validation failed")));
    }

    @Test
    @DisplayName("POST with duplicate category name — returns 400 (BusinessRuleException)")
    void testCreateCategoryDuplicate() throws Exception {
        when(categoryService.createCategory(eq(1L), any(CategoryRequest.class)))
                .thenThrow(new BusinessRuleException("An EXPENSE category named 'Food' already exists."));

        String json = """
                {"name": "Food", "categoryType": "EXPENSE"}
                """;

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)))
                .andExpect(jsonPath("$.message", is("An EXPENSE category named 'Food' already exists.")));
    }

    // ==================== GET — list categories ====================

    @Test
    @DisplayName("GET /api/users/{userId}/categories — lists all categories, returns 200")
    void testGetAllCategories() throws Exception {
        List<CategoryResponse> categories = List.of(
                new CategoryResponse(1L, 1L, "Allowance", CategoryType.INCOME, NOW),
                new CategoryResponse(2L, 1L, "Food", CategoryType.EXPENSE, NOW),
                new CategoryResponse(3L, 1L, "Transport", CategoryType.EXPENSE, NOW)
        );

        when(categoryService.getCategoriesByUserId(1L)).thenReturn(categories);

        mockMvc.perform(get(BASE_URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].name", is("Allowance")))
                .andExpect(jsonPath("$[1].name", is("Food")));
    }

    @Test
    @DisplayName("GET with type=EXPENSE filter — returns only expense categories")
    void testGetCategoriesFilteredByType() throws Exception {
        List<CategoryResponse> expenses = List.of(
                new CategoryResponse(2L, 1L, "Food", CategoryType.EXPENSE, NOW),
                new CategoryResponse(3L, 1L, "Transport", CategoryType.EXPENSE, NOW)
        );

        when(categoryService.getCategoriesByUserIdAndType(1L, CategoryType.EXPENSE))
                .thenReturn(expenses);

        mockMvc.perform(get(BASE_URL).param("type", "EXPENSE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].categoryType", is("EXPENSE")));
    }

    // ==================== GET — single category by ID ====================

    @Test
    @DisplayName("GET /api/users/{userId}/categories/{id} — returns 200 for owned category")
    void testGetCategoryByIdSuccess() throws Exception {
        CategoryResponse response = new CategoryResponse(10L, 1L, "Food", CategoryType.EXPENSE, NOW);

        when(categoryService.getCategoryById(1L, 10L)).thenReturn(response);

        mockMvc.perform(get(BASE_URL + "/10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(10)))
                .andExpect(jsonPath("$.name", is("Food")));
    }

    @Test
    @DisplayName("GET non-existent category — returns 404")
    void testGetCategoryNotFound() throws Exception {
        when(categoryService.getCategoryById(1L, 999L))
                .thenThrow(new ResourceNotFoundException("Category not found with id: 999"));

        mockMvc.perform(get(BASE_URL + "/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status", is(404)))
                .andExpect(jsonPath("$.message", is("Category not found with id: 999")));
    }

    @Test
    @DisplayName("GET another student's category — returns 403")
    void testGetCategoryUnauthorized() throws Exception {
        when(categoryService.getCategoryById(1L, 50L))
                .thenThrow(new UnauthorizedOperationException("Category does not belong to the requesting student."));

        mockMvc.perform(get(BASE_URL + "/50"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status", is(403)))
                .andExpect(jsonPath("$.message", is("Category does not belong to the requesting student.")));
    }

    // ==================== PUT — update category ====================

    @Test
    @DisplayName("PUT /api/users/{userId}/categories/{id} — updates category, returns 200")
    void testUpdateCategorySuccess() throws Exception {
        CategoryResponse updated = new CategoryResponse(10L, 1L, "Groceries", CategoryType.EXPENSE, NOW);

        when(categoryService.updateCategory(eq(1L), eq(10L), any(CategoryRequest.class)))
                .thenReturn(updated);

        String json = """
                {"name": "Groceries", "categoryType": "EXPENSE"}
                """;

        mockMvc.perform(put(BASE_URL + "/10")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name", is("Groceries")));
    }

    @Test
    @DisplayName("PUT with type change on used category — returns 400")
    void testUpdateCategoryTypeChangeDenied() throws Exception {
        when(categoryService.updateCategory(eq(1L), eq(5L), any(CategoryRequest.class)))
                .thenThrow(new BusinessRuleException("Cannot change category type after it has been used in transactions or budgets."));

        String json = """
                {"name": "Food", "categoryType": "INCOME"}
                """;

        mockMvc.perform(put(BASE_URL + "/5")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", is("Cannot change category type after it has been used in transactions or budgets.")));
    }
}
