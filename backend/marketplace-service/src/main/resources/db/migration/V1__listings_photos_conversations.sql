-- Marketplace: cars and parts for sale or rent, photo galleries, and buyer-seller chat.
-- No payments: buyers and sellers talk here (or by phone / WhatsApp) and meet in person.

CREATE TABLE listings (
    id           BIGSERIAL PRIMARY KEY,
    seller_id    BIGINT        NOT NULL,
    seller_name  VARCHAR(100)  NOT NULL,
    category     VARCHAR(10)   NOT NULL CHECK (category IN ('CAR', 'PART')),
    kind         VARCHAR(10)   NOT NULL CHECK (kind IN ('SALE', 'RENT')),
    rent_period  VARCHAR(10)            CHECK (rent_period IN ('DAY', 'WEEK', 'MONTH')),
    title        VARCHAR(120)  NOT NULL,
    -- Cars
    make         VARCHAR(60),
    model        VARCHAR(60),
    year         INTEGER                CHECK (year BETWEEN 1886 AND 2100),
    mileage_km   INTEGER                CHECK (mileage_km >= 0),
    -- Parts
    part_type    VARCHAR(20)            CHECK (part_type IN
                     ('WHEELS', 'BODY', 'ENGINE', 'GEARBOX', 'INTERIOR', 'ELECTRONICS', 'LIGHTS', 'OTHER')),
    condition    VARCHAR(10)            CHECK (condition IN ('NEW', 'USED')),
    fits_make    VARCHAR(60),
    fits_model   VARCHAR(60),
    -- Common
    price        BIGINT        NOT NULL CHECK (price > 0),
    currency     CHAR(3)       NOT NULL,
    city         VARCHAR(60)   NOT NULL,
    description  VARCHAR(2000),
    phone        VARCHAR(16),
    whatsapp     BOOLEAN       NOT NULL DEFAULT FALSE,
    status       VARCHAR(10)   NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'CLOSED')),
    created_at   TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at   TIMESTAMPTZ   NOT NULL DEFAULT now(),
    closed_at    TIMESTAMPTZ,
    -- Only cars can be rented, and a rental always says per day, week or month.
    CONSTRAINT listings_rent_rules CHECK (
        (kind = 'SALE' AND rent_period IS NULL) OR (kind = 'RENT' AND category = 'CAR' AND rent_period IS NOT NULL)),
    CONSTRAINT listings_car_fields CHECK (
        category <> 'CAR' OR (make IS NOT NULL AND model IS NOT NULL AND year IS NOT NULL)),
    CONSTRAINT listings_part_fields CHECK (
        category <> 'PART' OR (part_type IS NOT NULL AND condition IS NOT NULL)),
    CONSTRAINT listings_whatsapp_needs_phone CHECK (NOT whatsapp OR phone IS NOT NULL)
);

-- Browsing is always "active, newest first", with optional filters; keyset on (created_at, id).
CREATE INDEX idx_listings_browse ON listings (created_at DESC, id DESC) WHERE status = 'ACTIVE';
CREATE INDEX idx_listings_browse_category ON listings (category, kind, created_at DESC, id DESC) WHERE status = 'ACTIVE';
CREATE INDEX idx_listings_make ON listings (lower(make), created_at DESC, id DESC) WHERE status = 'ACTIVE';
CREATE INDEX idx_listings_part_type ON listings (part_type, created_at DESC, id DESC) WHERE status = 'ACTIVE';
CREATE INDEX idx_listings_seller ON listings (seller_id, created_at DESC);

CREATE TABLE listing_photos (
    id            UUID PRIMARY KEY,
    listing_id    BIGINT       NOT NULL REFERENCES listings (id) ON DELETE CASCADE,
    position      INTEGER      NOT NULL CHECK (position BETWEEN 0 AND 7),
    content_type  VARCHAR(20)  NOT NULL,
    size_bytes    INTEGER      NOT NULL,
    object_key    VARCHAR(200) NOT NULL,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    -- Deferred so a reorder can swap positions inside one transaction.
    CONSTRAINT uq_listing_photo_position UNIQUE (listing_id, position) DEFERRABLE INITIALLY DEFERRED
);

CREATE TABLE conversations (
    id                   BIGSERIAL PRIMARY KEY,
    listing_id           BIGINT        NOT NULL REFERENCES listings (id),
    buyer_id             BIGINT        NOT NULL,
    buyer_name           VARCHAR(100)  NOT NULL,
    seller_id            BIGINT        NOT NULL,
    seller_name          VARCHAR(100)  NOT NULL,
    created_at           TIMESTAMPTZ   NOT NULL DEFAULT now(),
    last_message_at      TIMESTAMPTZ   NOT NULL,
    last_message_body    VARCHAR(1000) NOT NULL,
    last_sender_id       BIGINT        NOT NULL,
    buyer_last_read_at   TIMESTAMPTZ,
    seller_last_read_at  TIMESTAMPTZ,
    -- One conversation per buyer per listing.
    CONSTRAINT uq_conversation_listing_buyer UNIQUE (listing_id, buyer_id)
);

CREATE INDEX idx_conversations_buyer ON conversations (buyer_id, last_message_at DESC);
CREATE INDEX idx_conversations_seller ON conversations (seller_id, last_message_at DESC);

CREATE TABLE messages (
    id               BIGSERIAL PRIMARY KEY,
    conversation_id  BIGINT        NOT NULL REFERENCES conversations (id) ON DELETE CASCADE,
    sender_id        BIGINT        NOT NULL,
    body             VARCHAR(1000) NOT NULL,
    created_at       TIMESTAMPTZ   NOT NULL DEFAULT now()
);

CREATE INDEX idx_messages_conversation ON messages (conversation_id, id);
