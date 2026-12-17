CREATE TABLE accounts (
    id uuid PRIMARY KEY,
    role_id uuid NOT NULL,
    email varchar(254) COLLATE "C" NOT NULL,
    password_hash text NOT NULL,
    display_name varchar(100) NOT NULL,
    status varchar(16) NOT NULL DEFAULT 'ACTIVE',
    quota_bytes bigint NOT NULL DEFAULT 5000000000,
    used_bytes bigint NOT NULL DEFAULT 0,
    reserved_bytes bigint NOT NULL DEFAULT 0,
    created_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_accounts_role FOREIGN KEY (role_id)
        REFERENCES roles (id) ON DELETE RESTRICT ON UPDATE NO ACTION,
    CONSTRAINT uq_accounts_email UNIQUE (email),
    -- D05: canonical printable ASCII, lowercase, without boundary whitespace.
    -- Mailbox syntax is validated in Java; dots and +tags remain significant.
    CONSTRAINT ck_accounts_email CHECK (email ~ '^[!-~]+$' AND email = lower(email)),
    CONSTRAINT ck_accounts_password_hash CHECK (length(password_hash) > 0),
    CONSTRAINT ck_accounts_display_name CHECK (char_length(display_name) BETWEEN 1 AND 100),
    CONSTRAINT ck_accounts_status CHECK (status IN ('ACTIVE', 'SUSPENDED', 'DELETING')),
    CONSTRAINT ck_accounts_quota CHECK (
        quota_bytes >= 0 AND used_bytes >= 0 AND reserved_bytes >= 0
        AND used_bytes <= quota_bytes AND reserved_bytes <= quota_bytes - used_bytes
    ),
    CONSTRAINT ck_accounts_timestamps CHECK (updated_at >= created_at)
);

CREATE INDEX ix_accounts_role_id ON accounts (role_id);

CREATE TRIGGER accounts_preserve_identity
    BEFORE UPDATE ON accounts
    FOR EACH ROW EXECUTE FUNCTION preserve_row_identity();

CREATE FUNCTION touch_account_updated_at() RETURNS trigger
LANGUAGE plpgsql AS $$
BEGIN
    NEW.updated_at := clock_timestamp();
    RETURN NEW;
END;
$$;

CREATE TRIGGER accounts_touch_updated_at
    BEFORE UPDATE ON accounts
    FOR EACH ROW EXECUTE FUNCTION touch_account_updated_at();
