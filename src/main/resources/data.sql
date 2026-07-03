-- ====================================================================================
-- 1. NOTIFICATION TEMPLATES
-- Fulfills: Template Management with variable substitution[cite: 1]
-- ====================================================================================
INSERT INTO notification_templates (template_code, subject, body_template, created_at, updated_at)
VALUES
    ('OVERDUE_ALERT_TEMPLATE', 'URGENT: Loan {loanId} is Overdue', 'Dear Customer, your loan {loanId} is overdue. Your current amount due is KES {amountDue}. Please pay immediately to avoid further penalties.', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('PAYMENT_RECEIPT_TEMPLATE', 'Payment Received for Loan {loanId}', 'Dear Customer, we have received your payment of KES {amountPaid}. Your remaining balance is KES {remainingBalance}. Thank you for using Orderly Thrifts Lending.', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);


-- ====================================================================================
-- 2. DYNAMIC NOTIFICATION RULES
-- Fulfills: Configurable Notification Rules based on segment and product[cite: 1]
-- ====================================================================================
-- Rule 1: High-Risk Customers always get both SMS and Email for Overdue alerts
INSERT INTO notification_rules (id, target_template_code, target_segment, target_product_name, priority, active)
VALUES (1, 'OVERDUE_ALERT_TEMPLATE', 'HIGH_RISK', NULL, 100, true);

INSERT INTO notification_rule_channels (rule_id, channel)
VALUES (1, 'SMS'), (1, 'EMAIL');

-- Rule 2: VIP Customers get only Email for Overdue alerts (softer touch)
INSERT INTO notification_rules (id, target_template_code, target_segment, target_product_name, priority, active)
VALUES (2, 'OVERDUE_ALERT_TEMPLATE', 'VIP', NULL, 90, true);

INSERT INTO notification_rule_channels (rule_id, channel)
VALUES (2, 'EMAIL');


-- ====================================================================================
-- 3. LOAN PRODUCTS & DYNAMIC FEES
-- Fulfills: Flexible tenure types and multiple fee types (Service, Daily, Late)[cite: 1]
-- ====================================================================================
-- Product 1: "Payday Express" (Short term in DAYS, aggressive fees)
INSERT INTO loan_products (id, product_external_id, name, description, min_principal_amount, max_principal_amount, tenure_duration, tenure_type, interest_rate_percentage, grace_period_days, status, version, created_at, updated_at)
VALUES (1, gen_random_uuid(), 'Payday Express', 'Short term 14-day loan', 1000.00, 50000.00, 14, 'DAYS', 15.0000, 0, 'ACTIVE', 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-- Fees for Product 1
INSERT INTO loan_product_fees (product_id, fee_name, fee_trigger, calculation_type, amount, application_grace_days)
VALUES
    (1, 'Origination Fee', 'DISBURSEMENT', 'PERCENTAGE', 2.5000, 0),
    (1, 'Late Penalty', 'LATE_PAYMENT', 'FIXED_AMOUNT', 500.00, 3), -- Applies 3 days after due date[cite: 1]
    (1, 'Daily Default Accrual', 'DAILY_ACCRUAL', 'PERCENTAGE', 0.5000, 5);

-- Product 2: "Standard SME Installment" (Long term in MONTHS, standard fees)
INSERT INTO loan_products (id, product_external_id, name, description, min_principal_amount, max_principal_amount, tenure_duration, tenure_type, interest_rate_percentage, grace_period_days, status, version, created_at, updated_at)
VALUES (2, gen_random_uuid(), 'Standard SME Installment', '6-month business loan', 50000.00, 1000000.00, 6, 'MONTHS', 12.5000, 0, 'ACTIVE', 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-- Fees for Product 2
INSERT INTO loan_product_fees (product_id, fee_name, fee_trigger, calculation_type, amount, application_grace_days)
VALUES
    (2, 'Processing Fee', 'DISBURSEMENT', 'FIXED_AMOUNT', 2000.00, 0),
    (2, 'Late Payment Fee', 'LATE_PAYMENT', 'PERCENTAGE', 5.0000, 7);


-- ====================================================================================
-- 4. CUSTOMER PROFILES & PREFERENCES
-- Fulfills: Customer segment logic and individual preferences[cite: 1]
-- ====================================================================================
-- Customer 1: VIP Segment (Opted into all channels)
INSERT INTO customers (id, customer_external_id, first_name, last_name, email, phone_number, national_id, credit_score, total_loan_limit, available_loan_limit, status, version, created_at, updated_at)
VALUES (1, gen_random_uuid(), 'Neville', 'Goddard', 'vip.customer@example.com', '+254700000001', 'ID-123456', 850, 1000000.00, 500000.00, 'ACTIVE', 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

INSERT INTO customer_preferences (customer_external_id, primary_channel, email_enabled, sms_enabled, push_enabled)
VALUES ((SELECT customer_external_id FROM customers WHERE id = 1), 'EMAIL', true, true, true);

-- Customer 2: High Risk Segment (Opted out of SMS, but Rules Engine will override this for defaults)
INSERT INTO customers (id, customer_external_id, first_name, last_name, email, phone_number, national_id, credit_score, total_loan_limit, available_loan_limit, status, version, created_at, updated_at)
VALUES (2, gen_random_uuid(), 'John', 'Doe', 'highrisk.doe@example.com', '+254700000002', 'ID-789012', 450, 20000.00, 10000.00, 'ACTIVE', 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

INSERT INTO customer_preferences (customer_external_id, primary_channel, email_enabled, sms_enabled, push_enabled)
VALUES ((SELECT customer_external_id FROM customers WHERE id = 2), 'EMAIL', true, false, false);


-- ====================================================================================
-- 5. LOANS & INSTALLMENTS
-- Fulfills: Core Ledger state management and setting up the Sweep Job[cite: 1]
-- ====================================================================================

-- Loan 1: Standard Active Loan (For Customer 1) - Demonstrating Consolidated Billing Cycle[cite: 1]
INSERT INTO loans (id, loan_external_id, customer_id, product_id, principal_amount, outstanding_balance, is_consolidated_billing, consolidated_billing_day, status, version, created_at, updated_at)
VALUES (1, gen_random_uuid(), 1, 2, 500000.00, 562500.00, true, 5, 'OPEN', 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-- Future Installment (Not overdue)
INSERT INTO loan_installments (loan_id, installment_number, due_date, amount_due, amount_paid, accumulated_fees, status, version)
VALUES (1, 1, CURRENT_DATE + INTERVAL '1 month', 93750.00, 0.00, 0.00, 'PENDING', 0);


-- Loan 2: OVERDUE LOAN (For Customer 2) - This will be picked up by the Sweep Job immediately[cite: 1]
INSERT INTO loans (id, loan_external_id, customer_id, product_id, principal_amount, outstanding_balance, is_consolidated_billing, consolidated_billing_day, status, version, created_at, updated_at)
VALUES (2, gen_random_uuid(), 2, 1, 10000.00, 11500.00, false, NULL, 'OPEN', 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-- Past Due Installment (Triggering Sweep Job math)
-- Due date is artificially set to 4 days ago to trigger the 3-day grace period Late Fee calculation.
INSERT INTO loan_installments (loan_id, installment_number, due_date, amount_due, amount_paid, accumulated_fees, status, version)
VALUES (2, 1, CURRENT_DATE - INTERVAL '4 days', 11500.00, 0.00, 0.00, 'PENDING', 0);