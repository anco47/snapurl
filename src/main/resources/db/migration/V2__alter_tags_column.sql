-- Migration V2: Change tags column from TEXT[] to VARCHAR
-- Drop GIN index first (doesn't work with VARCHAR)
DROP INDEX IF EXISTS idx_tags;

-- Change column type
ALTER TABLE url_mappings ALTER COLUMN tags TYPE VARCHAR(1000);
