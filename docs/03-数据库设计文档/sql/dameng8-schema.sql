-- ============================================================
-- 校园自习室预约系统 (CSRS) — 达梦8 DDL 建表脚本
-- 版本: V1.0
-- 目标数据库: 达梦数据库 8.0 (DM8)
-- 字符集: UTF-8
-- 大小写敏感: 否 (CASE_INSENSITIVE=1)
-- 创建日期: 2026-06-12
-- ============================================================
--
-- 【MySQL → 达梦8 核心差异说明】
-- 1. AUTO_INCREMENT → IDENTITY(1,1)
-- 2. TINYINT → SMALLINT
-- 3. JSON → VARCHAR(2000) + CHECK (IS JSON) -- DM8.1+支持JSON
-- 4. COMMENT 'xxx' → 使用 COMMENT ON 语句
-- 5. ENGINE/CHARSET → 移除（达梦默认）
-- 6. CURRENT_TIMESTAMP → SYSDATE 或 CURRENT_TIMESTAMP
-- 7. 达梦模式下字符串使用模式名.表名格式
-- ============================================================

-- 创建表空间（可选，简化版直接使用默认表空间）
-- CREATE TABLESPACE csrs_ts DATAFILE 'csrs.dbf' SIZE 200M AUTOEXTEND ON NEXT 50M MAXSIZE 2G;

-- ============================================================
-- 1. 用户相关表
-- ============================================================

-- 1.1 系统用户表
CREATE TABLE sys_user (
    id            BIGINT          IDENTITY(1,1)  NOT NULL,
    student_id    VARCHAR(20)     NOT NULL,
    username      VARCHAR(50)     NOT NULL,
    password_hash VARCHAR(255)    NOT NULL,
    real_name     VARCHAR(50)     NOT NULL,
    phone         VARCHAR(20)     NOT NULL,
    email         VARCHAR(100),
    department    VARCHAR(100),
    class_name    VARCHAR(50),
    role          SMALLINT        DEFAULT 1      NOT NULL,
    status        SMALLINT        DEFAULT 1      NOT NULL,
    credit_score  INT             DEFAULT 100    NOT NULL,
    created_at    TIMESTAMP       DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at    TIMESTAMP       DEFAULT CURRENT_TIMESTAMP NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_sys_user_student_id UNIQUE (student_id),
    CONSTRAINT uk_sys_user_phone UNIQUE (phone)
);
COMMENT ON TABLE sys_user IS '系统用户表';
COMMENT ON COLUMN sys_user.id IS '主键ID';
COMMENT ON COLUMN sys_user.student_id IS '学号/工号，唯一标识';
COMMENT ON COLUMN sys_user.username IS '用户名';
COMMENT ON COLUMN sys_user.password_hash IS 'BCrypt加密密码';
COMMENT ON COLUMN sys_user.real_name IS '真实姓名';
COMMENT ON COLUMN sys_user.phone IS '手机号';
COMMENT ON COLUMN sys_user.email IS '邮箱';
COMMENT ON COLUMN sys_user.department IS '院系/部门';
COMMENT ON COLUMN sys_user.class_name IS '班级';
COMMENT ON COLUMN sys_user.role IS '角色: 1学生 2自习室管理员 3系统管理员';
COMMENT ON COLUMN sys_user.status IS '状态: 1启用 0禁用 2冻结';
COMMENT ON COLUMN sys_user.credit_score IS '信用分，初始100';
COMMENT ON COLUMN sys_user.created_at IS '创建时间';
COMMENT ON COLUMN sys_user.updated_at IS '更新时间';

-- 索引
CREATE INDEX idx_sys_user_department ON sys_user(department);
CREATE INDEX idx_sys_user_status ON sys_user(status);
CREATE INDEX idx_sys_user_credit ON sys_user(credit_score);

-- 1.2 角色表
CREATE TABLE sys_role (
    id            BIGINT          IDENTITY(1,1)  NOT NULL,
    role_name     VARCHAR(50)     NOT NULL,
    role_code     VARCHAR(50)     NOT NULL,
    description   VARCHAR(200),
    created_at    TIMESTAMP       DEFAULT CURRENT_TIMESTAMP NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_sys_role_code UNIQUE (role_code)
);
COMMENT ON TABLE sys_role IS '系统角色表';
COMMENT ON COLUMN sys_role.role_name IS '角色名称';
COMMENT ON COLUMN sys_role.role_code IS '角色编码';

