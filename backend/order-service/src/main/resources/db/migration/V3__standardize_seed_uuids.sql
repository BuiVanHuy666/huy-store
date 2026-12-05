-- Chuan hoa UUID cua du lieu seed sang chuan RFC 4122 UUID v4 (version 4, variant 8)
-- va doi user_id tu 'user-1'/'user-2' sang UUID.
-- Bang order_item co FK tro toi orders(id) khong co ON UPDATE CASCADE nen chen ban ghi orders moi truoc,
-- cap nhat order_item tro sang id moi, roi xoa ban ghi orders cu trong cung 1 transaction.

INSERT INTO orders (id, user_id, username, status, total_amount, failure_reason, version, created_at, updated_at)
SELECT replace(id::text, '-0000-0000-0000-', '-0000-4000-8000-')::uuid,
       CASE user_id
           WHEN 'user-1' THEN 'e0000000-0000-4000-8000-000000000001'
           WHEN 'user-2' THEN 'e0000000-0000-4000-8000-000000000002'
           ELSE user_id
       END,
       username,
       status,
       total_amount,
       failure_reason,
       version,
       created_at,
       updated_at
FROM orders
WHERE id::text LIKE 'b0000000-0000-0000-0000-%';

UPDATE order_item
SET id         = CASE
                     WHEN id::text LIKE 'c0000000-0000-0000-0000-%'
                         THEN replace(id::text, '-0000-0000-0000-', '-0000-4000-8000-')::uuid
                     ELSE id
                 END,
    order_id   = CASE
                     WHEN order_id::text LIKE 'b0000000-0000-0000-0000-%'
                         THEN replace(order_id::text, '-0000-0000-0000-', '-0000-4000-8000-')::uuid
                     ELSE order_id
                 END,
    product_id = CASE
                     WHEN product_id::text LIKE 'a0000000-0000-0000-0000-%'
                         THEN replace(product_id::text, '-0000-0000-0000-', '-0000-4000-8000-')::uuid
                     ELSE product_id
                 END
WHERE id::text LIKE 'c0000000-0000-0000-0000-%'
   OR order_id::text LIKE 'b0000000-0000-0000-0000-%'
   OR product_id::text LIKE 'a0000000-0000-0000-0000-%';

DELETE
FROM orders
WHERE id::text LIKE 'b0000000-0000-0000-0000-%';

UPDATE orders
SET user_id = CASE user_id
                  WHEN 'user-1' THEN 'e0000000-0000-4000-8000-000000000001'
                  WHEN 'user-2' THEN 'e0000000-0000-4000-8000-000000000002'
                  ELSE user_id
              END
WHERE user_id IN ('user-1', 'user-2');

UPDATE cart_item
SET id         = CASE
                     WHEN id::text LIKE 'd0000000-0000-0000-0000-%'
                         THEN replace(id::text, '-0000-0000-0000-', '-0000-4000-8000-')::uuid
                     ELSE id
                 END,
    user_id    = CASE user_id
                     WHEN 'user-1' THEN 'e0000000-0000-4000-8000-000000000001'
                     WHEN 'user-2' THEN 'e0000000-0000-4000-8000-000000000002'
                     ELSE user_id
                 END,
    product_id = CASE
                     WHEN product_id::text LIKE 'a0000000-0000-0000-0000-%'
                         THEN replace(product_id::text, '-0000-0000-0000-', '-0000-4000-8000-')::uuid
                     ELSE product_id
                 END
WHERE id::text LIKE 'd0000000-0000-0000-0000-%'
   OR user_id IN ('user-1', 'user-2')
   OR product_id::text LIKE 'a0000000-0000-0000-0000-%';
