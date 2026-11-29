-- Non-destructive TokıBoom branding update.
-- This updates the public/admin app name and contact email only.
-- It does not drop, recreate, or modify the admin table or its existing login row.
UPDATE `frontend`
SET
    `name` = 'TokıBoom',
    `email` = 'umttasc@gmail.com'
WHERE `id` = 1;
