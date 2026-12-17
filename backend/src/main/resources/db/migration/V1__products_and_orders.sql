CREATE TABLE products (
    id             UUID           PRIMARY KEY,
    name           VARCHAR(200)   NOT NULL,
    price          NUMERIC(12, 2) NOT NULL CHECK (price >= 0),
    physical_stock INTEGER        NOT NULL CHECK (physical_stock >= 0),
    reserved       INTEGER        NOT NULL CHECK (reserved >= 0 AND reserved <= physical_stock),
    version        BIGINT         NOT NULL
);

CREATE TABLE orders (
    id                UUID         PRIMARY KEY,
    status            VARCHAR(30)  NOT NULL,
    full_name         VARCHAR(200) NOT NULL,
    street            VARCHAR(200) NOT NULL,
    postal_code       VARCHAR(20)  NOT NULL,
    city              VARCHAR(100) NOT NULL,
    country           VARCHAR(100) NOT NULL,
    placed_at         TIMESTAMPTZ  NOT NULL,
    idempotency_key   UUID         NOT NULL,
    request_hash      VARCHAR(64)  NOT NULL,
    version           BIGINT       NOT NULL,
    CONSTRAINT orders_idempotency_key_uk UNIQUE (idempotency_key)
);

CREATE TABLE order_lines (
    order_id     UUID           NOT NULL REFERENCES orders (id),
    line_no      INTEGER        NOT NULL,
    product_id   UUID           NOT NULL,
    product_name VARCHAR(200)   NOT NULL,
    quantity     INTEGER        NOT NULL,
    unit_price   NUMERIC(12, 2) NOT NULL,
    PRIMARY KEY (order_id, line_no)
);

CREATE TABLE order_rejected_lines (
    order_id           UUID    NOT NULL REFERENCES orders (id),
    line_no            INTEGER NOT NULL,
    product_id         UUID    NOT NULL,
    requested_quantity INTEGER NOT NULL,
    available_quantity INTEGER NOT NULL,
    PRIMARY KEY (order_id, line_no)
);