-- 1.3 用户角色关联表
CREATE TABLE sys_user_role (
    id            BIGINT          IDENTITY(1,1)  NOT NULL,
    user_id       BIGINT          NOT NULL,
    role_id       BIGINT          NOT NULL,
    created_at    TIMESTAMP       DEFAULT CURRENT_TIMESTAMP NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_ur_user_role UNIQUE (user_id, role_id),
    CONSTRAINT fk_ur_user FOREIGN KEY (user_id) REFERENCES sys_user(id) ON DELETE CASCADE,
    CONSTRAINT fk_ur_role FOREIGN KEY (role_id) REFERENCES sys_role(id) ON DELETE CASCADE
);
COMMENT ON TABLE sys_user_role IS '用户角色关联表';
CREATE INDEX idx_ur_user_id ON sys_user_role(user_id);
CREATE INDEX idx_ur_role_id ON sys_user_role(role_id);

-- 1.4 信用记录表
CREATE TABLE credit_log (
    id              BIGINT          IDENTITY(1,1)  NOT NULL,
    user_id         BIGINT          NOT NULL,
    change_amount   INT             NOT NULL,
    reason          VARCHAR(255)    NOT NULL,
    related_type    VARCHAR(50),
    related_id      BIGINT,
    before_score    INT             NOT NULL,
    after_score     INT             NOT NULL,
    created_at      TIMESTAMP       DEFAULT CURRENT_TIMESTAMP NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_cl_user FOREIGN KEY (user_id) REFERENCES sys_user(id) ON DELETE CASCADE
);
COMMENT ON TABLE credit_log IS '信用积分变动记录表';
COMMENT ON COLUMN credit_log.change_amount IS '变动分值（正数加分，负数扣分）';
CREATE INDEX idx_cl_user_id ON credit_log(user_id);
CREATE INDEX idx_cl_created_at ON credit_log(created_at);

-- ============================================================
-- 2. 自习室相关表
-- ============================================================

-- 2.1 自习室表
CREATE TABLE study_room (
    id              BIGINT          IDENTITY(1,1)  NOT NULL,
    name            VARCHAR(100)    NOT NULL,
    campus          VARCHAR(50)     NOT NULL,
    building        VARCHAR(50)     NOT NULL,
    floor           INT             NOT NULL,
    total_seats     INT             DEFAULT 0      NOT NULL,
    available_seats INT             DEFAULT 0      NOT NULL,
    status          SMALLINT        DEFAULT 1      NOT NULL,
    facilities      VARCHAR(1000)   DEFAULT '[]',
    description     VARCHAR(500),
    longitude       DECIMAL(10,7),
    latitude        DECIMAL(10,7),
    created_at      TIMESTAMP       DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at      TIMESTAMP       DEFAULT CURRENT_TIMESTAMP NOT NULL,
    PRIMARY KEY (id)
);
COMMENT ON TABLE study_room IS '自习室表';
COMMENT ON COLUMN study_room.status IS '状态: 1开放 2关闭 3维护中';
COMMENT ON COLUMN study_room.facilities IS '设施列表JSON: ["WIFI","AC","POWER"]';
CREATE INDEX idx_sr_campus ON study_room(campus);
CREATE INDEX idx_sr_building ON study_room(building);
CREATE INDEX idx_sr_status ON study_room(status);

-- 2.2 座位表
CREATE TABLE seat (
    id              BIGINT          IDENTITY(1,1)  NOT NULL,
    room_id         BIGINT          NOT NULL,
    seat_number     VARCHAR(20)     NOT NULL,
    seat_row        INT             NOT NULL,
    seat_column     INT             NOT NULL,
    status          SMALLINT        DEFAULT 1      NOT NULL,
    qr_code         VARCHAR(255),
    created_at      TIMESTAMP       DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at      TIMESTAMP       DEFAULT CURRENT_TIMESTAMP NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_seat_room_number UNIQUE (room_id, seat_number),
    CONSTRAINT fk_seat_room FOREIGN KEY (room_id) REFERENCES study_room(id) ON DELETE CASCADE
);
COMMENT ON TABLE seat IS '座位表';
COMMENT ON COLUMN seat.status IS '状态: 1空闲 2已预约 3使用中 4维护';
CREATE INDEX idx_seat_room ON seat(room_id);
CREATE INDEX idx_seat_status ON seat(status);

