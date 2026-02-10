-- =============================================
-- Warehouse & Quality Management System
-- Hệ thống quản lý kho hàng và chất lượng hàng hóa
-- 倉庫・品質管理システム
--
-- Target: PostgreSQL 15+
-- =============================================

-- Clean up (drop in reverse dependency order)
DROP TABLE IF EXISTS stock_transactions CASCADE;
DROP TABLE IF EXISTS warehouses CASCADE;
DROP TABLE IF EXISTS batches CASCADE;
DROP TABLE IF EXISTS products CASCADE;
DROP TYPE IF EXISTS transaction_type CASCADE;

-- =============================================
-- Custom ENUM type
-- =============================================
CREATE TYPE transaction_type AS ENUM ('IMPORT', 'EXPORT', 'DISPOSE');

-- =============================================
-- 1. products (商品マスタ)
--    Danh sách sản phẩm
-- =============================================
CREATE TABLE products (
    id                    BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name                  VARCHAR(255)  NOT NULL,
    description           VARCHAR(500),                                       -- Mô tả sản phẩm / 商品の詳細情報
    expiry_warning_days   INT           NOT NULL DEFAULT 7,                   -- Số ngày cảnh báo trước hạn / 期限警告日数
    min_quantity_threshold INT          NOT NULL DEFAULT 10,                  -- Ngưỡng tối thiểu để cảnh báo / 最低在庫閾値
    created_at            TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,   -- Ngày tạo / 作成日時
    updated_at            TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP    -- Ngày cập nhật / 更新日時
);

COMMENT ON TABLE  products IS 'Danh sách sản phẩm / 商品マスタ';
COMMENT ON COLUMN products.expiry_warning_days   IS 'Số ngày cảnh báo trước hạn / 期限警告日数';
COMMENT ON COLUMN products.min_quantity_threshold IS 'Ngưỡng tối thiểu để cảnh báo / 最低在庫閾値';

-- =============================================
-- 2. batches (ロット / Lô sản xuất)
--    Mã lô sản xuất theo sản phẩm
-- =============================================
CREATE TABLE batches (
    id          BIGINT  GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    product_id  BIGINT  NOT NULL REFERENCES products(id) ON DELETE CASCADE,   -- Mã hàng hóa / 商品ID
    expiry_date DATE,                                                         -- Ngày hết hạn sử dụng / 賞味期限
    created_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_batches_product_id  ON batches(product_id);
CREATE INDEX idx_batches_expiry_date ON batches(expiry_date);

COMMENT ON TABLE batches IS 'Lô sản xuất / 製造ロット';

-- =============================================
-- 3. warehouses (倉庫在庫)
--    Tồn kho theo lô sản xuất
-- =============================================
CREATE TABLE warehouses (
    id              BIGINT  GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    product_id      BIGINT  NOT NULL REFERENCES products(id) ON DELETE CASCADE,  -- Mã hàng hóa / 商品ID
    batch_id        BIGINT  NOT NULL REFERENCES batches(id)  ON DELETE CASCADE,  -- Mã lô sản xuất / ロットID
    quantity        INT     NOT NULL DEFAULT 0,                                  -- Số lượng tồn kho / 在庫数量
    created_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    -- Ensure no duplicate product+batch combos
    CONSTRAINT uq_warehouse_product_batch UNIQUE (product_id, batch_id),
    -- Quantity must not be negative
    CONSTRAINT chk_warehouse_quantity CHECK (quantity >= 0)
);

CREATE INDEX idx_warehouses_product_id ON warehouses(product_id);
CREATE INDEX idx_warehouses_batch_id   ON warehouses(batch_id);

COMMENT ON TABLE  warehouses IS 'Tồn kho theo lô / 倉庫在庫';
COMMENT ON COLUMN warehouses.quantity IS 'Số lượng tồn kho / 在庫数量';

-- =============================================
-- 4. stock_transactions (在庫取引履歴)
--    Lịch sử nhập/xuất/loại bỏ kho
-- =============================================
CREATE TABLE stock_transactions (
    id                BIGINT           GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    batch_id          BIGINT           NOT NULL REFERENCES batches(id),          -- Mã lô sản xuất / ロットID
    product_id        BIGINT           NOT NULL REFERENCES products(id),         -- Mã sản phẩm / 商品ID
    transaction_type  transaction_type NOT NULL,                                 -- IMPORT / EXPORT / DISPOSE / 取引種別
    quantity          INT              NOT NULL,                                 -- Số lượng thao tác / 数量
    note              VARCHAR(500),                                              -- Ghi chú / 備考
    created_at        TIMESTAMP        NOT NULL DEFAULT CURRENT_TIMESTAMP,       -- Thời gian thao tác / 取引日時

    CONSTRAINT chk_txn_quantity CHECK (quantity > 0)
);

CREATE INDEX idx_stock_txn_product_id ON stock_transactions(product_id);
CREATE INDEX idx_stock_txn_batch_id   ON stock_transactions(batch_id);
CREATE INDEX idx_stock_txn_type       ON stock_transactions(transaction_type);
CREATE INDEX idx_stock_txn_created    ON stock_transactions(created_at);

COMMENT ON TABLE stock_transactions IS 'Lịch sử giao dịch kho / 在庫取引履歴';

-- =============================================
-- Auto-update updated_at trigger
-- PostgreSQL doesn't have MySQL's ON UPDATE CURRENT_TIMESTAMP,
-- so we use a trigger instead.
-- =============================================
CREATE OR REPLACE FUNCTION update_updated_at_column()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = CURRENT_TIMESTAMP;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_products_updated_at
    BEFORE UPDATE ON products
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

CREATE TRIGGER trg_batches_updated_at
    BEFORE UPDATE ON batches
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

CREATE TRIGGER trg_warehouses_updated_at
    BEFORE UPDATE ON warehouses
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

-- =============================================
-- View: remaining_days (remaining_date from spec)
-- Instead of storing remaining_date as a column,
-- we compute it dynamically via a view.
-- =============================================
CREATE OR REPLACE VIEW v_warehouse_overview AS
SELECT
    w.id              AS warehouse_id,
    p.id              AS product_id,
    p.name            AS product_name,
    b.id              AS batch_id,
    b.expiry_date,
    w.quantity,
    -- remaining_date: batches.expiry_date - CURRENT_DATE
    CASE
        WHEN b.expiry_date IS NOT NULL
        THEN (b.expiry_date - CURRENT_DATE)
        ELSE NULL
    END               AS remaining_days,
    -- Flag items near expiry
    CASE
        WHEN b.expiry_date IS NOT NULL
         AND (b.expiry_date - CURRENT_DATE) <= p.expiry_warning_days
         AND (b.expiry_date - CURRENT_DATE) > 0
        THEN TRUE ELSE FALSE
    END               AS is_near_expiry,
    -- Flag expired items
    CASE
        WHEN b.expiry_date IS NOT NULL
         AND b.expiry_date < CURRENT_DATE
        THEN TRUE ELSE FALSE
    END               AS is_expired,
    w.updated_at
FROM warehouses w
JOIN products p ON p.id = w.product_id
JOIN batches  b ON b.id = w.batch_id;

COMMENT ON VIEW v_warehouse_overview IS 'Tổng quan tồn kho với ngày còn lại / 在庫概要（残日数付き）';