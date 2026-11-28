CREATE TABLE planner.equipment_categories (
    id UUID PRIMARY KEY,
    code VARCHAR(50) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL,
    sort_order INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,

    CONSTRAINT chk_equipment_categories_code_not_blank
        CHECK (LENGTH(TRIM(code)) > 0),
    CONSTRAINT chk_equipment_categories_name_not_blank
        CHECK (LENGTH(TRIM(name)) > 0)
);

CREATE TABLE planner.equipment_products (
    id UUID PRIMARY KEY,
    category_id UUID NOT NULL,
    is_custom BOOLEAN NOT NULL DEFAULT FALSE,
    brand VARCHAR(100) NOT NULL,
    name VARCHAR(150) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,

    CONSTRAINT fk_equipment_products_category
        FOREIGN KEY (category_id)
        REFERENCES planner.equipment_categories(id)
        ON DELETE RESTRICT,

    CONSTRAINT chk_equipment_products_brand_not_blank
        CHECK (LENGTH(TRIM(brand)) > 0),

    CONSTRAINT chk_equipment_products_name_not_blank
        CHECK (LENGTH(TRIM(name)) > 0)
);

CREATE INDEX idx_equipment_products_category_id
    ON planner.equipment_products(category_id);

CREATE INDEX idx_equipment_products_name_lower
    ON planner.equipment_products(LOWER(name));

CREATE TABLE planner.equipment_specifications (
    product_id UUID PRIMARY KEY,
    length_mm INTEGER NOT NULL,
    width_mm INTEGER NOT NULL,
    height_mm INTEGER,
    playing_length_mm INTEGER,
    playing_width_mm INTEGER,

    CONSTRAINT fk_equipment_specifications_product
        FOREIGN KEY (product_id)
        REFERENCES planner.equipment_products(id)
        ON DELETE CASCADE,

    CONSTRAINT chk_equipment_specifications_dimensions
        CHECK (
            length_mm > 0
            AND width_mm > 0
            AND (height_mm IS NULL OR height_mm > 0)
            AND (playing_length_mm IS NULL OR playing_length_mm > 0)
            AND (playing_width_mm IS NULL OR playing_width_mm > 0)
        ),

    CONSTRAINT chk_equipment_specifications_playing_dimensions
        CHECK (
            (playing_length_mm IS NULL OR playing_length_mm <= length_mm)
            AND
            (playing_width_mm IS NULL OR playing_width_mm <= width_mm)
        ),

    CONSTRAINT chk_equipment_specifications_playing_presence
        CHECK (
            (playing_length_mm IS NULL AND playing_width_mm IS NULL)
            OR
            (playing_length_mm IS NOT NULL AND playing_width_mm IS NOT NULL)
        )
);

CREATE TABLE planner.placement_profiles (
    product_id UUID PRIMARY KEY,
    clearance_front_mm INTEGER NOT NULL,
    clearance_back_mm INTEGER NOT NULL,
    clearance_left_mm INTEGER NOT NULL,
    clearance_right_mm INTEGER NOT NULL,

    CONSTRAINT fk_placement_profiles_product
        FOREIGN KEY (product_id)
        REFERENCES planner.equipment_products(id)
        ON DELETE CASCADE,

    CONSTRAINT chk_placement_profiles_clearances
        CHECK (
            clearance_front_mm >= 0
            AND clearance_back_mm >= 0
            AND clearance_left_mm >= 0
            AND clearance_right_mm >= 0
        )
);