-- 2.3 开放时间表
CREATE TABLE open_schedule (
    id              BIGINT          IDENTITY(1,1)  NOT NULL,
    room_id         BIGINT          NOT NULL,
    day_of_week     SMALLINT        NOT NULL,
    open_time       TIME            NOT NULL,
    close_time      TIME            NOT NULL,
    effective_date  DATE            NOT NULL,
    expiry_date     DATE,
    created_at      TIMESTAMP       DEFAULT CURRENT_TIMESTAMP NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_os_room FOREIGN KEY (room_id) REFERENCES study_room(id) ON DELETE CASCADE
);
COMMENT ON TABLE open_schedule IS '自习室开放时间表';
COMMENT ON COLUMN open_schedule.day_of_week IS '星期几: 1周一 2周二 ... 7周日';
CREATE INDEX idx_os_room ON open_schedule(room_id);

-- ============================================================
-- 3. 预约相关表
-- ============================================================

-- 3.1 预约表
CREATE TABLE reservation (
    id                  BIGINT          IDENTITY(1,1)  NOT NULL,
    user_id             BIGINT          NOT NULL,
    room_id             BIGINT          NOT NULL,
    seat_id             BIGINT          NOT NULL,
    reservation_date    DATE            NOT NULL,
    start_time          TIME            NOT NULL,
    end_time            TIME            NOT NULL,
    status              SMALLINT        DEFAULT 0      NOT NULL,
    actual_start_time   TIMESTAMP,
    actual_end_time     TIMESTAMP,
    cancel_time         TIMESTAMP,
    cancel_reason       VARCHAR(500),
    created_at          TIMESTAMP       DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at          TIMESTAMP       DEFAULT CURRENT_TIMESTAMP NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_resv_user FOREIGN KEY (user_id) REFERENCES sys_user(id) ON DELETE CASCADE,
    CONSTRAINT fk_resv_room FOREIGN KEY (room_id) REFERENCES study_room(id) ON DELETE CASCADE,
    CONSTRAINT fk_resv_seat FOREIGN KEY (seat_id) REFERENCES seat(id) ON DELETE CASCADE
);
COMMENT ON TABLE reservation IS '预约记录表';
COMMENT ON COLUMN reservation.status IS '状态: 0待签到 1已签到 2已完成 3已取消 4NoShow';
CREATE INDEX idx_resv_user ON reservation(user_id);
CREATE INDEX idx_resv_seat ON reservation(seat_id);
CREATE INDEX idx_resv_date ON reservation(reservation_date);
CREATE INDEX idx_resv_status ON reservation(status);
CREATE INDEX idx_resv_user_date ON reservation(user_id, reservation_date);
CREATE INDEX idx_resv_seat_datetime ON reservation(seat_id, reservation_date, start_time);

-- 3.2 等待队列表
CREATE TABLE waiting_queue (
    id              BIGINT          IDENTITY(1,1)  NOT NULL,
    user_id         BIGINT          NOT NULL,
    room_id         BIGINT          NOT NULL,
    seat_id         BIGINT          NOT NULL,
    target_date     DATE            NOT NULL,
    start_time      TIME            NOT NULL,
    end_time        TIME            NOT NULL,
    status          SMALLINT        DEFAULT 1      NOT NULL,
    notified_at     TIMESTAMP,
    expired_at      TIMESTAMP,
    created_at      TIMESTAMP       DEFAULT CURRENT_TIMESTAMP NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_wq_user FOREIGN KEY (user_id) REFERENCES sys_user(id) ON DELETE CASCADE,
    CONSTRAINT fk_wq_room FOREIGN KEY (room_id) REFERENCES study_room(id) ON DELETE CASCADE,
    CONSTRAINT fk_wq_seat FOREIGN KEY (seat_id) REFERENCES seat(id) ON DELETE CASCADE
);
COMMENT ON TABLE waiting_queue IS '预约等待队列表';
COMMENT ON COLUMN waiting_queue.status IS '状态: 1等待中 2已通知 3已过期 4已取消';
CREATE INDEX idx_wq_user ON waiting_queue(user_id);
CREATE INDEX idx_wq_seat_date ON waiting_queue(seat_id, target_date);

