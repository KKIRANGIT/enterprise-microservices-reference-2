CREATE TABLE IF NOT EXISTS user_accounts (
    id BIGSERIAL PRIMARY KEY,
    email VARCHAR(120) NOT NULL UNIQUE,
    full_name VARCHAR(120) NOT NULL,
    password_hash VARCHAR(200) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS user_account_roles (
    user_account_id BIGINT NOT NULL REFERENCES user_accounts(id) ON DELETE CASCADE,
    role_name VARCHAR(30) NOT NULL
);

INSERT INTO user_accounts (email, full_name, password_hash)
VALUES ('admin@interview.dev', 'Interview Admin', '$2a$10$6JSF8b1M7F3QWQZBN0GJcO92yjlBw7TaFF9e3DWA6trSUsctNkYhe')
ON CONFLICT (email) DO NOTHING;

INSERT INTO user_account_roles (user_account_id, role_name)
SELECT id, 'ADMIN'
FROM user_accounts
WHERE email = 'admin@interview.dev'
  AND NOT EXISTS (
    SELECT 1 FROM user_account_roles r WHERE r.user_account_id = user_accounts.id AND role_name = 'ADMIN'
  );
