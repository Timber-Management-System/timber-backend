-- FR-42 Customer portal (WR-09). A customer signs in as a CUSTOMER user linked by auth.users.customer_id and sees only
-- their own orders, invoices, payments, approved credit notes and cases. Staff invite, suspend and reactivate access.

ALTER TABLE sales.customers
    -- When the last portal invite was sent.
    ADD COLUMN portal_invited_at timestamptz;

UPDATE sales.customers SET portal_access = 'NONE' WHERE portal_access IS NULL;

ALTER TABLE sales.customers
    ALTER COLUMN portal_access SET DEFAULT 'NONE',
    ADD CONSTRAINT ck_customers_portal_access CHECK (portal_access IS NULL OR portal_access IN ('NONE', 'INVITED', 'ACTIVE', 'SUSPENDED'));

-- One portal sign-in per customer.
CREATE UNIQUE INDEX ux_users_customer ON auth.users (customer_id) WHERE customer_id IS NOT NULL;
