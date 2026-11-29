CREATE TABLE IF NOT EXISTS accounts (
    id VARCHAR PRIMARY KEY,
    email VARCHAR NOT NULL UNIQUE,
    credential VARCHAR NOT NULL,
    administrator BOOLEAN NOT NULL
);

CREATE TABLE IF NOT EXISTS hikers (
    id VARCHAR PRIMARY KEY REFERENCES accounts(id),
    email VARCHAR NOT NULL,
    birth_date DATE NOT NULL,
    first_name VARCHAR NOT NULL,
    last_name VARCHAR NOT NULL,
    phone VARCHAR NOT NULL,
    street VARCHAR NOT NULL,
    city VARCHAR NOT NULL,
    province VARCHAR NOT NULL,
    postal_code VARCHAR NOT NULL,
    country VARCHAR NOT NULL,
    emergency_name VARCHAR NOT NULL,
    emergency_phone VARCHAR NOT NULL,
    skill VARCHAR NOT NULL,
    waiver_at TIMESTAMP WITH TIME ZONE NOT NULL,
    guardian VARCHAR,
    membership VARCHAR NOT NULL,
    certificate_number VARCHAR,
    issued_on DATE,
    expires_on DATE,
    maximum_difficulty VARCHAR
);

CREATE TABLE IF NOT EXISTS invitation_codes (
    code VARCHAR PRIMARY KEY
);

CREATE TABLE IF NOT EXISTS trails (
    id VARCHAR PRIMARY KEY,
    name VARCHAR NOT NULL,
    path_type INTEGER,
    surface VARCHAR,
    parking VARCHAR,
    season VARCHAR NOT NULL,
    difficulty VARCHAR NOT NULL,
    sector VARCHAR,
    portfolio VARCHAR,
    winter_walking BOOLEAN NOT NULL,
    latitude DOUBLE PRECISION NOT NULL,
    longitude DOUBLE PRECISION NOT NULL
);

CREATE TABLE IF NOT EXISTS hikes (
    id VARCHAR PRIMARY KEY,
    organizer_id VARCHAR NOT NULL REFERENCES hikers(id),
    title VARCHAR NOT NULL,
    description VARCHAR NOT NULL,
    start_at TIMESTAMP WITH TIME ZONE NOT NULL,
    expected_minutes BIGINT NOT NULL CHECK (expected_minutes > 0),
    deadline TIMESTAMP WITH TIME ZONE NOT NULL,
    capacity INTEGER NOT NULL CHECK (capacity > 0),
    trail_id VARCHAR NOT NULL,
    trail_name VARCHAR NOT NULL,
    difficulty VARCHAR NOT NULL,
    meeting_point VARCHAR NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX IF NOT EXISTS hikes_by_trail ON hikes(trail_id);

CREATE TABLE IF NOT EXISTS hike_history (
    hike_id VARCHAR NOT NULL REFERENCES hikes(id),
    step INTEGER NOT NULL,
    status VARCHAR NOT NULL,
    occurred_at TIMESTAMP WITH TIME ZONE NOT NULL,
    actor_id VARCHAR NOT NULL,
    reason VARCHAR,
    PRIMARY KEY (hike_id, step)
);

CREATE TABLE IF NOT EXISTS registrations (
    id VARCHAR PRIMARY KEY,
    created_order BIGINT GENERATED ALWAYS AS IDENTITY UNIQUE,
    hike_id VARCHAR NOT NULL REFERENCES hikes(id),
    hiker_id VARCHAR NOT NULL REFERENCES hikers(id),
    status VARCHAR NOT NULL,
    registered_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX IF NOT EXISTS registrations_by_hike ON registrations(hike_id, created_order);
CREATE INDEX IF NOT EXISTS registrations_by_hiker ON registrations(hiker_id, created_order);

CREATE TABLE IF NOT EXISTS notifications (
    id VARCHAR PRIMARY KEY,
    kind VARCHAR NOT NULL,
    hike_id VARCHAR NOT NULL REFERENCES hikes(id),
    hiker_id VARCHAR NOT NULL REFERENCES hikers(id),
    registration_key VARCHAR NOT NULL,
    recipient VARCHAR NOT NULL,
    subject VARCHAR NOT NULL,
    body VARCHAR NOT NULL,
    status VARCHAR NOT NULL,
    UNIQUE (kind, hike_id, hiker_id, registration_key)
);
