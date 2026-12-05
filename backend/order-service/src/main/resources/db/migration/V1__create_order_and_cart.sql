CREATE TABLE orders
(
    id             UUID PRIMARY KEY,
    user_id        VARCHAR(100)   NOT NULL,
    username       VARCHAR(100)   NOT NULL,
    status         VARCHAR(30)    NOT NULL,
    total_amount   NUMERIC(15, 0) NOT NULL CHECK (total_amount >= 0), -- VND, khong co phan le
    failure_reason VARCHAR(500),
    version        BIGINT         NOT NULL DEFAULT 0,
    created_at     TIMESTAMPTZ    NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ    NOT NULL DEFAULT now()
);

CREATE INDEX idx_orders_user_created ON orders (user_id, created_at DESC);

CREATE TABLE order_item
(
    id           UUID PRIMARY KEY,
    order_id     UUID           NOT NULL REFERENCES orders (id) ON DELETE CASCADE,
    product_id   UUID           NOT NULL,
    product_name VARCHAR(200)   NOT NULL, -- snapshot ten/gia tai thoi diem dat hang
    unit_price   NUMERIC(15, 0) NOT NULL CHECK (unit_price >= 0),
    quantity     INT            NOT NULL CHECK (quantity > 0)
);

CREATE INDEX idx_order_item_order ON order_item (order_id);

CREATE TABLE cart_item
(
    id         UUID PRIMARY KEY,
    user_id    VARCHAR(100) NOT NULL,
    product_id UUID         NOT NULL,
    quantity   INT          NOT NULL CHECK (quantity > 0),
    added_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT uq_cart_item_user_product UNIQUE (user_id, product_id)
);
