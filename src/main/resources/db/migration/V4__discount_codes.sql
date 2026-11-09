-- Discount codes. A code takes a percentage off the items total, up to a cap, once the items cost at
-- least the code's minimum. Each order keeps the discount it got, so total = subtotal - discount + fee.

CREATE TABLE discount_code (
  id            BIGINT        NOT NULL AUTO_INCREMENT PRIMARY KEY,
  code          VARCHAR(20)   NOT NULL,
  percent_off   INT           NOT NULL,
  max_discount  DECIMAL(10,2) NOT NULL,
  minimum_order DECIMAL(10,2) NOT NULL,
  active        BOOLEAN       NOT NULL,
  CONSTRAINT uq_discount_code_code UNIQUE (code),
  CONSTRAINT ck_discount_code_percent CHECK (percent_off BETWEEN 1 AND 100)
);

INSERT INTO discount_code (code, percent_off, max_discount, minimum_order, active) VALUES
  ('WELCOME20', 20, 100.00, 300.00, TRUE),
  ('FUCHKA15', 15, 60.00, 200.00, TRUE),
  ('MONSOON25', 25, 150.00, 400.00, FALSE);

ALTER TABLE orders ADD COLUMN discount DECIMAL(10,2) NOT NULL DEFAULT 0.00;
ALTER TABLE orders DROP CONSTRAINT ck_orders_total;
ALTER TABLE orders ADD CONSTRAINT ck_orders_total CHECK (total = subtotal - discount + delivery_fee);
