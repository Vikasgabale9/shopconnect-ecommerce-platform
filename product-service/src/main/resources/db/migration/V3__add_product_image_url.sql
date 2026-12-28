-- V3: Add image URL support to products

ALTER TABLE products
ADD COLUMN image_url VARCHAR(2048);

-- Existing products will have NULL image URLs.
-- Image URLs can be added later through product creation or updates.