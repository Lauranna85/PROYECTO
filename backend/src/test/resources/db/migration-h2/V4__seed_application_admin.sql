INSERT INTO members (
    first_name,
    last_name,
    email,
    password_hash,
    phone,
    dni,
    birth_date,
    member_type,
    account_status,
    license_number,
    license_expiry_date,
    approved_at,
    created_at,
    updated_at
)
SELECT
    'Application',
    'Admin',
    'admin@clubarchery.es',
    '$2a$10$clzS7kwNHTJ/9xNLL8T6gO2v9ziylnsfgrShAcSbPN6NzptiZ1MF.',
    '+34000000000',
    'ADMIN-SEED',
    DATE '1990-01-01',
    'MONITOR',
    'ACTIVE',
    'LIC-ADMIN-SEED',
    DATE '2099-12-31',
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP
WHERE NOT EXISTS (
    SELECT 1
    FROM members
    WHERE LOWER(email) = 'admin@clubarchery.es'
       OR UPPER(dni) = 'ADMIN-SEED'
);

INSERT INTO member_roles (member_id, role_id)
SELECT member.id, role.id
FROM members member
JOIN roles role ON role.code = 'ROLE_ADMIN'
WHERE LOWER(member.email) = 'admin@clubarchery.es'
  AND NOT EXISTS (
      SELECT 1
      FROM member_roles existing
      WHERE existing.member_id = member.id
        AND existing.role_id = role.id
  );

INSERT INTO member_roles (member_id, role_id)
SELECT member.id, role.id
FROM members member
JOIN roles role ON role.code = 'ROLE_MONITOR'
WHERE LOWER(member.email) = 'admin@clubarchery.es'
  AND NOT EXISTS (
      SELECT 1
      FROM member_roles existing
      WHERE existing.member_id = member.id
        AND existing.role_id = role.id
  );
