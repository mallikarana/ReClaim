-- =====================================================================
--  ReClaim - Phase III migration (MariaDB 10.4+)
--
--  Adds: campus location detail, incident time range, partial Found
--  reports, finder handover declaration, administrator custody
--  verification, private ownership details, claims, account
--  activation and an audit log.
--
--  Safe to run again: it only ADDs columns / tables that do not exist
--  yet and fills new columns for existing rows. It never drops,
--  renames or recreates anything, and existing reports keep their data.
--
--  Run it with scripts\setup-database.cmd (after a backup).
-- =====================================================================

USE reclaim_db;

-- ---------------------------------------------------------------------
--  users: administrators can deactivate an account.
-- ---------------------------------------------------------------------
ALTER TABLE users
    ADD COLUMN IF NOT EXISTS is_active TINYINT(1) NOT NULL DEFAULT 1
        COMMENT '0 = deactivated by an administrator; cannot log in' AFTER role;

-- ---------------------------------------------------------------------
--  items: new report details.
-- ---------------------------------------------------------------------
ALTER TABLE items
    ADD COLUMN IF NOT EXISTS location_specified VARCHAR(100) NULL
        COMMENT 'Name of the place for locations that need it, e.g. which hostel' AFTER location,
    ADD COLUMN IF NOT EXISTS incident_start_time TIME NULL
        COMMENT 'Approximate time range; both NULL when the reporter is not sure' AFTER incident_date,
    ADD COLUMN IF NOT EXISTS incident_end_time TIME NULL AFTER incident_start_time,
    ADD COLUMN IF NOT EXISTS is_complete TINYINT(1) NOT NULL DEFAULT 1
        COMMENT '0 = Found report published before all details were given' AFTER status,

    -- What the finder declares (never changed by an administrator)
    ADD COLUMN IF NOT EXISTS finder_handover ENUM('NOT_YET','HANDED_OVER') NULL
        COMMENT 'Finder''s own declaration; NULL for Lost reports or when not answered yet' AFTER is_complete,
    ADD COLUMN IF NOT EXISTS handover_recipient VARCHAR(100) NULL AFTER finder_handover,
    ADD COLUMN IF NOT EXISTS handover_date DATE NULL AFTER handover_recipient,
    ADD COLUMN IF NOT EXISTS handover_time TIME NULL AFTER handover_date,
    ADD COLUMN IF NOT EXISTS handover_declared_at TIMESTAMP NULL DEFAULT NULL AFTER handover_time,

    -- What an administrator confirms (Found reports only)
    ADD COLUMN IF NOT EXISTS custody_status ENUM('AWAITING','RECEIVED','DECLARATION_REJECTED') NULL
        COMMENT 'Official custody; only administrators set RECEIVED' AFTER handover_declared_at,
    ADD COLUMN IF NOT EXISTS custody_verified_by INT UNSIGNED NULL AFTER custody_status,
    ADD COLUMN IF NOT EXISTS custody_verified_at TIMESTAMP NULL DEFAULT NULL AFTER custody_verified_by,
    ADD COLUMN IF NOT EXISTS custody_note VARCHAR(255) NULL AFTER custody_verified_at;

-- A partial Found report may be published before its description is written.
-- Loosening NOT NULL to NULL keeps every existing value.
ALTER TABLE items MODIFY COLUMN description VARCHAR(1000) NULL;

ALTER TABLE items
    ADD KEY IF NOT EXISTS idx_items_custody (type, custody_status),
    ADD CONSTRAINT fk_items_custody_admin FOREIGN KEY IF NOT EXISTS (custody_verified_by)
        REFERENCES users (id) ON DELETE SET NULL;

-- Existing Found reports have never been verified by the office.
UPDATE items SET custody_status = 'AWAITING', updated_at = updated_at WHERE type = 'FOUND' AND custody_status IS NULL;

-- ---------------------------------------------------------------------
--  item_private_details: identifying details a Lost report's owner gives
--  for ownership checks. A separate table, so the queries behind public
--  pages can never load it by accident. Read only by the admin module.
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS item_private_details (
    item_id     INT UNSIGNED  NOT NULL,
    details     VARCHAR(1000) NOT NULL,
    created_at  TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (item_id),
    CONSTRAINT fk_private_item FOREIGN KEY (item_id) REFERENCES items (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------
--  claims: someone believes a FOUND item is theirs. Only an administrator
--  decides, after checking ownership evidence at the office.
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS claims (
    id               INT UNSIGNED  NOT NULL AUTO_INCREMENT,
    item_id          INT UNSIGNED  NOT NULL COMMENT 'The FOUND report being claimed',
    claimant_id      INT UNSIGNED  NOT NULL,
    lost_item_id     INT UNSIGNED  NULL COMMENT 'Claimant''s own Lost report, if any',
    explanation      VARCHAR(1000) NOT NULL,
    private_details  VARCHAR(1000) NOT NULL COMMENT 'Visible to administrators only',
    status           ENUM('PENDING','APPROVED','REJECTED','WITHDRAWN') NOT NULL DEFAULT 'PENDING',
    decided_by       INT UNSIGNED  NULL,
    decided_at       TIMESTAMP     NULL DEFAULT NULL,
    decision_note    VARCHAR(500)  NULL,
    evidence_checked VARCHAR(500)  NULL COMMENT 'Evidence the administrator examined at the office',
    created_at       TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_claims_item_status (item_id, status),
    KEY idx_claims_claimant (claimant_id),
    CONSTRAINT fk_claims_item FOREIGN KEY (item_id) REFERENCES items (id) ON DELETE CASCADE,
    CONSTRAINT fk_claims_claimant FOREIGN KEY (claimant_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_claims_lost_item FOREIGN KEY (lost_item_id) REFERENCES items (id) ON DELETE SET NULL,
    CONSTRAINT fk_claims_decider FOREIGN KEY (decided_by) REFERENCES users (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------
--  audit_log: who did what, for every administrative action.
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS audit_log (
    id          INT UNSIGNED NOT NULL AUTO_INCREMENT,
    actor_id    INT UNSIGNED NULL,
    action      VARCHAR(40)  NOT NULL,
    entity      VARCHAR(20)  NOT NULL COMMENT 'USER, ITEM or CLAIM',
    entity_id   INT UNSIGNED NOT NULL,
    details     VARCHAR(500) NULL,
    created_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_audit_entity (entity, entity_id),
    KEY idx_audit_created (created_at),
    CONSTRAINT fk_audit_actor FOREIGN KEY (actor_id) REFERENCES users (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
