-- ================================================================
-- SpendSense Student - database constraint tests
-- Uses fictional test data inside a transaction and ROLLS BACK at the end.
-- Run with mysql.exe --force so it keeps going after each expected error.
-- ================================================================
USE spendsense_db;
START TRANSACTION;

SELECT '--- SETUP (should produce no errors) ---' AS step;

INSERT INTO users (full_name, email, password_hash)
VALUES ('Test Alice', 'alice@test.invalid', 'not-a-real-hash');
SET @alice = LAST_INSERT_ID();

INSERT INTO users (full_name, email, password_hash)
VALUES ('Test Bob', 'bob@test.invalid', 'not-a-real-hash');
SET @bob = LAST_INSERT_ID();

INSERT INTO categories (user_id, name, category_type) VALUES
    (@alice, 'Food',      'EXPENSE'),
    (@alice, 'Transport', 'EXPENSE'),
    (@alice, 'Allowance', 'INCOME'),
    (@alice, 'Unused',    'EXPENSE'),
    (@bob,   'Food',      'EXPENSE');

SET @a_food      = (SELECT id FROM categories WHERE user_id = @alice AND name = 'Food');
SET @a_transport = (SELECT id FROM categories WHERE user_id = @alice AND name = 'Transport');
SET @a_allowance = (SELECT id FROM categories WHERE user_id = @alice AND name = 'Allowance');
SET @a_unused    = (SELECT id FROM categories WHERE user_id = @alice AND name = 'Unused');
SET @b_food      = (SELECT id FROM categories WHERE user_id = @bob   AND name = 'Food');

SELECT '--- P1: valid transactions (expect OK) ---' AS test;
INSERT INTO transactions (user_id, category_id, amount, description, transaction_date) VALUES
    (@alice, @a_food,      25.50, 'test', '2026-11-01'),
    (@alice, @a_transport, 10.00, 'test', '2026-11-02');

SELECT '--- P2: valid budget (expect OK) ---' AS test;
INSERT INTO budgets (user_id, name, total_limit, start_date, end_date)
VALUES (@alice, 'Test budget', 500.00, '2026-11-01', '2026-11-30');
SET @a_budget = LAST_INSERT_ID();

SELECT '--- P3: limit on an EXPENSE category (expect OK) ---' AS test;
INSERT INTO budget_categories (user_id, budget_id, category_id, spending_limit)
VALUES (@alice, @a_budget, @a_food, 200.00);

SELECT '--- P4: change type of an UNUSED category (expect OK) ---' AS test;
UPDATE categories SET category_type = 'INCOME' WHERE id = @a_unused;

SELECT '--- P5: change currency of a user with NO transactions (expect OK) ---' AS test;
UPDATE users SET currency_code = 'USD' WHERE id = @bob;

-- ----------------------------------------------------------------
-- Tests below should each FAIL
-- ----------------------------------------------------------------
SELECT '--- T1: use another student''s category (expect ERROR 1452) ---' AS test;
INSERT INTO transactions (user_id, category_id, amount, transaction_date)
VALUES (@alice, @b_food, 5.00, '2026-11-03');

SELECT '--- T2: amount = 0 (expect ERROR 3819) ---' AS test;
INSERT INTO transactions (user_id, category_id, amount, transaction_date)
VALUES (@alice, @a_food, 0.00, '2026-11-03');

SELECT '--- T3: negative amount (expect ERROR 3819) ---' AS test;
INSERT INTO transactions (user_id, category_id, amount, transaction_date)
VALUES (@alice, @a_food, -5.00, '2026-11-03');

SELECT '--- T4: budget ends before it starts (expect ERROR 3819) ---' AS test;
INSERT INTO budgets (user_id, name, total_limit, start_date, end_date)
VALUES (@alice, 'Bad dates', 100.00, '2026-11-30', '2026-11-01');

SELECT '--- T5: spending limit on an INCOME category (expect ERROR 1452) ---' AS test;
INSERT INTO budget_categories (user_id, budget_id, category_id, spending_limit)
VALUES (@alice, @a_budget, @a_allowance, 50.00);

SELECT '--- T6: second limit for the same category in a budget (expect ERROR 1062) ---' AS test;
INSERT INTO budget_categories (user_id, budget_id, category_id, spending_limit)
VALUES (@alice, @a_budget, @a_food, 300.00);

SELECT '--- T7: change type of a USED category (expect ERROR 1644 from trigger) ---' AS test;
UPDATE categories SET category_type = 'INCOME' WHERE id = @a_transport;

SELECT '--- T8: change currency after a transaction (expect ERROR 1644 from trigger) ---' AS test;
UPDATE users SET currency_code = 'USD' WHERE id = @alice;

SELECT '--- T9: unknown currency code (expect ERROR 1452) ---' AS test;
INSERT INTO users (full_name, email, password_hash, currency_code)
VALUES ('Test Carol', 'carol@test.invalid', 'not-a-real-hash', 'XYZ');

SELECT '--- T10: duplicate email (expect ERROR 1062) ---' AS test;
INSERT INTO users (full_name, email, password_hash)
VALUES ('Test Alice 2', 'ALICE@test.invalid', 'not-a-real-hash');

SELECT '--- T11: duplicate category name for the same user (expect ERROR 1062) ---' AS test;
INSERT INTO categories (user_id, name, category_type)
VALUES (@alice, 'food', 'EXPENSE');

SELECT '--- T12: dismissed flag without dismissed_at (expect ERROR 3819) ---' AS test;
INSERT INTO recommendations
    (user_id, rule_code, recommendation_type, title, message, reason, is_dismissed)
VALUES (@alice, 'TEST_RULE', 'INFO', 't', 'm', 'r', TRUE);

SELECT '--- T13: recommendation pointing at another student''s budget (expect ERROR 1452) ---' AS test;
INSERT INTO recommendations
    (user_id, budget_id, rule_code, recommendation_type, title, message, reason)
VALUES (@bob, @a_budget, 'TEST_RULE', 'INFO', 't', 'm', 'r');

-- ----------------------------------------------------------------
SELECT '--- CLEAN UP ---' AS step;
ROLLBACK;
SELECT COUNT(*) AS leftover_test_users
FROM users WHERE email LIKE '%@test.invalid';
