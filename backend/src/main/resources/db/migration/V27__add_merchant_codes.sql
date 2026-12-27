ALTER TABLE merchants
    ADD COLUMN merchant_code VARCHAR(30);

-- Preserve existing merchants and assign stable legacy codes.
UPDATE merchants
SET merchant_code = 'PP-LEGACY-' || LPAD(id::TEXT, 12, '0')
WHERE merchant_code IS NULL;

ALTER TABLE merchants
    ALTER COLUMN merchant_code SET NOT NULL;

ALTER TABLE merchants
    ADD CONSTRAINT uq_merchants_merchant_code UNIQUE (merchant_code);

-- Razorpay is connected after merchant registration.
ALTER TABLE merchants
    ALTER COLUMN razorpay_account_id DROP NOT NULL;
