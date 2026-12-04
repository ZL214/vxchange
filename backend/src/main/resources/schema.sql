-- ============================================================
-- VXCHANGE 游戏账号担保交易平台 · SQLite 表结构
-- 约定：
--   1) 所有时间字段统一存 BIGINT 毫秒时间戳，避免时区问题
--   2) 所有金额字段统一存 REAL，服务层用 BigDecimal 计算后保留 2 位
--   3) 枚举统一存大写字符串，Java 侧用 enum 常量
-- ============================================================

-- ---------- 用户 ----------
CREATE TABLE IF NOT EXISTS users (
    id            INTEGER PRIMARY KEY AUTOINCREMENT,
    username      TEXT    NOT NULL UNIQUE,
    password      TEXT    NOT NULL,
    nickname      TEXT    NOT NULL,
    avatar        TEXT,
    phone         TEXT,
    email         TEXT,
    role          TEXT    NOT NULL DEFAULT 'USER',   -- USER / ADMIN
    status        TEXT    NOT NULL DEFAULT 'NORMAL', -- NORMAL / WARNING / BANNED
    risk_level    TEXT    NOT NULL DEFAULT 'LOW',    -- LOW / MEDIUM / HIGH
    rating        REAL    NOT NULL DEFAULT 5.0,
    deal_count    INTEGER NOT NULL DEFAULT 0,
    bio           TEXT,
    created_at    INTEGER NOT NULL,
    last_login_at INTEGER
);