-- ============================================================
-- 4. 考勤相关表
-- ============================================================

-- 4.1 考勤记录表
CREATE TABLE attendance_record (
    id                      BIGINT          IDENTITY(1,1)  NOT NULL,
    reservation_id          BIGINT          NOT NULL,
    user_id                 BIGINT          NOT NULL,
    seat_id                 BIGINT          NOT NULL,
    status                  SMALLINT        DEFAULT 0      NOT NULL,
    check_in_time           TIMESTAMP,
    check_in_latitude       DECIMAL(10,7),
    check_in_longitude      DECIMAL(10,7),
    check_in_device         VARCHAR(255),
    check_in_ip             VARCHAR(50),
    check_out_time          TIMESTAMP,
    check_out_latitude      DECIMAL(10,7),
    check_out_longitude     DECIMAL(10,7),
    actual_duration         INT,
    is_late                 SMALLINT        DEFAULT 0      NOT NULL,
    is_early_leave          SMALLINT        DEFAULT 0      NOT NULL,
    created_at              TIMESTAMP       DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at              TIMESTAMP       DEFAULT CURRENT_TIMESTAMP NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_ar_reservation UNIQUE (reservation_id),
    CONSTRAINT fk_ar_resv FOREIGN KEY (reservation_id) REFERENCES reservation(id) ON DELETE CASCADE,
    CONSTRAINT fk_ar_user FOREIGN KEY (user_id) REFERENCES sys_user(id) ON DELETE CASCADE,
    CONSTRAINT fk_ar_seat FOREIGN KEY (seat_id) REFERENCES seat(id) ON DELETE CASCADE
);
COMMENT ON TABLE attendance_record IS '考勤记录表';
COMMENT ON COLUMN attendance_record.status IS '状态: 0待签到 1已签到 2已完成 3NoShow';
CREATE INDEX idx_ar_user ON attendance_record(user_id);
CREATE INDEX idx_ar_status ON attendance_record(status);
CREATE INDEX idx_ar_checkin ON attendance_record(check_in_time);

-- ============================================================
-- 5. 违规相关表
-- ============================================================

-- 5.1 违规记录表
CREATE TABLE violation (
    id                  BIGINT          IDENTITY(1,1)  NOT NULL,
    user_id             BIGINT          NOT NULL,
    reservation_id      BIGINT,
    violation_type      VARCHAR(50)     NOT NULL,
    source              VARCHAR(50)     DEFAULT 'AUTO' NOT NULL,
    description         VARCHAR(500),
    credit_deduction    INT             NOT NULL,
    status              SMALLINT        DEFAULT 0      NOT NULL,
    ai_anomaly_id       BIGINT,
    reviewed_by         BIGINT,
    reviewed_at         TIMESTAMP,
    review_comment      VARCHAR(500),
    created_at          TIMESTAMP       DEFAULT CURRENT_TIMESTAMP NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_vl_user FOREIGN KEY (user_id) REFERENCES sys_user(id) ON DELETE CASCADE
);
COMMENT ON TABLE violation IS '违规记录表';
COMMENT ON COLUMN violation.violation_type IS '违规类型: NOSHOW/LATE/EARLY_LEAVE/PROXY/GHOST';
COMMENT ON COLUMN violation.source IS '发现来源: AUTO/AI/MANUAL';
CREATE INDEX idx_vl_user ON violation(user_id);
CREATE INDEX idx_vl_type ON violation(violation_type);
CREATE INDEX idx_vl_status ON violation(status);
CREATE INDEX idx_vl_created ON violation(created_at);

