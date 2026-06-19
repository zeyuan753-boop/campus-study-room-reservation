-- ============================================================
-- 校园自习室预约系统 (CSRS) — MySQL 8.0 DDL 建表脚本
-- 版本: V1.0
-- 目标数据库: MySQL 8.0.36
-- 字符集: utf8mb4
-- 排序规则: utf8mb4_unicode_ci
-- 创建日期: 2026-06-12
-- ============================================================

-- 创建数据库
CREATE DATABASE IF NOT EXISTS csrs
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_unicode_ci;

USE csrs;

-- ============================================================
-- 1. 用户相关表
-- ============================================================

-- 1.1 用户表 (sys_user)
DROP TABLE IF EXISTS sys_user;
CREATE TABLE sys_user (
    id            BIGINT          NOT NULL AUTO_INCREMENT  COMMENT '主键ID',
    student_id    VARCHAR(20)     NOT NULL                 COMMENT '学号/工号，唯一标识',
    username      VARCHAR(50)     NOT NULL                 COMMENT '用户名',
    password_hash VARCHAR(255)    NOT NULL                 COMMENT 'BCrypt加密密码',
    real_name     VARCHAR(50)     NOT NULL                 COMMENT '真实姓名',
    phone         VARCHAR(20)     NOT NULL                 COMMENT '手机号',
    email         VARCHAR(100)    DEFAULT NULL             COMMENT '邮箱',
    department    VARCHAR(100)    DEFAULT NULL             COMMENT '院系/部门',
    class_name    VARCHAR(50)     DEFAULT NULL             COMMENT '班级',
    role          TINYINT         NOT NULL DEFAULT 1       COMMENT '角色: 1学生 2自习室管理员 3系统管理员',
    status        TINYINT         NOT NULL DEFAULT 1       COMMENT '状态: 1启用 0禁用 2冻结',
    credit_score  INT             NOT NULL DEFAULT 100     COMMENT '信用分，初始100',
    created_at    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_student_id (student_id),
    UNIQUE KEY uk_phone (phone),
    INDEX idx_department (department),
    INDEX idx_status (status),
    INDEX idx_credit_score (credit_score)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='系统用户表';

-- 1.2 角色表 (sys_role)
DROP TABLE IF EXISTS sys_role;
CREATE TABLE sys_role (
    id            BIGINT          NOT NULL AUTO_INCREMENT  COMMENT '主键ID',
    role_name     VARCHAR(50)     NOT NULL                 COMMENT '角色名称',
    role_code     VARCHAR(50)     NOT NULL                 COMMENT '角色编码 ROLE_STUDENT/ROLE_ADMIN/ROLE_SUPER',
    description   VARCHAR(200)    DEFAULT NULL             COMMENT '角色描述',
    created_at    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_role_code (role_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='系统角色表';

-- 1.3 用户角色关联表 (sys_user_role)
DROP TABLE IF EXISTS sys_user_role;
CREATE TABLE sys_user_role (
    id            BIGINT          NOT NULL AUTO_INCREMENT  COMMENT '主键ID',
    user_id       BIGINT          NOT NULL                 COMMENT '用户ID',
    role_id       BIGINT          NOT NULL                 COMMENT '角色ID',
    created_at    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_role (user_id, role_id),
    INDEX idx_user_id (user_id),
    INDEX idx_role_id (role_id),
    CONSTRAINT fk_ur_user FOREIGN KEY (user_id) REFERENCES sys_user(id) ON DELETE CASCADE,
    CONSTRAINT fk_ur_role FOREIGN KEY (role_id) REFERENCES sys_role(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户角色关联表';

-- 1.4 信用记录表 (credit_log)
DROP TABLE IF EXISTS credit_log;
CREATE TABLE credit_log (
    id              BIGINT          NOT NULL AUTO_INCREMENT  COMMENT '主键ID',
    user_id         BIGINT          NOT NULL                 COMMENT '用户ID',
    change_amount   INT             NOT NULL                 COMMENT '变动分值（正数加分，负数扣分）',
    reason          VARCHAR(255)    NOT NULL                 COMMENT '变动原因',
    related_type    VARCHAR(50)     DEFAULT NULL             COMMENT '关联业务类型: RESERVATION/VIOLATION/APPEAL',
    related_id      BIGINT          DEFAULT NULL             COMMENT '关联业务ID',
    before_score    INT             NOT NULL                 COMMENT '变动前分数',
    after_score     INT             NOT NULL                 COMMENT '变动后分数',
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    INDEX idx_user_id (user_id),
    INDEX idx_created_at (created_at),
    INDEX idx_related (related_type, related_id),
    CONSTRAINT fk_cl_user FOREIGN KEY (user_id) REFERENCES sys_user(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='信用积分变动记录表';

-- ============================================================
-- 2. 自习室相关表
-- ============================================================

-- 2.1 自习室表 (study_room)
DROP TABLE IF EXISTS study_room;
CREATE TABLE study_room (
    id              BIGINT          NOT NULL AUTO_INCREMENT  COMMENT '主键ID',
    name            VARCHAR(100)    NOT NULL                 COMMENT '自习室名称',
    campus          VARCHAR(50)     NOT NULL                 COMMENT '所属校区',
    building        VARCHAR(50)     NOT NULL                 COMMENT '所属楼栋',
    floor           INT             NOT NULL                 COMMENT '楼层',
    total_seats     INT             NOT NULL DEFAULT 0       COMMENT '总座位数',
    available_seats INT             NOT NULL DEFAULT 0       COMMENT '当前可用座位数',
    status          TINYINT         NOT NULL DEFAULT 1       COMMENT '状态: 1开放 2关闭 3维护中',
    facilities      JSON            DEFAULT NULL             COMMENT '设施列表: ["WIFI","AC","POWER"]',
    description     VARCHAR(500)    DEFAULT NULL             COMMENT '自习室描述',
    longitude       DECIMAL(10,7)   DEFAULT NULL             COMMENT '经度',
    latitude        DECIMAL(10,7)   DEFAULT NULL             COMMENT '纬度',
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    INDEX idx_campus (campus),
    INDEX idx_building (building),
    INDEX idx_status (status),
    INDEX idx_campus_building (campus, building)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='自习室表';

-- 2.2 座位表 (seat)
DROP TABLE IF EXISTS seat;
CREATE TABLE seat (
    id              BIGINT          NOT NULL AUTO_INCREMENT  COMMENT '主键ID',
    room_id         BIGINT          NOT NULL                 COMMENT '所属自习室ID',
    seat_number     VARCHAR(20)     NOT NULL                 COMMENT '座位编号，如 A-3-05',
    seat_row        INT             NOT NULL                 COMMENT '排号',
    seat_column     INT             NOT NULL                 COMMENT '列号',
    status          TINYINT         NOT NULL DEFAULT 1       COMMENT '状态: 1空闲 2已预约 3使用中 4维护',
    qr_code         VARCHAR(255)    DEFAULT NULL             COMMENT '座位唯一二维码签名',
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_room_seat_number (room_id, seat_number),
    INDEX idx_room_id (room_id),
    INDEX idx_status (status),
    CONSTRAINT fk_seat_room FOREIGN KEY (room_id) REFERENCES study_room(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='座位表';

-- 2.3 开放时间表 (open_schedule)
DROP TABLE IF EXISTS open_schedule;
CREATE TABLE open_schedule (
    id              BIGINT          NOT NULL AUTO_INCREMENT  COMMENT '主键ID',
    room_id         BIGINT          NOT NULL                 COMMENT '自习室ID',
    day_of_week     TINYINT         NOT NULL                 COMMENT '星期几: 1周一 2周二 ... 7周日',
    open_time       TIME            NOT NULL                 COMMENT '开放时间',
    close_time      TIME            NOT NULL                 COMMENT '关闭时间',
    effective_date  DATE            NOT NULL                 COMMENT '生效日期',
    expiry_date     DATE            DEFAULT NULL             COMMENT '失效日期（NULL表示永久有效）',
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    INDEX idx_room_id (room_id),
    INDEX idx_day (day_of_week),
    INDEX idx_effective (effective_date, expiry_date),
    CONSTRAINT fk_os_room FOREIGN KEY (room_id) REFERENCES study_room(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='自习室开放时间表';

-- ============================================================
-- 3. 预约相关表
-- ============================================================

-- 3.1 预约表 (reservation)
DROP TABLE IF EXISTS reservation;
CREATE TABLE reservation (
    id                  BIGINT          NOT NULL AUTO_INCREMENT  COMMENT '主键ID',
    user_id             BIGINT          NOT NULL                 COMMENT '预约用户ID',
    room_id             BIGINT          NOT NULL                 COMMENT '自习室ID',
    seat_id             BIGINT          NOT NULL                 COMMENT '座位ID',
    reservation_date    DATE            NOT NULL                 COMMENT '预约日期',
    start_time          TIME            NOT NULL                 COMMENT '预约开始时间',
    end_time            TIME            NOT NULL                 COMMENT '预约结束时间',
    status              TINYINT         NOT NULL DEFAULT 0       COMMENT '状态: 0待签到 1已签到 2已完成 3已取消 4NoShow',
    actual_start_time   DATETIME        DEFAULT NULL             COMMENT '实际签到时间',
    actual_end_time     DATETIME        DEFAULT NULL             COMMENT '实际签退时间',
    cancel_time         DATETIME        DEFAULT NULL             COMMENT '取消时间',
    cancel_reason       VARCHAR(500)    DEFAULT NULL             COMMENT '取消原因',
    created_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    INDEX idx_user_id (user_id),
    INDEX idx_seat_id (seat_id),
    INDEX idx_date (reservation_date),
    INDEX idx_status (status),
    INDEX idx_user_date (user_id, reservation_date),
    INDEX idx_seat_date_time (seat_id, reservation_date, start_time),
    CONSTRAINT fk_resv_user FOREIGN KEY (user_id) REFERENCES sys_user(id) ON DELETE CASCADE,
    CONSTRAINT fk_resv_room FOREIGN KEY (room_id) REFERENCES study_room(id) ON DELETE CASCADE,
    CONSTRAINT fk_resv_seat FOREIGN KEY (seat_id) REFERENCES seat(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='预约记录表';

-- 3.2 等待队列表 (waiting_queue)
DROP TABLE IF EXISTS waiting_queue;
CREATE TABLE waiting_queue (
    id              BIGINT          NOT NULL AUTO_INCREMENT  COMMENT '主键ID',
    user_id         BIGINT          NOT NULL                 COMMENT '用户ID',
    room_id         BIGINT          NOT NULL                 COMMENT '自习室ID',
    seat_id         BIGINT          NOT NULL                 COMMENT '期望座位ID',
    target_date     DATE            NOT NULL                 COMMENT '目标日期',
    start_time      TIME            NOT NULL                 COMMENT '期望开始时间',
    end_time        TIME            NOT NULL                 COMMENT '期望结束时间',
    status          TINYINT         NOT NULL DEFAULT 1       COMMENT '状态: 1等待中 2已通知 3已过期 4已取消',
    notified_at     DATETIME        DEFAULT NULL             COMMENT '通知时间',
    expired_at      DATETIME        DEFAULT NULL             COMMENT '过期时间',
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    INDEX idx_user_id (user_id),
    INDEX idx_seat_date (seat_id, target_date),
    INDEX idx_status (status),
    CONSTRAINT fk_wq_user FOREIGN KEY (user_id) REFERENCES sys_user(id) ON DELETE CASCADE,
    CONSTRAINT fk_wq_room FOREIGN KEY (room_id) REFERENCES study_room(id) ON DELETE CASCADE,
    CONSTRAINT fk_wq_seat FOREIGN KEY (seat_id) REFERENCES seat(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='预约等待队列表';

-- ============================================================
-- 4. 考勤相关表
-- ============================================================

-- 4.1 考勤记录表 (attendance_record)
DROP TABLE IF EXISTS attendance_record;
CREATE TABLE attendance_record (
    id                      BIGINT          NOT NULL AUTO_INCREMENT  COMMENT '主键ID',
    reservation_id          BIGINT          NOT NULL                 COMMENT '关联预约ID',
    user_id                 BIGINT          NOT NULL                 COMMENT '用户ID',
    seat_id                 BIGINT          NOT NULL                 COMMENT '座位ID',
    status                  TINYINT         NOT NULL DEFAULT 0       COMMENT '状态: 0待签到 1已签到 2已完成 3NoShow',
    check_in_time           DATETIME        DEFAULT NULL             COMMENT '签到时间',
    check_in_latitude       DECIMAL(10,7)   DEFAULT NULL             COMMENT '签到纬度',
    check_in_longitude      DECIMAL(10,7)   DEFAULT NULL             COMMENT '签到经度',
    check_in_device         VARCHAR(255)    DEFAULT NULL             COMMENT '签到设备信息',
    check_in_ip             VARCHAR(50)     DEFAULT NULL             COMMENT '签到IP地址',
    check_out_time          DATETIME        DEFAULT NULL             COMMENT '签退时间',
    check_out_latitude      DECIMAL(10,7)   DEFAULT NULL             COMMENT '签退纬度',
    check_out_longitude     DECIMAL(10,7)   DEFAULT NULL             COMMENT '签退经度',
    actual_duration         INT             DEFAULT NULL             COMMENT '实际使用时长（分钟）',
    is_late                 TINYINT         NOT NULL DEFAULT 0       COMMENT '是否迟到: 0否 1是',
    is_early_leave          TINYINT         NOT NULL DEFAULT 0       COMMENT '是否早退: 0否 1是',
    created_at              DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at              DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_reservation (reservation_id),
    INDEX idx_user_id (user_id),
    INDEX idx_status (status),
    INDEX idx_check_in_time (check_in_time),
    INDEX idx_user_date (user_id, created_at),
    CONSTRAINT fk_ar_resv FOREIGN KEY (reservation_id) REFERENCES reservation(id) ON DELETE CASCADE,
    CONSTRAINT fk_ar_user FOREIGN KEY (user_id) REFERENCES sys_user(id) ON DELETE CASCADE,
    CONSTRAINT fk_ar_seat FOREIGN KEY (seat_id) REFERENCES seat(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='考勤记录表';

-- ============================================================
-- 5. 违规相关表
-- ============================================================

-- 5.1 违规记录表 (violation)
DROP TABLE IF EXISTS violation;
CREATE TABLE violation (
    id                  BIGINT          NOT NULL AUTO_INCREMENT  COMMENT '主键ID',
    user_id             BIGINT          NOT NULL                 COMMENT '违规用户ID',
    reservation_id      BIGINT          DEFAULT NULL             COMMENT '关联预约ID',
    violation_type      VARCHAR(50)     NOT NULL                 COMMENT '违规类型: NOSHOW/LATE/EARLY_LEAVE/PROXY/GHOST',
    source              VARCHAR(50)     NOT NULL DEFAULT 'AUTO'  COMMENT '发现来源: AUTO/AI/MANUAL',
    description         VARCHAR(500)    DEFAULT NULL             COMMENT '违规描述',
    credit_deduction    INT             NOT NULL                 COMMENT '扣除信用分',
    status              TINYINT         NOT NULL DEFAULT 0       COMMENT '状态: 0待审核 1已确认 2申诉中 3已驳回',
    ai_anomaly_id       BIGINT          DEFAULT NULL             COMMENT '关联AI异常检测结果ID',
    reviewed_by         BIGINT          DEFAULT NULL             COMMENT '审核人ID',
    reviewed_at         DATETIME        DEFAULT NULL             COMMENT '审核时间',
    review_comment      VARCHAR(500)    DEFAULT NULL             COMMENT '审核意见',
    created_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    INDEX idx_user_id (user_id),
    INDEX idx_type (violation_type),
    INDEX idx_status (status),
    INDEX idx_created_at (created_at),
    CONSTRAINT fk_vl_user FOREIGN KEY (user_id) REFERENCES sys_user(id) ON DELETE CASCADE,
    CONSTRAINT fk_vl_resv FOREIGN KEY (reservation_id) REFERENCES reservation(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='违规记录表';

-- 5.2 申诉表 (appeal)
DROP TABLE IF EXISTS appeal;
CREATE TABLE appeal (
    id                  BIGINT          NOT NULL AUTO_INCREMENT  COMMENT '主键ID',
    violation_id        BIGINT          NOT NULL                 COMMENT '违规记录ID',
    user_id             BIGINT          NOT NULL                 COMMENT '申诉人ID',
    reason              VARCHAR(500)    NOT NULL                 COMMENT '申诉理由',
    evidence_urls       JSON            DEFAULT NULL             COMMENT '证据图片URL列表',
    status              TINYINT         NOT NULL DEFAULT 0       COMMENT '状态: 0待处理 1已通过 2已驳回',
    handled_by          BIGINT          DEFAULT NULL             COMMENT '处理人ID',
    handled_at          DATETIME        DEFAULT NULL             COMMENT '处理时间',
    handler_comment     VARCHAR(500)    DEFAULT NULL             COMMENT '处理意见',
    created_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_violation (violation_id),
    INDEX idx_user_id (user_id),
    CONSTRAINT fk_app_violation FOREIGN KEY (violation_id) REFERENCES violation(id) ON DELETE CASCADE,
    CONSTRAINT fk_app_user FOREIGN KEY (user_id) REFERENCES sys_user(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='违规申诉表';

-- ============================================================
-- 6. 通知相关表
-- ============================================================

-- 6.1 通知表 (notification)
DROP TABLE IF EXISTS notification;
CREATE TABLE notification (
    id              BIGINT          NOT NULL AUTO_INCREMENT  COMMENT '主键ID',
    user_id         BIGINT          NOT NULL                 COMMENT '接收用户ID',
    type            VARCHAR(50)     NOT NULL                 COMMENT '通知类型: REMINDER/VIOLATION/ANNOUNCEMENT/QUEUE',
    channel         VARCHAR(50)     NOT NULL DEFAULT 'PUSH'  COMMENT '通知渠道: PUSH/SMS/EMAIL',
    title           VARCHAR(200)    NOT NULL                 COMMENT '通知标题',
    content         TEXT            NOT NULL                 COMMENT '通知内容',
    status          TINYINT         NOT NULL DEFAULT 0       COMMENT '状态: 0待发送 1已发送 2已读 3失败',
    related_type    VARCHAR(50)     DEFAULT NULL             COMMENT '关联业务类型',
    related_id      BIGINT          DEFAULT NULL             COMMENT '关联业务ID',
    sent_at         DATETIME        DEFAULT NULL             COMMENT '发送时间',
    read_at         DATETIME        DEFAULT NULL             COMMENT '阅读时间',
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    INDEX idx_user_id (user_id),
    INDEX idx_status (status),
    INDEX idx_type (type),
    CONSTRAINT fk_notif_user FOREIGN KEY (user_id) REFERENCES sys_user(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='通知记录表';

-- ============================================================
-- 7. AI相关表
-- ============================================================

-- 7.1 用户行为表 (user_behavior) — AI推荐数据源
DROP TABLE IF EXISTS user_behavior;
CREATE TABLE user_behavior (
    id              BIGINT          NOT NULL AUTO_INCREMENT  COMMENT '主键ID',
    user_id         BIGINT          NOT NULL                 COMMENT '用户ID',
    behavior_type   VARCHAR(50)     NOT NULL                 COMMENT '行为类型: VIEW/CLICK/RESERVE/CANCEL',
    target_type     VARCHAR(50)     NOT NULL                 COMMENT '目标类型: ROOM/SEAT/RECOMMEND',
    target_id       BIGINT          NOT NULL                 COMMENT '目标ID',
    session_id      VARCHAR(100)    DEFAULT NULL             COMMENT '会话标识',
    device_info     VARCHAR(500)    DEFAULT NULL             COMMENT '设备信息',
    ip_address      VARCHAR(50)     DEFAULT NULL             COMMENT 'IP地址',
    duration_ms     BIGINT          DEFAULT NULL             COMMENT '页面停留时长(毫秒)',
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    INDEX idx_user_id (user_id),
    INDEX idx_behavior_type (behavior_type),
    INDEX idx_created_at (created_at),
    INDEX idx_user_behavior (user_id, behavior_type, created_at),
    CONSTRAINT fk_ub_user FOREIGN KEY (user_id) REFERENCES sys_user(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户行为埋点表（AI推荐数据源）';

-- 7.2 推荐记录表 (recommend_log)
DROP TABLE IF EXISTS recommend_log;
CREATE TABLE recommend_log (
    id                  BIGINT          NOT NULL AUTO_INCREMENT  COMMENT '主键ID',
    user_id             BIGINT          NOT NULL                 COMMENT '用户ID',
    strategy            VARCHAR(50)     NOT NULL                 COMMENT '推荐策略: COLLABORATIVE/COLD_START/HYBRID',
    request_context     JSON            DEFAULT NULL             COMMENT '请求上下文: {lat, lng, time, filters}',
    results             JSON            NOT NULL                 COMMENT '推荐结果列表: [{roomId, score, reasons}]',
    clicked_item_id     BIGINT          DEFAULT NULL             COMMENT '用户点击的推荐项ID',
    clicked_item_type   VARCHAR(50)     DEFAULT NULL             COMMENT '用户点击的推荐项类型: ROOM/SEAT',
    conversion          TINYINT         NOT NULL DEFAULT 0       COMMENT '是否转化: 0未转化 1已预约',
    response_time_ms    INT             NOT NULL                 COMMENT '推荐接口响应时间(毫秒)',
    created_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    INDEX idx_user_id (user_id),
    INDEX idx_strategy (strategy),
    INDEX idx_created_at (created_at),
    INDEX idx_conversion (conversion),
    CONSTRAINT fk_rl_user FOREIGN KEY (user_id) REFERENCES sys_user(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='AI推荐记录表';

-- 7.3 用户画像表 (user_profile)
DROP TABLE IF EXISTS user_profile;
CREATE TABLE user_profile (
    id                      BIGINT          NOT NULL AUTO_INCREMENT  COMMENT '主键ID',
    user_id                 BIGINT          NOT NULL                 COMMENT '用户ID',
    preferred_campus        VARCHAR(50)     DEFAULT NULL             COMMENT '偏好校区',
    preferred_facilities    JSON            DEFAULT NULL             COMMENT '偏好设施: ["WIFI","AC"]',
    avg_duration            INT             DEFAULT NULL             COMMENT '平均使用时长(分钟)',
    peak_hours              JSON            DEFAULT NULL             COMMENT '高峰时段: [8,9,14,15]',
    total_reservations      INT             NOT NULL DEFAULT 0       COMMENT '历史总预约次数',
    total_completed         INT             NOT NULL DEFAULT 0       COMMENT '历史完成次数',
    similarity_vector       JSON            DEFAULT NULL             COMMENT '协同过滤相似度向量',
    is_cold_start           TINYINT         NOT NULL DEFAULT 1       COMMENT '是否冷启动: 0否 1是',
    updated_at              DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_user (user_id),
    INDEX idx_cold_start (is_cold_start),
    CONSTRAINT fk_up_user FOREIGN KEY (user_id) REFERENCES sys_user(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户画像表（AI推荐）';

-- 7.4 异常检测结果表 (anomaly_result)
DROP TABLE IF EXISTS anomaly_result;
CREATE TABLE anomaly_result (
    id                      BIGINT          NOT NULL AUTO_INCREMENT  COMMENT '主键ID',
    user_id                 BIGINT          NOT NULL                 COMMENT '用户ID',
    anomaly_score           DECIMAL(5,4)    NOT NULL                 COMMENT '异常分数 0.0000~1.0000',
    anomaly_type            VARCHAR(50)     DEFAULT NULL             COMMENT '异常类型: PROXY/GHOST/ABNORMAL_SCHEDULE/CREDIT_DECLINE',
    feature_vector          JSON            DEFAULT NULL             COMMENT '12维特征向量',
    feature_contributions   JSON            DEFAULT NULL             COMMENT '各特征对异常分数的贡献度',
    status                  TINYINT         NOT NULL DEFAULT 0       COMMENT '状态: 0未处理 1已确认 2已驳回 3已忽略',
    detected_at             DATETIME        NOT NULL                 COMMENT '检测时间',
    reviewed_by             BIGINT          DEFAULT NULL             COMMENT '审核人ID',
    reviewed_at             DATETIME        DEFAULT NULL             COMMENT '审核时间',
    review_result           VARCHAR(50)     DEFAULT NULL             COMMENT '审核结果: CONFIRMED/DISMISSED/IGNORED',
    created_at              DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    INDEX idx_user_id (user_id),
    INDEX idx_anomaly_score (anomaly_score),
    INDEX idx_detected_at (detected_at),
    INDEX idx_status (status),
    INDEX idx_type_score (anomaly_type, anomaly_score),
    CONSTRAINT fk_anr_user FOREIGN KEY (user_id) REFERENCES sys_user(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='AI异常检测结果表';

-- ============================================================
-- 8. 统计相关表
-- ============================================================

-- 8.1 每日统计汇总表 (stat_daily_summary)
DROP TABLE IF EXISTS stat_daily_summary;
CREATE TABLE stat_daily_summary (
    id                      BIGINT          NOT NULL AUTO_INCREMENT  COMMENT '主键ID',
    stat_date               DATE            NOT NULL                 COMMENT '统计日期',
    stat_scope              VARCHAR(50)     NOT NULL DEFAULT 'GLOBAL' COMMENT '统计范围: PERSONAL/AREA/GLOBAL',
    scope_id                BIGINT          DEFAULT NULL             COMMENT '范围ID（个人userId或区域roomId）',
    total_reservations      INT             NOT NULL DEFAULT 0       COMMENT '总预约数',
    total_checkins          INT             NOT NULL DEFAULT 0       COMMENT '总签到数',
    total_noshows           INT             NOT NULL DEFAULT 0       COMMENT '总NoShow数',
    avg_occupancy_rate      DECIMAL(5,2)    DEFAULT NULL             COMMENT '平均座位利用率(%)',
    peak_hour               INT             DEFAULT NULL             COMMENT '高峰时段(0-23)',
    peak_room_id            BIGINT          DEFAULT NULL             COMMENT '最热门自习室ID',
    total_violations        INT             NOT NULL DEFAULT 0       COMMENT '总违规数',
    created_at              DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_date_scope (stat_date, stat_scope, scope_id),
    INDEX idx_stat_date (stat_date),
    INDEX idx_scope (stat_scope, scope_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='每日统计汇总表';

-- ============================================================
-- 索引优化汇总
-- ============================================================
-- 核心查询索引:
-- 1. reservation: idx_user_date, idx_seat_date_time (预约冲突检测高频查询)
-- 2. attendance_record: idx_user_date (用户考勤查询)
-- 3. seat: idx_room_id + idx_status (座位状态查询, Redis缓存配合使用)
-- 4. user_behavior: idx_user_behavior (AI推荐数据拉取)
-- 5. anomaly_result: idx_type_score (异常结果分类查询)

-- ============================================================
-- 初始化数据: 角色
-- ============================================================
INSERT INTO sys_role (role_name, role_code, description) VALUES
('学生', 'ROLE_STUDENT', '普通学生用户'),
('自习室管理员', 'ROLE_ROOM_ADMIN', '自习室区域管理员'),
('系统管理员', 'ROLE_SYSTEM_ADMIN', '系统超级管理员');

-- ============================================================
-- 初始化数据: 测试管理员
-- 密码: admin123 (BCrypt加密)
-- ============================================================
INSERT INTO sys_user (student_id, username, password_hash, real_name, phone, role, status)
VALUES ('admin001', 'admin', '$2a$12$LJ3m4ys3GZfnYMz8kVsKaOejHqTU6BqXC8VGNJzTtEmXqPLFzXCeS',
        '系统管理员', '13800000000', 3, 1);

-- 管理员角色关联
INSERT INTO sys_user_role (user_id, role_id) VALUES (1, 3);
