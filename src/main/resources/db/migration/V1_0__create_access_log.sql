CREATE TABLE access_log (
    id              VARCHAR(255) NOT NULL PRIMARY KEY,
    created         DATETIME(6)  NOT NULL,
    municipality_id VARCHAR(8)   NOT NULL,
    action          VARCHAR(16)  NOT NULL,
    source          VARCHAR(32)  NOT NULL,
    object_type     VARCHAR(32)  NOT NULL,
    object_id       VARCHAR(255) NOT NULL COLLATE utf8mb4_bin,
    party_id        VARCHAR(36)  NULL,
    service_id      VARCHAR(64)  NULL,
    view            VARCHAR(32)  NULL,
    client_id       VARCHAR(255) NOT NULL,
    sent_by         VARCHAR(255) NOT NULL COLLATE utf8mb4_unicode_ci,
    sent_by_type    VARCHAR(64)  NOT NULL,
    reference       VARCHAR(255) NULL COLLATE utf8mb4_bin
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE INDEX idx_access_log_object ON access_log (municipality_id, source, object_type, object_id, created);
CREATE INDEX idx_access_log_reference ON access_log (municipality_id, reference, created);
CREATE INDEX idx_access_log_sent_by ON access_log (municipality_id, sent_by, created);
