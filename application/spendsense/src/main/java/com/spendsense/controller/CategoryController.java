package com.spendsense.controller;

import com.spendsense.dto.CategoryRequest;
import com.spendsense.dto.CategoryResponse;
import com.spendsense.entity.CategoryType;
import com.spendsense.exception.UnauthorizedOperationException;
import com.spendsense.security.SecurityUtils;
import com.spendsense.service.CategoryService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;

/**
 * REST controller for student spending categories.
 *
 * <h3>Security note</h3>
 * Requests are authenticated, and the {@code userId} path variable is checked
 * against the server-side principal before it is forwarded to the service.
 * <p>
 * The application resolves the current user from Spring Security so that identity is
 * resolved on the server side — never trusted from the client request.
 */
@RestController
@RequestMapping("/api/users/{userId}/categories")
public class CategoryController {

    private final CategoryService categoryService;

    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    /**
     * Create a new spending or income category for a student.
     *
     * @param userId  the owning student's ID (path)
     * @param request the category name and type (validated body)
     * @return the created category with HTTP 201
     */
    @PostMapping
    public ResponseEntity<CategoryResponse> createCategory(
            @PathVariable Long userId,
            @Valid @RequestBody CategoryRequest request) {

        CategoryResponse created = categoryService.createCategory(verifyCurrentUser(userId), request);
        return new ResponseEntity<>(created, HttpStatus.CREATED);
    }

    /**
     * List all categories belonging to a student, optionally filtered by type.
     *
     * @param userId the owning student's ID (path)
     * @param type   optional INCOME or EXPENSE filter (query parameter)
     * @return list of matching categories with HTTP 200
     */
    @GetMapping
    public ResponseEntity<List<CategoryResponse>> getCategories(
            @PathVariable Long userId,
            @RequestParam(required = false) CategoryType type) {

        List<CategoryResponse> categories;
        if (type != null) {
            categories = categoryService.getCategoriesByUserIdAndType(verifyCurrentUser(userId), type);
        } else {
            categories = categoryService.getCategoriesByUserId(verifyCurrentUser(userId));
        }
        return ResponseEntity.ok(categories);
    }

    /**
     * Retrieve a single category by its ID.
     *
     * @param userId     the owning student's ID (path)
     * @param categoryId the category to retrieve (path)
     * @return the category with HTTP 200, or 404/403 if not found/not owned
     */
    @GetMapping("/{categoryId}")
    public ResponseEntity<CategoryResponse> getCategoryById(
            @PathVariable Long userId,
            @PathVariable Long categoryId) {

        CategoryResponse category = categoryService.getCategoryById(verifyCurrentUser(userId), categoryId);
        return ResponseEntity.ok(category);
    }

    /**
     * Update an existing category's name and/or type.
     * <p>
     * The service layer prevents type changes when the category has been used
     * in transactions or budgets (mirrors the database trigger
     * {@code trg_prevent_category_type_change}).
     *
     * @param userId     the owning student's ID (path)
     * @param categoryId the category to update (path)
     * @param request    updated name and type (validated body)
     * @return the updated category with HTTP 200
     */
    @PutMapping("/{categoryId}")
    public ResponseEntity<CategoryResponse> updateCategory(
            @PathVariable Long userId,
            @PathVariable Long categoryId,
            @Valid @RequestBody CategoryRequest request) {

        CategoryResponse updated = categoryService.updateCategory(verifyCurrentUser(userId), categoryId, request);
        return ResponseEntity.ok(updated);
    }

    private Long verifyCurrentUser(Long requestedUserId) {
        Long authenticatedUserId = SecurityUtils.getCurrentUserId();
        if (!authenticatedUserId.equals(requestedUserId)) {
            throw new UnauthorizedOperationException("The requested student does not match the authenticated account.");
        }
        return authenticatedUserId;
    }
}

