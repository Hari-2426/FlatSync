-- ============================================================================
-- FlatSync Flyway V12: Feature 8 — Real-Time Messaging
-- Supports FLATMATE direct chats (accepted connections) and PROPERTY_ENQUIRY
-- conversations (independent per listing + canonical user pair).
-- ============================================================================

CREATE TABLE conversations (
    id                    UUID PRIMARY KEY,
    conversation_type     VARCHAR(24) NOT NULL,
    user_low_id           UUID NOT NULL,
    user_high_id          UUID NOT NULL,
    listing_id            UUID,
    enquiry_initiator_id  UUID,
    enquiry_status        VARCHAR(20),
    last_message_id       UUID,
    last_message_at       TIMESTAMPTZ,
    next_message_sequence BIGINT NOT NULL DEFAULT 1,
    version               BIGINT NOT NULL DEFAULT 0,
    created_at            TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at            TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_conv_user_low FOREIGN KEY (user_low_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_conv_user_high FOREIGN KEY (user_high_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_conv_listing FOREIGN KEY (listing_id) REFERENCES flat_listings (id) ON DELETE SET NULL,
    CONSTRAINT fk_conv_enquiry_initiator FOREIGN KEY (enquiry_initiator_id) REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT chk_conv_type CHECK (conversation_type IN ('FLATMATE', 'PROPERTY_ENQUIRY')),
    CONSTRAINT chk_conv_canonical_order CHECK (user_low_id < user_high_id),
    CONSTRAINT chk_conv_next_seq CHECK (next_message_sequence >= 1),
    CONSTRAINT chk_conv_enquiry_status CHECK (
        enquiry_status IS NULL OR enquiry_status IN ('PENDING', 'ACCEPTED', 'DECLINED', 'CLOSED')
    )
);

-- Exactly one FLATMATE conversation per canonical user pair
CREATE UNIQUE INDEX uq_conv_flatmate_pair
    ON conversations (user_low_id, user_high_id)
    WHERE conversation_type = 'FLATMATE';

-- Exactly one PROPERTY_ENQUIRY conversation per listing + canonical user pair
CREATE UNIQUE INDEX uq_conv_property_enquiry_pair
    ON conversations (listing_id, user_low_id, user_high_id)
    WHERE conversation_type = 'PROPERTY_ENQUIRY' AND listing_id IS NOT NULL;

CREATE INDEX idx_conv_last_message_at
    ON conversations (last_message_at DESC NULLS LAST, updated_at DESC);

CREATE INDEX idx_conv_listing_id
    ON conversations (listing_id)
    WHERE listing_id IS NOT NULL;

CREATE TABLE conversation_participants (
    id                              UUID PRIMARY KEY,
    conversation_id                 UUID NOT NULL,
    user_id                         UUID NOT NULL,
    joined_at                       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    last_read_message_sequence      BIGINT NOT NULL DEFAULT 0,
    last_delivered_message_sequence BIGINT NOT NULL DEFAULT 0,
    created_at                      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at                      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_conv_part_pair UNIQUE (conversation_id, user_id),
    CONSTRAINT fk_conv_part_conv FOREIGN KEY (conversation_id) REFERENCES conversations (id) ON DELETE CASCADE,
    CONSTRAINT fk_conv_part_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT chk_conv_part_read_seq CHECK (last_read_message_sequence >= 0),
    CONSTRAINT chk_conv_part_deliv_seq CHECK (last_delivered_message_sequence >= 0)
);

CREATE INDEX idx_conv_part_user_conv
    ON conversation_participants (user_id, conversation_id);

CREATE TABLE messages (
    id                UUID PRIMARY KEY,
    conversation_id   UUID NOT NULL,
    sender_id         UUID NOT NULL,
    client_message_id UUID NOT NULL,
    message_sequence  BIGINT NOT NULL,
    message_type      VARCHAR(20) NOT NULL DEFAULT 'TEXT',
    content           TEXT NOT NULL,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_msg_conv_seq UNIQUE (conversation_id, message_sequence),
    CONSTRAINT uq_msg_sender_client UNIQUE (sender_id, client_message_id),
    CONSTRAINT fk_msg_conv FOREIGN KEY (conversation_id) REFERENCES conversations (id) ON DELETE CASCADE,
    CONSTRAINT fk_msg_sender FOREIGN KEY (sender_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT chk_msg_type CHECK (message_type IN ('TEXT', 'SYSTEM')),
    CONSTRAINT chk_msg_seq_pos CHECK (message_sequence >= 1),
    CONSTRAINT chk_msg_content_len CHECK (char_length(content) >= 1 AND char_length(content) <= 4000)
);

CREATE INDEX idx_msg_conv_seq_desc
    ON messages (conversation_id, message_sequence DESC);

CREATE INDEX idx_msg_conv_sender_seq
    ON messages (conversation_id, sender_id, message_sequence);
