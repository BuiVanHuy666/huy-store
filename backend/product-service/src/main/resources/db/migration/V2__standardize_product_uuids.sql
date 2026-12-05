-- Chuan hoa UUID cua du lieu seed sang chuan RFC 4122 UUID v4 (version 4, variant 8).
UPDATE product
SET id = replace(id::text, '-0000-0000-0000-', '-0000-4000-8000-')::uuid
WHERE id::text LIKE 'a0000000-0000-0000-0000-%';
