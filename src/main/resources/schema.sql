-- Database schema for URL shortener
-- PostgreSQL

-- Create url_mappings table
CREATE TABLE IF NOT EXISTS url_mappings (
    id BIGSERIAL PRIMARY KEY,
    short_code VARCHAR(7) UNIQUE NOT NULL,
    original_url TEXT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    expires_at TIMESTAMP,
    click_count BIGINT NOT NULL DEFAULT 0,
    is_active BOOLEAN NOT NULL DEFAULT TRUE
);

-- Create indexes for performance
CREATE INDEX IF NOT EXISTS idx_short_code ON url_mappings(short_code);
CREATE INDEX IF NOT EXISTS idx_created_at_active ON url_mappings(created_at, is_active);
CREATE INDEX IF NOT EXISTS idx_expires_at ON url_mappings(expires_at);

-- Add comments
COMMENT ON TABLE url_mappings IS 'Stores URL shortening mappings';
COMMENT ON COLUMN url_mappings.short_code IS 'Base62 encoded short code';
COMMENT ON COLUMN url_mappings.original_url IS 'Original long URL';
COMMENT ON COLUMN url_mappings.expires_at IS 'Optional expiration timestamp';
COMMENT ON COLUMN url_mappings.click_count IS 'Number of times URL has been accessed';
COMMENT ON COLUMN url_mappings.is_active IS 'Soft delete flag';
