ALTER TABLE members
    ALTER COLUMN phone VARCHAR(32) NOT NULL;

ALTER TABLE members
    ALTER COLUMN birth_date DATE NOT NULL;

ALTER TABLE members
    ALTER COLUMN license_number VARCHAR(64) NOT NULL;

ALTER TABLE members
    ALTER COLUMN license_expiry_date DATE NOT NULL;
