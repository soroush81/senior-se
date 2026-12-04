-- Baseline: extensions used by later modules.
-- citext: case-insensitive emails (identity). pg_trgm: fuzzy search for Persian text (knowledge base).
CREATE EXTENSION IF NOT EXISTS citext;
CREATE EXTENSION IF NOT EXISTS pg_trgm;
