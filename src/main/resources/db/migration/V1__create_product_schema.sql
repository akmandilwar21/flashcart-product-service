CREATE TABLE categories (
                            id BIGINT AUTO_INCREMENT PRIMARY KEY,
                            name VARCHAR(100) NOT NULL UNIQUE,
                            description TEXT,
                            created_at DATETIME(6) NOT NULL
        DEFAULT CURRENT_TIMESTAMP(6),
                            updated_at DATETIME(6) NOT NULL
        DEFAULT CURRENT_TIMESTAMP(6)
        ON UPDATE CURRENT_TIMESTAMP(6)
);

CREATE TABLE products (
                          id BIGINT AUTO_INCREMENT PRIMARY KEY,
                          name VARCHAR(255) NOT NULL,
                          description TEXT,
                          sku VARCHAR(100) NOT NULL UNIQUE,
                          price DECIMAL(12, 2) NOT NULL,
                          image_url VARCHAR(2048),
                          status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
                          category_id BIGINT NOT NULL,
                          created_at DATETIME(6) NOT NULL
        DEFAULT CURRENT_TIMESTAMP(6),
                          updated_at DATETIME(6) NOT NULL
        DEFAULT CURRENT_TIMESTAMP(6)
        ON UPDATE CURRENT_TIMESTAMP(6),
                          version BIGINT NOT NULL DEFAULT 0,

                          CONSTRAINT fk_product_category
                              FOREIGN KEY (category_id)
                                  REFERENCES categories(id),

                          CONSTRAINT chk_product_price
                              CHECK (price >= 0),

                          CONSTRAINT chk_product_status
                              CHECK (status IN ('ACTIVE', 'INACTIVE', 'DRAFT'))
);