-- =====================================================================
--  ReClaim - Final changes migration (MariaDB 10.4+)
--
--  Adds: in-app notifications (Phase III report, section "Notifications").
--
--  Safe to run again: the table is created only if it does not exist.
--  It never drops, renames or changes existing tables or data.
--
--  Run it with scripts\setup-database.cmd (it applies every migration in
--  database\migrations in name order), or on its own:
--      mysql -u root < database\migrations\003_notifications.sql
-- =====================================================================

USE reclaim_db;

-- ---------------------------------------------------------------------
--  notifications : one row per in-app notification for one user.
--  Stored permanently, so the history is still there after logging out
--  and in again. Read only by its owner (every query filters on user_id).
--
--  dedup_key stops the same event being notified twice, e.g. the same
--  lost/found pair found again by the background matcher: the UNIQUE key
--  (user_id, dedup_key) makes the second INSERT IGNORE a no-op. Events that
--  can legitimately repeat (a claim decision that is later overridden)
--  leave it NULL; NULLs never clash in a UNIQUE key.
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS notifications (
    id          INT UNSIGNED  NOT NULL AUTO_INCREMENT,
    user_id     INT UNSIGNED  NOT NULL COMMENT 'Recipient',
    type        VARCHAR(30)   NOT NULL COMMENT 'com.reclaim.model.NotificationType constant',
    title       VARCHAR(120)  NOT NULL,
    message     VARCHAR(500)  NOT NULL,
    link        VARCHAR(255)  NULL COMMENT 'Path inside the app, e.g. /item?id=5',
    ref_entity  VARCHAR(20)   NULL COMMENT 'ITEM or CLAIM',
    ref_id      INT UNSIGNED  NULL,
    dedup_key   VARCHAR(100)  NULL,
    is_read     TINYINT(1)    NOT NULL DEFAULT 0,
    created_at  TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    read_at     TIMESTAMP     NULL DEFAULT NULL,
    PRIMARY KEY (id),
    KEY idx_notifications_user_read (user_id, is_read, id),
    UNIQUE KEY uk_notifications_dedup (user_id, dedup_key),
    CONSTRAINT fk_notifications_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
