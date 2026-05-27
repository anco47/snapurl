-- =====================================================
-- Migration V1: Create url_mappings table
-- Purpose: Store short code to long URL mappings
-- =====================================================

CREATE TABLE url_mappings (
    -- Primary Key (auto-incrementing)
    id BIGSERIAL PRIMARY KEY,

    -- Short code (e.g., "4c92") - UNIQUE
    short_code VARCHAR(10) NOT NULL UNIQUE,

    -- Original long URL
    long_url TEXT NOT NULL,

    -- User ID (for authenticated users, NULL for anonymous)
    user_id BIGINT,

    -- Custom alias (if user provided one, NULL otherwise)
    custom_alias VARCHAR(50) UNIQUE,

    -- Is this URL active?
    is_active BOOLEAN DEFAULT TRUE NOT NULL,

    -- Expiration timestamp (NULL = never expires)
    expires_at TIMESTAMP,

    -- Timestamps
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,

    -- Click counter (updated periodically from Redis)
    click_count BIGINT DEFAULT 0 NOT NULL,

    -- Tags for organization (PostgreSQL array)
    tags TEXT[],

    -- Constraints
    CONSTRAINT chk_short_code_length
        CHECK (LENGTH(short_code) >= 4 AND LENGTH(short_code) <= 10),
    CONSTRAINT chk_url_format
        CHECK (long_url ~* '^https?://.+')
);

-- =====================================================
-- Indexes for Performance
-- =====================================================

-- Primary lookup index (most important!)
-- This is used for EVERY redirect request
CREATE INDEX idx_short_code ON url_mappings(short_code);

-- User lookup (for listing user's URLs)
CREATE INDEX idx_user_id ON url_mappings(user_id) WHERE user_id IS NOT NULL;

-- Custom alias lookup
CREATE INDEX idx_custom_alias ON url_mappings(custom_alias) WHERE custom_alias IS NOT NULL;

-- Time-based queries
CREATE INDEX idx_created_at ON url_mappings(created_at);

-- Expiration cleanup job
CREATE INDEX idx_expires_at ON url_mappings(expires_at) WHERE expires_at IS NOT NULL;

-- Tag search (GIN index for array operations)
CREATE INDEX idx_tags ON url_mappings USING GIN(tags);

-- =====================================================
-- Comments for Documentation
-- =====================================================
COMMENT ON TABLE url_mappings IS 'Stores short code to long URL mappings';
COMMENT ON COLUMN url_mappings.short_code IS 'Base62-encoded short code (4-10 chars)';
COMMENT ON COLUMN url_mappings.long_url IS 'Original long URL to redirect to';
COMMENT ON COLUMN url_mappings.click_count IS 'Total clicks (synced from Redis periodically)';
COMMENT ON COLUMN url_mappings.is_active IS 'Soft delete flag - if false, URL is deactivated';
