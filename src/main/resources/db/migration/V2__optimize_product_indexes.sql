-- Optimize category-based product listing,
-- status filtering and price range queries.

CREATE INDEX idx_products_category_status_price
    ON products (category_id, status, price);