-- 5.2 申诉表
CREATE TABLE appeal (
    id                  BIGINT          IDENTITY(1,1)  NOT NULL,
    violation_id        BIGINT          NOT NULL,
    user_id             BIGINT          NOT NULL,
    reason              VARCHAR(500)    NOT NULL,
    evidence_urls       VARCHAR(2000),
    status              SMALLINT        DEFAULT 0      NOT NULL,
    handled_by          BIGINT,
    handled_at          TIMESTAMP,
    handler_comment     VARCHAR(500),
    created_at          TIMESTAMP       DEFAULT CURRENT_TIMESTAMP NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_app_violation UNIQUE (violation_id),
    CONSTRAINT fk_app_violation FOREIGN KEY (violation_id) REFERENCES violation(id) ON DELETE CASCADE,
    CONSTRAINT fk_app_user FOREIGN KEY (user_id) REFERENCES sys_user(id) ON DELETE CASCADE
);
COMMENT ON TABLE appeal IS '违规申诉表';
CREATE INDEX idx_app_user ON appeal(user_id);

-- ============================================================
-- 6. 通知相关表
-- ============================================================

-- 6.1 通知表
CREATE TABLE notification (
    id              BIGINT          IDENTITY(1,1)  NOT NULL,
    user_id         BIGINT          NOT NULL,
    type            VARCHAR(50)     NOT NULL,
    channel         VARCHAR(50)     DEFAULT 'PUSH' NOT NULL,
    title           VARCHAR(200)    NOT NULL,
    content         CLOB,
    status          SMALLINT        DEFAULT 0      NOT NULL,
    related_type    VARCHAR(50),
    related_id      BIGINT,
    sent_at         TIMESTAMP,
    read_at         TIMESTAMP,
    created_at      TIMESTAMP       DEFAULT CURRENT_TIMESTAMP NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_notif_user FOREIGN KEY (user_id) REFERENCES sys_user(id) ON DELETE CASCADE
);
COMMENT ON TABLE notification IS '通知记录表';
CREATE INDEX idx_notif_user ON notification(user_id);
CREATE INDEX idx_notif_status ON notification(status);

-- ============================================================
-- 7. AI相关表
-- ============================================================

-- 7.1 用户行为表
CREATE TABLE user_behavior (
    id              BIGINT          IDENTITY(1,1)  NOT NULL,
    user_id         BIGINT          NOT NULL,
    behavior_type   VARCHAR(50)     NOT NULL,
    target_type     VARCHAR(50)     NOT NULL,
    target_id       BIGINT          NOT NULL,
    session_id      VARCHAR(100),
    device_info     VARCHAR(500),
    ip_address      VARCHAR(50),
    duration_ms     BIGINT,
    created_at      TIMESTAMP       DEFAULT CURRENT_TIMESTAMP NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_ub_user FOREIGN KEY (user_id) REFERENCES sys_user(id) ON DELETE CASCADE
);
COMMENT ON TABLE user_behavior IS '用户行为埋点表（AI推荐数据源）';
CREATE INDEX idx_ub_user ON user_behavior(user_id);
CREATE INDEX idx_ub_behavior ON user_behavior(behavior_type);
CREATE INDEX idx_ub_created ON user_behavior(created_at);
-- 复合索引
CREATE INDEX idx_ub_user_behavior ON user_behavior(user_id, behavior_type, created_at);

-- 7.2 推荐记录表
CREATE TABLE recommend_log (
    id                  BIGINT          IDENTITY(1,1)  NOT NULL,
    user_id             BIGINT          NOT NULL,
    strategy            VARCHAR(50)     NOT NULL,
    request_context     VARCHAR(2000),
    results             CLOB            NOT NULL,
    clicked_item_id     BIGINT,
    clicked_item_type   VARCHAR(50),
    conversion          SMALLINT        DEFAULT 0      NOT NULL,
    response_time_ms    INT             NOT NULL,
    created_at          TIMESTAMP       DEFAULT CURRENT_TIMESTAMP NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_rl_user FOREIGN KEY (user_id) REFERENCES sys_user(id) ON DELETE CASCADE
);
COMMENT ON TABLE recommend_log IS 'AI推荐记录表';
CREATE INDEX idx_rl_user ON recommend_log(user_id);
CREATE INDEX idx_rl_strategy ON recommend_log(strategy);