-- ---------- 卖家收款账户 ----------
CREATE TABLE IF NOT EXISTS payout_accounts (
    id           INTEGER PRIMARY KEY AUTOINCREMENT,
    user_id      INTEGER NOT NULL,
    account_type TEXT    NOT NULL,               -- ALIPAY / WECHAT / BANK
    account_no   TEXT    NOT NULL,
    account_name TEXT    NOT NULL,
    is_default   INTEGER NOT NULL DEFAULT 1,
    created_at   INTEGER NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_payout_user ON payout_accounts(user_id);

-- ---------- 商品（一个游戏账号一条挂单） ----------
CREATE TABLE IF NOT EXISTS products (
    id            INTEGER PRIMARY KEY AUTOINCREMENT,
    product_no    TEXT    NOT NULL UNIQUE,
    seller_id     INTEGER NOT NULL,
    title         TEXT    NOT NULL,
    game          TEXT    NOT NULL,
    server        TEXT    NOT NULL,
    type          TEXT    NOT NULL,                -- SALE / RENT / BOTH
    price         REAL,                            -- 出售价
    rent_day      REAL,                            -- 日租金
    deposit_rate  REAL    NOT NULL DEFAULT 0.5,    -- 押金比例
    level         TEXT,
    rank_name     TEXT,
    heroes        INTEGER DEFAULT 0,
    skins         INTEGER DEFAULT 0,
    bind_info     TEXT,
    ban_info      TEXT,
    description   TEXT,
    status        TEXT    NOT NULL DEFAULT 'PENDING', -- DRAFT/PENDING/ON_SALE/REJECTED/PAUSED/TRADING/SOLD/OFF_SHELF
    reject_reason TEXT,
    view_count    INTEGER NOT NULL DEFAULT 0,
    trade_count   INTEGER NOT NULL DEFAULT 0,
    created_at    INTEGER NOT NULL,
    updated_at    INTEGER NOT NULL,
    published_at  INTEGER
);
CREATE INDEX IF NOT EXISTS idx_product_status ON products(status);
CREATE INDEX IF NOT EXISTS idx_product_seller ON products(seller_id);
CREATE INDEX IF NOT EXISTS idx_product_game ON products(game);

-- ---------- 商品截图 ----------
CREATE TABLE IF NOT EXISTS product_images (
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    product_id INTEGER NOT NULL,
    url        TEXT    NOT NULL,
    sort       INTEGER NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_pimg_product ON product_images(product_id);

-- ---------- 商品审核 / 修改历史 ----------
CREATE TABLE IF NOT EXISTS product_audit_logs (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    product_id  INTEGER NOT NULL,
    action      TEXT    NOT NULL,   -- SUBMIT / APPROVE / REJECT / EDIT / ON_SHELF / OFF_SHELF / PAUSE / RESUME
    operator_id INTEGER,
    reason      TEXT,
    detail      TEXT,
    created_at  INTEGER NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_paudit_product ON product_audit_logs(product_id);

-- ---------- 订单 ----------
CREATE TABLE IF NOT EXISTS orders (
    id               INTEGER PRIMARY KEY AUTOINCREMENT,
    order_no         TEXT    NOT NULL UNIQUE,
    product_id       INTEGER NOT NULL,
    buyer_id         INTEGER NOT NULL,
    seller_id        INTEGER NOT NULL,
    mode             TEXT    NOT NULL,              -- SALE / RENT
    title_snapshot   TEXT    NOT NULL,
    game_snapshot    TEXT    NOT NULL,
    server_snapshot  TEXT,
    days             INTEGER NOT NULL DEFAULT 0,
    rent_amount      REAL    NOT NULL DEFAULT 0,
    deposit_amount   REAL    NOT NULL DEFAULT 0,
    total_amount     REAL    NOT NULL DEFAULT 0,    -- 买家实付
    fee_rate         REAL    NOT NULL DEFAULT 0,    -- 下单时快照抽成费率（百分数，如 5 表示 5%）
    fee_amount       REAL    NOT NULL DEFAULT 0,    -- 平台服务费
    seller_income    REAL    NOT NULL DEFAULT 0,    -- 卖家应得（计费基数 - 服务费）
    status           TEXT    NOT NULL,              -- TO_PAY/TO_DELIVER/TO_ACCEPT/RENTING/COMPLETED/DISPUTE/CANCELLED/REFUNDED
    pay_at           INTEGER,
    deliver_deadline INTEGER,
    deliver_at       INTEGER,
    accept_deadline  INTEGER,
    rent_end_at      INTEGER,
    settled_at       INTEGER,
    after_sale_until INTEGER,
    extend_used      INTEGER NOT NULL DEFAULT 0,    -- 卖家延期次数（最多 1 次）
    reviewed         INTEGER NOT NULL DEFAULT 0,
    cancel_reason    TEXT,
    refund_amount    REAL    NOT NULL DEFAULT 0,
    refund_reason    TEXT,
    refund_at        INTEGER,
    created_at       INTEGER NOT NULL,
    updated_at       INTEGER NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_order_buyer ON orders(buyer_id);
CREATE INDEX IF NOT EXISTS idx_order_seller ON orders(seller_id);
CREATE INDEX IF NOT EXISTS idx_order_status ON orders(status);

-- ---------- 订单交付的账号信息（加密存储） ----------
CREATE TABLE IF NOT EXISTS order_accounts (
    id           INTEGER PRIMARY KEY AUTOINCREMENT,
    order_id     INTEGER NOT NULL UNIQUE,
    account_user TEXT    NOT NULL,   -- AES 加密后 Base64
    account_pwd  TEXT    NOT NULL,   -- AES 加密后 Base64
    note         TEXT,
    visible      INTEGER NOT NULL DEFAULT 1,
    created_at   INTEGER NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_oacc_order ON order_accounts(order_id);

-- ---------- 账号信息查看日志 ----------
CREATE TABLE IF NOT EXISTS account_view_logs (
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    order_id   INTEGER NOT NULL,
    viewer_id  INTEGER NOT NULL,
    action     TEXT    NOT NULL,   -- VIEW / DELIVER
    ip         TEXT,
    created_at INTEGER NOT NULL
);

-- ---------- 订单动态 ----------
CREATE TABLE IF NOT EXISTS order_timeline (
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    order_id   INTEGER NOT NULL,
    text       TEXT    NOT NULL,
    happened   INTEGER NOT NULL DEFAULT 1,
    created_at INTEGER NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_timeline_order ON order_timeline(order_id);

-- ---------- 卖家钱包（四层余额） ----------
CREATE TABLE IF NOT EXISTS wallet_accounts (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    user_id     INTEGER NOT NULL UNIQUE,
    transiting  REAL    NOT NULL DEFAULT 0,  -- 在途：已结算、售后期内
    available   REAL    NOT NULL DEFAULT 0,  -- 可提现
    frozen      REAL    NOT NULL DEFAULT 0,  -- 冻结：纠纷中
    withdrawing REAL    NOT NULL DEFAULT 0,  -- 提现中：已申请待审核
    withdrawn   REAL    NOT NULL DEFAULT 0,  -- 累计已提现
    debt        REAL    NOT NULL DEFAULT 0,  -- 欠款
    updated_at  INTEGER NOT NULL
);

-- ---------- 资金流水（唯一记账入口） ----------
CREATE TABLE IF NOT EXISTS wallet_ledgers (
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    user_id    INTEGER NOT NULL,
    order_no   TEXT,
    type       TEXT    NOT NULL,   -- SETTLE_IN / RELEASE_TO_AVAILABLE / DISPUTE_FREEZE / DISPUTE_UNFREEZE / REFUND_OFFSET / PARTIAL_REFUND / COMMISSION / WITHDRAW_APPLY / WITHDRAW_DONE / WITHDRAW_REJECT / DEBT_OFFSET
    direction  TEXT    NOT NULL,   -- IN / OUT / HOLD
    amount     REAL    NOT NULL,
    note       TEXT,
    created_at INTEGER NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_ledger_user ON wallet_ledgers(user_id);

-- ---------- 提现申请 ----------
CREATE TABLE IF NOT EXISTS withdrawals (
    id              INTEGER PRIMARY KEY AUTOINCREMENT,
    withdraw_no     TEXT    NOT NULL UNIQUE,
    seller_id       INTEGER NOT NULL,
    amount          REAL    NOT NULL,
    status          TEXT    NOT NULL DEFAULT 'PENDING', -- PENDING / DONE / REJECTED
    account_snapshot TEXT   NOT NULL,
    handle_note     TEXT,
    operator_id     INTEGER,
    created_at      INTEGER NOT NULL,
    handled_at      INTEGER
);
CREATE INDEX IF NOT EXISTS idx_withdraw_seller ON withdrawals(seller_id);
CREATE INDEX IF NOT EXISTS idx_withdraw_status ON withdrawals(status);

-- ---------- 纠纷工单 ----------
CREATE TABLE IF NOT EXISTS disputes (
    id              INTEGER PRIMARY KEY AUTOINCREMENT,
    dispute_no      TEXT    NOT NULL UNIQUE,
    order_id        INTEGER NOT NULL,
    buyer_id        INTEGER NOT NULL,
    seller_id       INTEGER NOT NULL,
    reason          TEXT    NOT NULL,
    description     TEXT,
    state           TEXT    NOT NULL,           -- SELLER_REPLY / JUDGING / DONE
    reply_deadline  INTEGER,
    seller_reply    TEXT,
    reply_at        INTEGER,
    verdict         TEXT,                       -- FULL_REFUND / PART_REFUND / REJECT
    refund_amount   REAL    NOT NULL DEFAULT 0,
    admin_note      TEXT,
    judge_id        INTEGER,
    judged_at       INTEGER,
    created_at      INTEGER NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_dispute_order ON disputes(order_id);
CREATE INDEX IF NOT EXISTS idx_dispute_state ON disputes(state);

-- ---------- 纠纷举证材料 ----------
CREATE TABLE IF NOT EXISTS dispute_evidences (
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    dispute_id INTEGER NOT NULL,
    uploader_id INTEGER NOT NULL,
    type       TEXT    NOT NULL DEFAULT 'IMAGE',  -- IMAGE / TEXT
    url        TEXT,
    content    TEXT,
    created_at INTEGER NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_evidence_dispute ON dispute_evidences(dispute_id);

-- ---------- 评价 ----------
CREATE TABLE IF NOT EXISTS reviews (
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    order_id   INTEGER NOT NULL UNIQUE,
    product_id INTEGER NOT NULL,
    buyer_id   INTEGER NOT NULL,
    seller_id  INTEGER NOT NULL,
    star       INTEGER NOT NULL,
    content    TEXT,
    tags       TEXT,          -- 逗号分隔
    images     TEXT,          -- 逗号分隔图片地址
    anonymous  INTEGER NOT NULL DEFAULT 0,
    reply      TEXT,
    reply_at   INTEGER,
    created_at INTEGER NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_review_seller ON reviews(seller_id);
CREATE INDEX IF NOT EXISTS idx_review_product ON reviews(product_id);

-- ---------- 平台参数 ----------
CREATE TABLE IF NOT EXISTS sys_configs (
    config_key   TEXT PRIMARY KEY,
    config_value TEXT NOT NULL,
    remark       TEXT,
    updated_at   INTEGER NOT NULL
);

-- ---------- 公告 ----------
CREATE TABLE IF NOT EXISTS notices (
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    title      TEXT    NOT NULL,
    content    TEXT    NOT NULL,
    active     INTEGER NOT NULL DEFAULT 1,
    created_at INTEGER NOT NULL
);

-- ---------- 站内通知 ----------
CREATE TABLE IF NOT EXISTS notifications (
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    user_id    INTEGER NOT NULL,
    title      TEXT    NOT NULL,
    content    TEXT,
    link       TEXT,
    read_flag  INTEGER NOT NULL DEFAULT 0,
    created_at INTEGER NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_notify_user ON notifications(user_id, read_flag);

-- ---------- 管理员操作日志 ----------
CREATE TABLE IF NOT EXISTS admin_logs (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    admin_id    INTEGER NOT NULL,
    action      TEXT    NOT NULL,
    target_type TEXT,
    target_id   TEXT,
    detail      TEXT,
    created_at  INTEGER NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_adminlog_time ON admin_logs(created_at);
