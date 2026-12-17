CREATE TABLE roles (
    id uuid PRIMARY KEY,
    code varchar(16) NOT NULL,
    created_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_roles_code UNIQUE (code),
    CONSTRAINT ck_roles_code CHECK (code IN ('USER', 'ADMIN'))
);

-- Shared guard: identities and creation instants do not change on UPDATE.
CREATE FUNCTION preserve_row_identity() RETURNS trigger
LANGUAGE plpgsql AS $$
BEGIN
    IF NEW.id IS DISTINCT FROM OLD.id
        OR NEW.created_at IS DISTINCT FROM OLD.created_at THEN
        RAISE EXCEPTION 'Identity and creation instant are immutable'
            USING ERRCODE = '23514';
    END IF;
    RETURN NEW;
END;
$$;

CREATE TRIGGER roles_preserve_identity
    BEFORE UPDATE ON roles
    FOR EACH ROW EXECUTE FUNCTION preserve_row_identity();

-- Stable UUID v4 identifiers are reference data, not credentials.
INSERT INTO roles (id, code) VALUES
    ('461d6b42-b079-4b4b-9bda-13d18fe39b70', 'USER'),
    ('81ec2f55-a17f-41ce-9a1a-d23ae3925f35', 'ADMIN');