-- 7.3 用户画像表
CREATE TABLE user_profile (
    id                      BIGINT          IDENTITY(1,1)  NOT NULL,
    user_id                 BIGINT          NOT NULL,
    preferred_campus        VARCHAR(50),
    preferred_facilities    VARCHAR(500),
    avg_duration            INT,
    peak_hours              VARCHAR(500),
    total_reservations      INT             DEFAULT 0      NOT NULL,
    total_completed         INT             DEFAULT 0      NOT NULL,
    similarity_vector       CLOB,
    is_cold_start           SMALLINT        DEFAULT 1      NOT NULL,
    updated_at              TIMESTAMP       DEFAULT CURRENT_TIMESTAMP NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_up_user UNIQUE (user_id),
    CONSTRAINT fk_up_user FOREIGN KEY (user_id) REFERENCES sys_user(id) ON DELETE CASCADE
);
COMMENT ON TABLE user_profile IS '用户画像表（AI推荐）';

-- 7.4 异常检测结果表
CREATE TABLE anomaly_result (
    id                      BIGINT          IDENTITY(1,1)  NOT NULL,
    user_id                 BIGINT          NOT NULL,
    anomaly_score           DECIMAL(5,4)    NOT NULL,
    anomaly_type            VARCHAR(50),
    feature_vector          CLOB,
    feature_contributions   CLOB,
    status                  SMALLINT        DEFAULT 0      NOT NULL,
    detected_at             TIMESTAMP       NOT NULL,
    reviewed_by             BIGINT,
    reviewed_at             TIMESTAMP,
    review_result           VARCHAR(50),
    created_at              TIMESTAMP       DEFAULT CURRENT_TIMESTAMP NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_ar_user FOREIGN KEY (user_id) REFERENCES sys_user(id) ON DELETE CASCADE
);
COMMENT ON TABLE anomaly_result IS 'AI异常检测结果表';
CREATE INDEX idx_ar_anomaly_user ON anomaly_result(user_id);
CREATE INDEX idx_ar_anomaly_score ON anomaly_result(anomaly_score);
CREATE INDEX idx_ar_anomaly_detected ON anomaly_result(detected_at);
CREATE INDEX idx_ar_anomaly_type_score ON anomaly_result(anomaly_type, anomaly_score);

-- ============================================================
-- 8. 统计相关表
-- ============================================================

-- 8.1 每日统计汇总表
CREATE TABLE stat_daily_summary (
    id                      BIGINT          IDENTITY(1,1)  NOT NULL,
    stat_date               DATE            NOT NULL,
    stat_scope              VARCHAR(50)     DEFAULT 'GLOBAL' NOT NULL,
    scope_id                BIGINT,
    total_reservations      INT             DEFAULT 0      NOT NULL,
    total_checkins          INT             DEFAULT 0      NOT NULL,
    total_noshows           INT             DEFAULT 0      NOT NULL,
    avg_occupancy_rate      DECIMAL(5,2),
    peak_hour               INT,
    peak_room_id            BIGINT,
    total_violations        INT             DEFAULT 0      NOT NULL,
    created_at              TIMESTAMP       DEFAULT CURRENT_TIMESTAMP NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_stats_date_scope UNIQUE (stat_date, stat_scope, scope_id)
);
COMMENT ON TABLE stat_daily_summary IS '每日统计汇总表';
CREATE INDEX idx_stats_date ON stat_daily_summary(stat_date);

-- ============================================================
-- 达梦8 特有配置
-- ============================================================
-- 注意: 达梦8默认表名和列名大小写不敏感(CASE_INSENSITIVE=1)
-- 如果在大小写敏感模式下(CASE_INSENSITIVE=0)，表名和列名需使用双引号包裹大写名称

-- 创建序列（替代MySQL的AUTO_INCREMENT，如果使用IDENTITY则不需要序列）
-- CREATE SEQUENCE seq_sys_user START WITH 1 INCREMENT BY 1;

-- 启用审计（可选）
-- SP_SET_ENABLE_AUDIT(1);

-- ============================================================
-- 初始化数据
-- ============================================================
INSERT INTO sys_role (role_name, role_code, description) VALUES
('学生', 'ROLE_STUDENT', '普通学生用户');
INSERT INTO sys_role (role_name, role_code, description) VALUES
('自习室管理员', 'ROLE_ROOM_ADMIN', '自习室区域管理员');
INSERT INTO sys_role (role_name, role_code, description) VALUES
('系统管理员', 'ROLE_SYSTEM_ADMIN', '系统超级管理员');

COMMIT;
