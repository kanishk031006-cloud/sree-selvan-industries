-- V11: Phase 2 CRM Customer Notes & Verification Challenges (for Guest Record Linking)

CREATE TABLE customer_notes (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    customer_id UUID NOT NULL REFERENCES customers(id) ON DELETE CASCADE,
    note_type   VARCHAR(30) NOT NULL DEFAULT 'NOTE' CHECK (note_type IN ('NOTE', 'CALL', 'MEETING', 'EMAIL', 'WHATSAPP')),
    subject     VARCHAR(180),
    content     TEXT NOT NULL,
    created_by  UUID REFERENCES users(id) ON DELETE SET NULL,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE verification_challenges (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id      UUID REFERENCES users(id) ON DELETE CASCADE,
    target_phone VARCHAR(20) NOT NULL,
    purpose      VARCHAR(40) NOT NULL CHECK (purpose IN ('GUEST_LINK', 'PHONE_VERIFY', 'ORDER_TRACKING')),
    code_hash    VARCHAR(255) NOT NULL,
    expires_at   TIMESTAMPTZ NOT NULL,
    verified_at  TIMESTAMPTZ,
    attempts     INTEGER NOT NULL DEFAULT 0 CHECK (attempts >= 0),
    created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_customer_notes_customer ON customer_notes (customer_id, created_at DESC);
CREATE INDEX idx_verification_challenges_phone ON verification_challenges (target_phone, purpose, created_at DESC);
