-- ============================
-- V1.0 表（必须）
-- ============================

-- 用户表
CREATE TABLE IF NOT EXISTS user (
    id            INTEGER PRIMARY KEY AUTOINCREMENT,
    username      TEXT    NOT NULL UNIQUE,
    password_hash TEXT    NOT NULL,              -- SHA-256 + Salt
    salt          TEXT    NOT NULL,
    nickname      TEXT,
    avatar_path   TEXT,                          -- 头像文件路径，非 BLOB
    status        INTEGER DEFAULT 0,             -- 0:离线 1:在线
    created_at    TEXT    DEFAULT (datetime('now', 'localtime'))
);
CREATE INDEX IF NOT EXISTS idx_user_username ON user(username);
CREATE INDEX IF NOT EXISTS idx_user_status   ON user(status);

-- 好友关系表
CREATE TABLE IF NOT EXISTS friend_relation (
    id             INTEGER PRIMARY KEY AUTOINCREMENT,
    user_id        INTEGER NOT NULL,
    friend_id      INTEGER NOT NULL,
    security_level INTEGER DEFAULT 1,            -- 1:普通 2:信任 3:高度信任
    created_at     TEXT    DEFAULT (datetime('now', 'localtime')),
    FOREIGN KEY (user_id)   REFERENCES user(id),
    FOREIGN KEY (friend_id) REFERENCES user(id),
    UNIQUE(user_id, friend_id)
);
CREATE INDEX IF NOT EXISTS idx_fr_user   ON friend_relation(user_id);
CREATE INDEX IF NOT EXISTS idx_fr_friend ON friend_relation(friend_id);

-- 文件信息表
CREATE TABLE IF NOT EXISTS file_info (
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    owner_id   INTEGER NOT NULL,
    filename   TEXT    NOT NULL,
    file_size  INTEGER NOT NULL,                 -- SQLite 无 BIGINT，用 INTEGER（最大 2^63）
    file_type  TEXT,
    store_path TEXT    NOT NULL,                 -- 服务器存储路径（文件系统，非 DB 内）
    md5        TEXT,                             -- 传输后校验
    created_at TEXT    DEFAULT (datetime('now', 'localtime')),
    FOREIGN KEY (owner_id) REFERENCES user(id)
);
CREATE INDEX IF NOT EXISTS idx_fi_owner ON file_info(owner_id);

-- 文件分享表
CREATE TABLE IF NOT EXISTS file_share (
    id           INTEGER PRIMARY KEY AUTOINCREMENT,
    file_id      INTEGER NOT NULL,
    from_uid     INTEGER NOT NULL,
    to_uid       INTEGER,                        -- NULL 表示陌生人链接分享（P2）
    permission   INTEGER DEFAULT 1,              -- 1:只读 2:可下载
    share_link   TEXT,                            -- 分享链接（P2，陌生人访问）
    expire_time  TEXT,
    created_at   TEXT    DEFAULT (datetime('now', 'localtime')),
    FOREIGN KEY (file_id)  REFERENCES file_info(id),
    FOREIGN KEY (from_uid) REFERENCES user(id),
    FOREIGN KEY (to_uid)   REFERENCES user(id)
);
CREATE INDEX IF NOT EXISTS idx_fs_file  ON file_share(file_id);
CREATE INDEX IF NOT EXISTS idx_fs_from  ON file_share(from_uid);
CREATE INDEX IF NOT EXISTS idx_fs_to    ON file_share(to_uid);

-- ============================
-- V2.0 表
-- ============================

-- 聊天消息表
-- 业务规则（应用层校验）：私聊时 to_uid IS NOT NULL AND circle_id IS NULL；
--   群聊时 to_uid IS NULL AND circle_id IS NOT NULL；不允许两者同时为空或同时非空。
CREATE TABLE IF NOT EXISTS chat_message (
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    from_uid   INTEGER NOT NULL,
    to_uid     INTEGER,                          -- 私聊接收方（群聊时为 NULL）
    circle_id  INTEGER,                          -- 圈子ID（私聊时为 NULL）
    content    TEXT    NOT NULL,
    msg_type   INTEGER DEFAULT 1,                -- 1:文本（V2.0 仅文本）
    is_read    INTEGER DEFAULT 0,
    created_at TEXT    DEFAULT (datetime('now', 'localtime')),
    FOREIGN KEY (from_uid)  REFERENCES user(id),
    FOREIGN KEY (to_uid)    REFERENCES user(id)
);
CREATE INDEX IF NOT EXISTS idx_cm_from ON chat_message(from_uid);
CREATE INDEX IF NOT EXISTS idx_cm_to   ON chat_message(to_uid);

-- ============================
-- P2 表（选做：圈子系统）
-- ============================

-- 圈子表
CREATE TABLE IF NOT EXISTS circle (
    id             INTEGER PRIMARY KEY AUTOINCREMENT,
    name           TEXT    NOT NULL,
    owner_id       INTEGER NOT NULL,
    security_level INTEGER DEFAULT 1,            -- 1:低 2:中 3:高
    created_at     TEXT    DEFAULT (datetime('now', 'localtime')),
    FOREIGN KEY (owner_id) REFERENCES user(id)
);

-- 圈子成员表
CREATE TABLE IF NOT EXISTS circle_member (
    id        INTEGER PRIMARY KEY AUTOINCREMENT,
    circle_id INTEGER NOT NULL,
    user_id   INTEGER NOT NULL,
    role      INTEGER DEFAULT 0,                 -- 0:成员 1:管理员 2:创建者
    joined_at TEXT    DEFAULT (datetime('now', 'localtime')),
    FOREIGN KEY (circle_id) REFERENCES circle(id),
    FOREIGN KEY (user_id)   REFERENCES user(id),
    UNIQUE(circle_id, user_id)
);

-- 圈子文件表
CREATE TABLE IF NOT EXISTS circle_file (
    id        INTEGER PRIMARY KEY AUTOINCREMENT,
    circle_id INTEGER NOT NULL,
    file_id   INTEGER NOT NULL,
    shared_by INTEGER NOT NULL,
    created_at TEXT   DEFAULT (datetime('now', 'localtime')),
    FOREIGN KEY (circle_id) REFERENCES circle(id),
    FOREIGN KEY (file_id)   REFERENCES file_info(id),
    FOREIGN KEY (shared_by) REFERENCES user(id),
    UNIQUE(circle_id, file_id)
);
CREATE INDEX IF NOT EXISTS idx_cf_circle ON circle_file(circle_id);
