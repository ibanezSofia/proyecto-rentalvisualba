ALTER TABLE rentals
    ADD COLUMN late_fee_rate_percent NUMERIC(5, 2) NOT NULL DEFAULT 20.00
        CHECK (late_fee_rate_percent >= 0),
    ADD COLUMN late_fee_amount NUMERIC(12, 2) NOT NULL DEFAULT 0.00
        CHECK (late_fee_amount >= 0);
