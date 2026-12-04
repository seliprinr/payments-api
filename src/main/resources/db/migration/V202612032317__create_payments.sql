CREATE TABLE payments (
                          id               UUID PRIMARY KEY,
                          description      VARCHAR(128)  NOT NULL,
                          amount           NUMERIC(12,2) NOT NULL CHECK (amount > 0),
                          currency         VARCHAR(3)    NOT NULL DEFAULT 'BRL',
                          customer_name    VARCHAR(120)  NOT NULL,
                          customer_email   VARCHAR(160)  NOT NULL,
                          customer_document VARCHAR(14)  NOT NULL,
                          status           VARCHAR(20)   NOT NULL,
                          gateway_trade_no VARCHAR(64),
                          qr_code          TEXT,
                          pay_url          TEXT,
                          expires_at       TIMESTAMPTZ,
                          failure_reason   VARCHAR(255),
                          created_at       TIMESTAMPTZ   NOT NULL,
                          updated_at       TIMESTAMPTZ   NOT NULL,
                          CONSTRAINT uk_payments_gateway_trade_no UNIQUE (gateway_trade_no)
);

CREATE INDEX idx_payments_status ON payments (status);
CREATE INDEX idx_payments_created_at ON payments (created_at);