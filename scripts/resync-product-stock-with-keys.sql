-- Run once on an existing database: stock used to be typed in by hand and may not match
-- the keys actually in stock. From now on only adding/deleting keys changes it.
-- Reserved (pending-checkout) keys are still AVAILABLE, matching quantity - reserved_quantity logic.
UPDATE products p
SET quantity = (
    SELECT COUNT(*) FROM game_keys gk
    WHERE gk.product_id = p.product_id AND gk.status = 'AVAILABLE'
);
