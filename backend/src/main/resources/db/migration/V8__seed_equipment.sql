-- Seed Categories
INSERT INTO planner.equipment_categories (id, code, name, sort_order, created_at, updated_at, version)
VALUES
    ('11111111-0000-0000-0000-000000000001', 'AMERICAN_POOL', 'American Pool', 1, now(), now(), 0),
    ('11111111-0000-0000-0000-000000000002', 'CAROM', 'French Billiard / Carom', 2, now(), now(), 0),
    ('11111111-0000-0000-0000-000000000003', 'ENGLISH_POOL', 'English Pool', 3, now(), now(), 0),
    ('11111111-0000-0000-0000-000000000004', 'SNOOKER', 'Snooker', 4, now(), now(), 0),
    ('11111111-0000-0000-0000-000000000005', 'BABYFOOT', 'Babyfoot', 5, now(), now(), 0);

-- Seed Reference Products (is_custom = FALSE)
INSERT INTO planner.equipment_products (
    id, category_id, is_custom, brand, name, created_at, updated_at, version
)
VALUES
    -- 1. Pool table 7 ft (231 x 132) (American Pool) - Basis: retailer listing
    (
        '22222222-0000-0000-0000-000000000001',
        '11111111-0000-0000-0000-000000000001',
        FALSE,
        'Generic',
        'Pool table 7 ft (231 x 132)',
        now(),
        now(),
        0
    ),
    -- 2. Convertible pool table (214 x 120) (American Pool) - Basis: retailer listing
    (
        '22222222-0000-0000-0000-000000000002',
        '11111111-0000-0000-0000-000000000001',
        FALSE,
        'Generic',
        'Convertible pool table (214 x 120)',
        now(),
        now(),
        0
    ),
    -- 3. Pool table 9 ft (285 x 157) (American Pool) - Basis: outer from retailer, playing = standard 9 ft
    (
        '22222222-0000-0000-0000-000000000003',
        '11111111-0000-0000-0000-000000000001',
        FALSE,
        'Generic',
        'Pool table 9 ft (285 x 157)',
        now(),
        now(),
        0
    ),
    -- 4. Apollo (English Pool) - Basis: manufacturer sheet; 1450 mm clearances assumed (front/back = short ends, left/right = long sides)
    (
        '22222222-0000-0000-0000-000000000004',
        '11111111-0000-0000-0000-000000000003',
        FALSE,
        'Rasson',
        'Apollo',
        now(),
        now(),
        0
    ),
    -- 5. Ironman (English Pool) - Basis: manufacturer sheet; 1450 mm clearances assumed (front/back = short ends, left/right = long sides)
    (
        '22222222-0000-0000-0000-000000000005',
        '11111111-0000-0000-0000-000000000003',
        FALSE,
        'Rasson',
        'Ironman',
        now(),
        now(),
        0
    ),
    -- 6. Foosball table 150 x 110 (Babyfoot) - Basis: retailer listing; clearance assumed
    (
        '22222222-0000-0000-0000-000000000006',
        '11111111-0000-0000-0000-000000000005',
        FALSE,
        'Generic',
        'Foosball table 150 x 110',
        now(),
        now(),
        0
    ),
    -- 7. Bonzini B90 (Babyfoot) - Basis: retailer listing; clearance assumed
    (
        '22222222-0000-0000-0000-000000000007',
        '11111111-0000-0000-0000-000000000005',
        FALSE,
        'Bonzini',
        'B90',
        now(),
        now(),
        0
    );

-- Seed Specifications (1-to-1 with products)
INSERT INTO planner.equipment_specifications (
    product_id, length_mm, width_mm, height_mm, playing_length_mm, playing_width_mm
)
VALUES
    -- 1. Pool table 7 ft: outer 2310x1320xNULL, playing 1980x990 (Basis: retailer listing)
    ('22222222-0000-0000-0000-000000000001', 2310, 1320, NULL, 1980, 990),
    -- 2. Convertible pool table: outer 2140x1200x860, playing 1900x990 (Basis: retailer listing)
    ('22222222-0000-0000-0000-000000000002', 2140, 1200, 860, 1900, 990),
    -- 3. Pool table 9 ft: outer 2850x1570xNULL, playing 2540x1270 (Basis: outer from retailer, playing = standard 9 ft)
    ('22222222-0000-0000-0000-000000000003', 2850, 1570, NULL, 2540, 1270),
    -- 4. Apollo: outer 2120x1205x830, playing 1830x915 (Basis: manufacturer sheet; clearance assumed)
    ('22222222-0000-0000-0000-000000000004', 2120, 1205, 830, 1830, 915),
    -- 5. Ironman: outer 2120x1205x830, playing 1830x915 (Basis: manufacturer sheet; clearance assumed)
    ('22222222-0000-0000-0000-000000000005', 2120, 1205, 830, 1830, 915),
    -- 6. Foosball table 150 x 110: outer 1500x1100x905, playing NULLxNULL (Basis: retailer listing; clearance assumed)
    ('22222222-0000-0000-0000-000000000006', 1500, 1100, 905, NULL, NULL),
    -- 7. Bonzini B90: outer 1500x1000x950, playing NULLxNULL (Basis: retailer listing; clearance assumed)
    ('22222222-0000-0000-0000-000000000007', 1500, 1000, 950, NULL, NULL);

-- Seed Placement Profiles (1-to-1 with products)
INSERT INTO planner.placement_profiles (
    product_id, clearance_front_mm, clearance_back_mm, clearance_left_mm, clearance_right_mm
)
VALUES
    -- 1. Pool table 7 ft: 1500, 1500 (Basis: retailer listing)
    ('22222222-0000-0000-0000-000000000001', 1500, 1500, 1500, 1500),
    -- 2. Convertible pool table: 1500, 1500 (Basis: retailer listing)
    ('22222222-0000-0000-0000-000000000002', 1500, 1500, 1500, 1500),
    -- 3. Pool table 9 ft: 1500, 1500 (Basis: outer from retailer, playing = standard 9 ft)
    ('22222222-0000-0000-0000-000000000003', 1500, 1500, 1500, 1500),
    -- 4. Apollo: 1450 mm all around (clearances explicitly documented as assumptions, with front/back representing short ends and left/right representing long sides; manufacturer sheet for dimensions)
    ('22222222-0000-0000-0000-000000000004', 1450, 1450, 1450, 1450),
    -- 5. Ironman: 1450 mm all around (clearances explicitly documented as assumptions, with front/back representing short ends and left/right representing long sides; manufacturer sheet for dimensions)
    ('22222222-0000-0000-0000-000000000005', 1450, 1450, 1450, 1450),
    -- 6. Foosball table 150 x 110: 500, 800 (Basis: retailer listing; clearance assumed)
    ('22222222-0000-0000-0000-000000000006', 500, 500, 800, 800),
    -- 7. Bonzini B90: 500, 800 (Basis: retailer listing; clearance assumed)
    ('22222222-0000-0000-0000-000000000007', 500, 500, 800, 800);
