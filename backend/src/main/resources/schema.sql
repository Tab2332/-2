-- ============================================================
-- 电脑租赁系统数据库表结构（MySQL 8.0，字符集 utf8mb4）
-- 应用启动时由 spring.sql.init 自动执行，全部使用 IF NOT EXISTS 保证幂等
-- ============================================================

CREATE TABLE IF NOT EXISTS `sys_user` (
    `id`              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '用户ID',
    `username`        VARCHAR(50)  NOT NULL COMMENT '登录用户名',
    `password`        VARCHAR(100) NOT NULL COMMENT 'BCrypt 加密密码',
    `nickname`        VARCHAR(50)  DEFAULT NULL COMMENT '昵称',
    `phone`           VARCHAR(20)  DEFAULT NULL COMMENT '手机号',
    `email`           VARCHAR(100) DEFAULT NULL COMMENT '邮箱',
    `avatar`          VARCHAR(50)  DEFAULT 'robot' COMMENT '预设头像标识',
    `gender`          TINYINT      NOT NULL DEFAULT 0 COMMENT '性别：0未知 1男 2女',
    `role`            VARCHAR(20)  NOT NULL DEFAULT 'USER' COMMENT '角色：USER / ADMIN',
    `status`          TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：1正常 0禁用',
    `last_login_time` DATETIME     DEFAULT NULL COMMENT '最近登录时间',
    `create_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '注册时间',
    `update_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_username` (`username`),
    KEY `idx_user_role` (`role`),
    KEY `idx_user_create_time` (`create_time`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '用户表';

CREATE TABLE IF NOT EXISTS `computer_category` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '分类ID',
    `name`        VARCHAR(50)  NOT NULL COMMENT '分类名称',
    `icon`        VARCHAR(20)  DEFAULT '💻' COMMENT '分类图标',
    `description` VARCHAR(255) DEFAULT NULL COMMENT '分类描述',
    `sort`        INT          NOT NULL DEFAULT 0 COMMENT '排序值，越小越靠前',
    `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_category_name` (`name`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '电脑分类表';

CREATE TABLE IF NOT EXISTS `computer` (
    `id`             BIGINT        NOT NULL AUTO_INCREMENT COMMENT '电脑ID',
    `name`           VARCHAR(100)  NOT NULL COMMENT '电脑名称',
    `brand`          VARCHAR(50)   NOT NULL COMMENT '品牌',
    `model`          VARCHAR(100)  DEFAULT NULL COMMENT '型号',
    `category_id`    BIGINT        NOT NULL COMMENT '分类ID',
    `cpu`            VARCHAR(100)  DEFAULT NULL COMMENT '处理器',
    `gpu`            VARCHAR(100)  DEFAULT NULL COMMENT '显卡',
    `ram`            VARCHAR(50)   DEFAULT NULL COMMENT '内存',
    `storage`        VARCHAR(100)  DEFAULT NULL COMMENT '存储',
    `screen`         VARCHAR(100)  DEFAULT NULL COMMENT '屏幕',
    `os`             VARCHAR(50)   DEFAULT NULL COMMENT '操作系统',
    `description`    TEXT          COMMENT '详细介绍',
    `image`          VARCHAR(255)  DEFAULT '/images/pc-01.svg' COMMENT '展示图片',
    `daily_rent`     DECIMAL(10,2) NOT NULL COMMENT '日租金（元/天）',
    `deposit`        DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '押金（元）',
    `original_price` DECIMAL(10,2) DEFAULT NULL COMMENT '市场参考价（元）',
    `tags`           VARCHAR(255)  DEFAULT NULL COMMENT '标签，逗号分隔',
    `status`         TINYINT       NOT NULL DEFAULT 1 COMMENT '状态：1上架 0下架',
    `rent_count`     INT           NOT NULL DEFAULT 0 COMMENT '累计租赁次数',
    `view_count`     INT           NOT NULL DEFAULT 0 COMMENT '浏览次数',
    `rating`         DECIMAL(2,1)  NOT NULL DEFAULT 5.0 COMMENT '综合评分',
    `review_count`   INT           NOT NULL DEFAULT 0 COMMENT '评价数量',
    `create_time`    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_computer_category` (`category_id`),
    KEY `idx_computer_status` (`status`),
    KEY `idx_computer_price` (`daily_rent`),
    KEY `idx_computer_rent_count` (`rent_count`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '电脑信息表';

CREATE TABLE IF NOT EXISTS `computer_stock` (
    `id`          BIGINT   NOT NULL AUTO_INCREMENT COMMENT '库存ID',
    `computer_id` BIGINT   NOT NULL COMMENT '电脑ID',
    `total`       INT      NOT NULL DEFAULT 0 COMMENT '总库存',
    `available`   INT      NOT NULL DEFAULT 0 COMMENT '可租数量',
    `rented`      INT      NOT NULL DEFAULT 0 COMMENT '已租出数量',
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_stock_computer` (`computer_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '电脑库存表';

CREATE TABLE IF NOT EXISTS `rental_order` (
    `id`                BIGINT        NOT NULL AUTO_INCREMENT COMMENT '订单ID',
    `order_no`          VARCHAR(32)   NOT NULL COMMENT '订单编号',
    `user_id`           BIGINT        NOT NULL COMMENT '下单用户ID',
    `computer_id`       BIGINT        NOT NULL COMMENT '电脑ID',
    `computer_name`     VARCHAR(100)  NOT NULL COMMENT '电脑名称（快照）',
    `computer_image`    VARCHAR(255)  DEFAULT NULL COMMENT '电脑图片（快照）',
    `daily_rent`        DECIMAL(10,2) NOT NULL COMMENT '日租金（快照）',
    `deposit`           DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '单台押金（快照）',
    `days`              INT           NOT NULL COMMENT '租赁天数',
    `start_date`        DATE          NOT NULL COMMENT '起租日期',
    `end_date`          DATE          NOT NULL COMMENT '应还日期',
    `rent_amount`       DECIMAL(10,2) NOT NULL COMMENT '租金总额',
    `deposit_amount`    DECIMAL(10,2) NOT NULL COMMENT '押金总额',
    `total_amount`      DECIMAL(10,2) NOT NULL COMMENT '首付总额（租金+押金）',
    `renew_amount`      DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '续租追加租金',
    `renew_count`       INT           NOT NULL DEFAULT 0 COMMENT '续租次数',
    `receiver_name`     VARCHAR(50)   NOT NULL COMMENT '收货人',
    `receiver_phone`    VARCHAR(20)   NOT NULL COMMENT '收货电话',
    `receiver_address`  VARCHAR(255)  NOT NULL COMMENT '收货地址',
    `remark`            VARCHAR(255)  DEFAULT NULL COMMENT '下单备注',
    `status`            TINYINT       NOT NULL DEFAULT 0 COMMENT '状态：0待支付 1待审核 2租赁中 3待归还 4已完成 5已取消 6已拒绝',
    `reject_reason`     VARCHAR(255)  DEFAULT NULL COMMENT '审核拒绝原因',
    `cancel_reason`     VARCHAR(255)  DEFAULT NULL COMMENT '取消原因',
    `pay_time`          DATETIME      DEFAULT NULL COMMENT '支付完成时间',
    `approve_time`      DATETIME      DEFAULT NULL COMMENT '审核通过时间',
    `return_apply_time` DATETIME      DEFAULT NULL COMMENT '申请归还时间',
    `finish_time`       DATETIME      DEFAULT NULL COMMENT '订单完成时间',
    `cancel_time`       DATETIME      DEFAULT NULL COMMENT '取消/拒绝时间',
    `create_time`       DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '下单时间',
    `update_time`       DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_order_no` (`order_no`),
    KEY `idx_order_user` (`user_id`),
    KEY `idx_order_computer` (`computer_id`),
    KEY `idx_order_status` (`status`),
    KEY `idx_order_create_time` (`create_time`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '租赁订单表';

CREATE TABLE IF NOT EXISTS `payment_record` (
    `id`          BIGINT        NOT NULL AUTO_INCREMENT COMMENT '支付记录ID',
    `payment_no`  VARCHAR(32)   NOT NULL COMMENT '支付单号',
    `order_id`    BIGINT        NOT NULL COMMENT '订单ID',
    `order_no`    VARCHAR(32)   NOT NULL COMMENT '订单编号',
    `user_id`     BIGINT        NOT NULL COMMENT '用户ID',
    `amount`      DECIMAL(10,2) NOT NULL COMMENT '金额（元）',
    `biz_type`    TINYINT       NOT NULL COMMENT '业务类型：1订单支付 2续租支付 3退款',
    `pay_type`    VARCHAR(20)   DEFAULT NULL COMMENT '支付方式：ALIPAY / WECHAT',
    `status`      TINYINT       NOT NULL DEFAULT 0 COMMENT '状态：0待支付 1成功 2已关闭',
    `trade_no`    VARCHAR(64)   DEFAULT NULL COMMENT '模拟第三方交易号',
    `extend_days` INT           NOT NULL DEFAULT 0 COMMENT '续租天数（仅续租支付）',
    `remark`      VARCHAR(255)  DEFAULT NULL COMMENT '备注',
    `create_time` DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `pay_time`    DATETIME      DEFAULT NULL COMMENT '支付/退款完成时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_payment_no` (`payment_no`),
    KEY `idx_payment_order` (`order_id`),
    KEY `idx_payment_user` (`user_id`),
    KEY `idx_payment_pay_time` (`pay_time`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '支付记录表';

CREATE TABLE IF NOT EXISTS `return_record` (
    `id`                 BIGINT        NOT NULL AUTO_INCREMENT COMMENT '归还记录ID',
    `order_id`           BIGINT        NOT NULL COMMENT '订单ID',
    `order_no`           VARCHAR(32)   NOT NULL COMMENT '订单编号',
    `user_id`            BIGINT        NOT NULL COMMENT '用户ID',
    `computer_id`        BIGINT        NOT NULL COMMENT '电脑ID',
    `computer_name`      VARCHAR(100)  DEFAULT NULL COMMENT '电脑名称（快照）',
    `apply_time`         DATETIME      NOT NULL COMMENT '用户申请归还时间',
    `finish_time`        DATETIME      DEFAULT NULL COMMENT '验收完成时间',
    `actual_return_date` DATE          DEFAULT NULL COMMENT '实际归还日期',
    `overdue_days`       INT           NOT NULL DEFAULT 0 COMMENT '逾期天数',
    `overdue_fee`        DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '逾期费用',
    `damage_fee`         DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '损坏赔偿费用',
    `deduct_amount`      DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '押金扣减合计',
    `refund_amount`      DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '实际退还押金',
    `extra_fee`          DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '押金不足需补缴金额',
    `inspect_note`       VARCHAR(500)  DEFAULT NULL COMMENT '验收说明',
    `inspector`          VARCHAR(50)   DEFAULT NULL COMMENT '验收人',
    `status`             TINYINT       NOT NULL DEFAULT 0 COMMENT '状态：0待验收 1已完成',
    `create_time`        DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_return_order` (`order_id`),
    KEY `idx_return_user` (`user_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '归还记录表';

CREATE TABLE IF NOT EXISTS `review` (
    `id`          BIGINT        NOT NULL AUTO_INCREMENT COMMENT '评价ID',
    `order_id`    BIGINT        NOT NULL COMMENT '订单ID',
    `user_id`     BIGINT        NOT NULL COMMENT '用户ID',
    `computer_id` BIGINT        NOT NULL COMMENT '电脑ID',
    `rating`      TINYINT       NOT NULL COMMENT '评分 1-5',
    `content`     VARCHAR(1000) NOT NULL COMMENT '评价内容',
    `reply`       VARCHAR(500)  DEFAULT NULL COMMENT '管理员回复',
    `reply_time`  DATETIME      DEFAULT NULL COMMENT '回复时间',
    `create_time` DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '评价时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_review_order` (`order_id`),
    KEY `idx_review_computer` (`computer_id`),
    KEY `idx_review_user` (`user_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '订单评价表';

CREATE TABLE IF NOT EXISTS `maintenance_record` (
    `id`            BIGINT        NOT NULL AUTO_INCREMENT COMMENT '维护记录ID',
    `computer_id`   BIGINT        NOT NULL COMMENT '电脑ID',
    `computer_name` VARCHAR(100)  DEFAULT NULL COMMENT '电脑名称（快照）',
    `type`          TINYINT       NOT NULL DEFAULT 1 COMMENT '类型：1定期保养 2故障维修 3清洁消毒',
    `title`         VARCHAR(100)  NOT NULL COMMENT '维护主题',
    `description`   VARCHAR(500)  DEFAULT NULL COMMENT '维护说明',
    `cost`          DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '维护费用',
    `status`        TINYINT       NOT NULL DEFAULT 0 COMMENT '状态：0处理中 1已完成',
    `handler`       VARCHAR(50)   DEFAULT NULL COMMENT '处理人',
    `start_time`    DATETIME      NOT NULL COMMENT '开始时间',
    `finish_time`   DATETIME      DEFAULT NULL COMMENT '完成时间',
    `create_time`   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_maintenance_computer` (`computer_id`),
    KEY `idx_maintenance_status` (`status`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '电脑维护记录表';

CREATE TABLE IF NOT EXISTS `service_ticket` (
    `id`           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '工单ID',
    `ticket_no`    VARCHAR(32)  NOT NULL COMMENT '工单编号',
    `user_id`      BIGINT       NOT NULL COMMENT '提交用户ID',
    `order_id`     BIGINT       DEFAULT NULL COMMENT '关联订单ID',
    `order_no`     VARCHAR(32)  DEFAULT NULL COMMENT '关联订单编号',
    `type`         TINYINT      NOT NULL DEFAULT 1 COMMENT '类型：1咨询 2报修 3投诉 4建议',
    `title`        VARCHAR(100) NOT NULL COMMENT '工单标题',
    `status`       TINYINT      NOT NULL DEFAULT 0 COMMENT '状态：0待处理 1已回复 2已关闭',
    `last_message` VARCHAR(255) DEFAULT NULL COMMENT '最近一条消息摘要',
    `last_time`    DATETIME     DEFAULT NULL COMMENT '最近消息时间',
    `create_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_ticket_no` (`ticket_no`),
    KEY `idx_ticket_user` (`user_id`),
    KEY `idx_ticket_status` (`status`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '客服工单表';

CREATE TABLE IF NOT EXISTS `service_message` (
    `id`          BIGINT        NOT NULL AUTO_INCREMENT COMMENT '消息ID',
    `ticket_id`   BIGINT        NOT NULL COMMENT '工单ID',
    `sender_type` TINYINT       NOT NULL COMMENT '发送方：1用户 2客服',
    `sender_id`   BIGINT        NOT NULL COMMENT '发送人ID',
    `content`     VARCHAR(1000) NOT NULL COMMENT '消息内容',
    `create_time` DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '发送时间',
    PRIMARY KEY (`id`),
    KEY `idx_message_ticket` (`ticket_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '客服工单消息表';

CREATE TABLE IF NOT EXISTS `announcement` (
    `id`          BIGINT   NOT NULL AUTO_INCREMENT COMMENT '公告ID',
    `title`       VARCHAR(100) NOT NULL COMMENT '公告标题',
    `content`     TEXT     NOT NULL COMMENT '公告内容',
    `pinned`      TINYINT  NOT NULL DEFAULT 0 COMMENT '是否置顶：1是 0否',
    `status`      TINYINT  NOT NULL DEFAULT 1 COMMENT '状态：1发布 0草稿',
    `view_count`  INT      NOT NULL DEFAULT 0 COMMENT '浏览次数',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_announcement_status` (`status`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '系统公告表';

CREATE TABLE IF NOT EXISTS `faq` (
    `id`          BIGINT        NOT NULL AUTO_INCREMENT COMMENT 'FAQ ID',
    `question`    VARCHAR(200)  NOT NULL COMMENT '问题',
    `answer`      VARCHAR(1000) NOT NULL COMMENT '解答',
    `sort`        INT           NOT NULL DEFAULT 0 COMMENT '排序值',
    `status`      TINYINT       NOT NULL DEFAULT 1 COMMENT '状态：1启用 0停用',
    `create_time` DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '常见问题表';

CREATE TABLE IF NOT EXISTS `computer_favorite` (
    `id`          BIGINT   NOT NULL AUTO_INCREMENT COMMENT '收藏ID',
    `user_id`     BIGINT   NOT NULL COMMENT '用户ID',
    `computer_id` BIGINT   NOT NULL COMMENT '电脑ID',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '收藏时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_favorite_user_computer` (`user_id`, `computer_id`),
    KEY `idx_favorite_computer` (`computer_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '电脑收藏表';
