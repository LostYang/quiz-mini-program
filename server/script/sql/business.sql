-- =============================================================
-- 刷题小程序业务表 DDL（MySQL 8 / utf8mb4）
-- 依据：微信刷题小程序-需求文档.md 10.7 核心数据关系
-- 基座约定：RuoYi-Vue-Plus 5.X（雪花ID非自增、TenantEntity 多租户、BaseEntity 审计字段、del_flag 逻辑删除）
-- =============================================================

-- 培训项目表（特种作业、消防等）
CREATE TABLE `training_project` (
  `id`            bigint       NOT NULL COMMENT '主键ID（雪花ID）',
  `name` varchar(128) NULL COMMENT '培训项目名称',
  `code` varchar(64) NULL COMMENT '项目编码',
  `status` char(1) NULL COMMENT '状态（0正常 1停用）',
  `remark` varchar(500) NULL COMMENT '备注',
  `tenant_id`     bigint       DEFAULT NULL COMMENT '租户编号',
  `create_dept`   bigint       DEFAULT NULL COMMENT '创建部门',
  `create_by`     bigint       DEFAULT NULL COMMENT '创建者',
  `create_time`   datetime     DEFAULT NULL COMMENT '创建时间',
  `update_by`     bigint       DEFAULT NULL COMMENT '更新者',
  `update_time`   datetime     DEFAULT NULL COMMENT '更新时间',
  `del_flag`      char(1)      DEFAULT '0' COMMENT '删除标志（0存在 1删除）',
  PRIMARY KEY (`id`)
  ,UNIQUE KEY `uk_code` (`code`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE utf8mb4_general_ci COMMENT = '培训项目表（特种作业、消防等）';

-- 工种表（低压电工、消防设施操作员等）
CREATE TABLE `work_type` (
  `id`            bigint       NOT NULL COMMENT '主键ID（雪花ID）',
  `project_id` bigint NULL COMMENT '培训项目ID',
  `name` varchar(128) NULL COMMENT '工种名称',
  `code` varchar(64) NULL COMMENT '工种编码',
  `status` char(1) NULL COMMENT '状态（0正常 1停用）',
  `remark` varchar(500) NULL COMMENT '备注',
  `tenant_id`     bigint       DEFAULT NULL COMMENT '租户编号',
  `create_dept`   bigint       DEFAULT NULL COMMENT '创建部门',
  `create_by`     bigint       DEFAULT NULL COMMENT '创建者',
  `create_time`   datetime     DEFAULT NULL COMMENT '创建时间',
  `update_by`     bigint       DEFAULT NULL COMMENT '更新者',
  `update_time`   datetime     DEFAULT NULL COMMENT '更新时间',
  `del_flag`      char(1)      DEFAULT '0' COMMENT '删除标志（0存在 1删除）',
  PRIMARY KEY (`id`)
  ,KEY `idx_project` (`project_id`)
  ,UNIQUE KEY `uk_code` (`code`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE utf8mb4_general_ci COMMENT = '工种表（低压电工、消防设施操作员等）';

-- 科目表（理论、法规、实操理论等）
CREATE TABLE `subject` (
  `id`            bigint       NOT NULL COMMENT '主键ID（雪花ID）',
  `work_type_id` bigint NULL COMMENT '工种ID',
  `name` varchar(128) NULL COMMENT '科目名称',
  `status` char(1) NULL COMMENT '状态（0正常 1停用）',
  `remark` varchar(500) NULL COMMENT '备注',
  `tenant_id`     bigint       DEFAULT NULL COMMENT '租户编号',
  `create_dept`   bigint       DEFAULT NULL COMMENT '创建部门',
  `create_by`     bigint       DEFAULT NULL COMMENT '创建者',
  `create_time`   datetime     DEFAULT NULL COMMENT '创建时间',
  `update_by`     bigint       DEFAULT NULL COMMENT '更新者',
  `update_time`   datetime     DEFAULT NULL COMMENT '更新时间',
  `del_flag`      char(1)      DEFAULT '0' COMMENT '删除标志（0存在 1删除）',
  PRIMARY KEY (`id`)
  ,KEY `idx_work_type` (`work_type_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE utf8mb4_general_ci COMMENT = '科目表（理论、法规、实操理论等）';

-- 课程表（售卖与授权单元：视频+题库）
CREATE TABLE `course` (
  `id`            bigint       NOT NULL COMMENT '主键ID（雪花ID）',
  `work_type_id` bigint NULL COMMENT '所属工种ID',
  `primary_subject_id` bigint NULL COMMENT '主科目ID',
  `name` varchar(200) NULL COMMENT '课程名称',
  `cover` varchar(500) NULL COMMENT '封面图URL',
  `summary` text NULL COMMENT '课程简介',
  `charge_type` varchar(8) NULL COMMENT '收费类型（free免费 paid收费）',
  `price` decimal(10,2) NULL COMMENT '售价（元）',
  `original_price` decimal(10,2) NULL COMMENT '原价（元）',
  `video_count` int NULL COMMENT '视频课时数',
  `total_duration` int NULL COMMENT '视频总时长（秒）',
  `trial_video_count` int NULL COMMENT '免费试看视频数',
  `trial_question_count` int NULL COMMENT '免费试刷题数',
  `status` char(1) NULL COMMENT '状态（0上架 1下架）',
  `tenant_id`     bigint       DEFAULT NULL COMMENT '租户编号',
  `create_dept`   bigint       DEFAULT NULL COMMENT '创建部门',
  `create_by`     bigint       DEFAULT NULL COMMENT '创建者',
  `create_time`   datetime     DEFAULT NULL COMMENT '创建时间',
  `update_by`     bigint       DEFAULT NULL COMMENT '更新者',
  `update_time`   datetime     DEFAULT NULL COMMENT '更新时间',
  `del_flag`      char(1)      DEFAULT '0' COMMENT '删除标志（0存在 1删除）',
  PRIMARY KEY (`id`)
  ,KEY `idx_work_type` (`work_type_id`)
  ,KEY `idx_status` (`status`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE utf8mb4_general_ci COMMENT = '课程表（售卖与授权单元：视频+题库）';

-- 课程视频章节表
CREATE TABLE `course_video_chapter` (
  `id`            bigint       NOT NULL COMMENT '主键ID（雪花ID）',
  `course_id` bigint NULL COMMENT '课程ID',
  `name` varchar(200) NULL COMMENT '章节名称',
  `sort_num` int NULL COMMENT '排序号',
  `status` char(1) NULL COMMENT '状态（0正常 1停用）',
  `tenant_id`     bigint       DEFAULT NULL COMMENT '租户编号',
  `create_dept`   bigint       DEFAULT NULL COMMENT '创建部门',
  `create_by`     bigint       DEFAULT NULL COMMENT '创建者',
  `create_time`   datetime     DEFAULT NULL COMMENT '创建时间',
  `update_by`     bigint       DEFAULT NULL COMMENT '更新者',
  `update_time`   datetime     DEFAULT NULL COMMENT '更新时间',
  `del_flag`      char(1)      DEFAULT '0' COMMENT '删除标志（0存在 1删除）',
  PRIMARY KEY (`id`)
  ,KEY `idx_course` (`course_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE utf8mb4_general_ci COMMENT = '课程视频章节表';

-- 课程视频课时表
CREATE TABLE `course_video` (
  `id`            bigint       NOT NULL COMMENT '主键ID（雪花ID）',
  `course_id` bigint NULL COMMENT '课程ID',
  `chapter_id` bigint NULL COMMENT '章节ID',
  `title` varchar(200) NULL COMMENT '课时标题',
  `cover` varchar(500) NULL COMMENT '封面图URL',
  `duration` int NULL COMMENT '视频时长（秒）',
  `file_url` varchar(500) NULL COMMENT '原始文件地址',
  `hls_url` varchar(500) NULL COMMENT 'HLS播放地址',
  `free_trial` tinyint NULL COMMENT '是否免费试看（0否 1是）',
  `sort_num` int NULL COMMENT '排序号',
  `transcode_status` varchar(16) NULL COMMENT '转码状态（NONE/TRANSCODING/DONE/FAILED）',
  `version` int NULL COMMENT '版本号（内容变更审计）',
  `status` char(1) NULL COMMENT '状态（0正常 1停用）',
  `tenant_id`     bigint       DEFAULT NULL COMMENT '租户编号',
  `create_dept`   bigint       DEFAULT NULL COMMENT '创建部门',
  `create_by`     bigint       DEFAULT NULL COMMENT '创建者',
  `create_time`   datetime     DEFAULT NULL COMMENT '创建时间',
  `update_by`     bigint       DEFAULT NULL COMMENT '更新者',
  `update_time`   datetime     DEFAULT NULL COMMENT '更新时间',
  `del_flag`      char(1)      DEFAULT '0' COMMENT '删除标志（0存在 1删除）',
  PRIMARY KEY (`id`)
  ,KEY `idx_course` (`course_id`)
  ,KEY `idx_chapter` (`chapter_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE utf8mb4_general_ci COMMENT = '课程视频课时表';

-- 章节任务点表（VIDEO视频/PRACTICE练习/EXAM考试）
CREATE TABLE `video_task` (
  `id`            bigint       NOT NULL COMMENT '主键ID（雪花ID）',
  `chapter_id` bigint NULL COMMENT '章节ID',
  `task_type` varchar(16) NULL COMMENT '任务类型（VIDEO/PRACTICE/EXAM）',
  `target_value` varchar(64) NULL COMMENT '目标值（视频ID/题库ID/蓝图ID）',
  `sort_num` int NULL COMMENT '排序号',
  `tenant_id`     bigint       DEFAULT NULL COMMENT '租户编号',
  `create_dept`   bigint       DEFAULT NULL COMMENT '创建部门',
  `create_by`     bigint       DEFAULT NULL COMMENT '创建者',
  `create_time`   datetime     DEFAULT NULL COMMENT '创建时间',
  `update_by`     bigint       DEFAULT NULL COMMENT '更新者',
  `update_time`   datetime     DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`)
  ,KEY `idx_chapter` (`chapter_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE utf8mb4_general_ci COMMENT = '章节任务点表（VIDEO视频/PRACTICE练习/EXAM考试）';

-- 课程-题库绑定表
CREATE TABLE `course_bank` (
  `id`            bigint       NOT NULL COMMENT '主键ID（雪花ID）',
  `course_id` bigint NULL COMMENT '课程ID',
  `bank_id` bigint NULL COMMENT '题库ID',
  `primary_flag` tinyint NULL COMMENT '是否主题库（0否 1是）',
  `tenant_id`     bigint       DEFAULT NULL COMMENT '租户编号',
  `create_dept`   bigint       DEFAULT NULL COMMENT '创建部门',
  `create_by`     bigint       DEFAULT NULL COMMENT '创建者',
  `create_time`   datetime     DEFAULT NULL COMMENT '创建时间',
  `update_by`     bigint       DEFAULT NULL COMMENT '更新者',
  `update_time`   datetime     DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`)
  ,UNIQUE KEY `uk_course_bank` (`course_id`, `bank_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE utf8mb4_general_ci COMMENT = '课程-题库绑定表';

-- 课程授权表（权限核心，end_at为空表示长期有效）
CREATE TABLE `course_enrollment` (
  `id`            bigint       NOT NULL COMMENT '主键ID（雪花ID）',
  `user_id` bigint NULL COMMENT '学员用户ID',
  `course_id` bigint NULL COMMENT '课程ID',
  `order_id` bigint NULL COMMENT '来源订单ID',
  `source` varchar(16) NULL COMMENT '授权来源（PURCHASE在线支付/REDEEM兑换码/MANUAL后台开通/FREE免费开通）',
  `start_at` datetime NULL COMMENT '授权开始时间',
  `end_at` datetime NULL COMMENT '授权结束时间（空=长期有效）',
  `status` varchar(16) NULL COMMENT '状态（ACTIVE有效 REVOKED已回收）',
  `tenant_id`     bigint       DEFAULT NULL COMMENT '租户编号',
  `create_dept`   bigint       DEFAULT NULL COMMENT '创建部门',
  `create_by`     bigint       DEFAULT NULL COMMENT '创建者',
  `create_time`   datetime     DEFAULT NULL COMMENT '创建时间',
  `update_by`     bigint       DEFAULT NULL COMMENT '更新者',
  `update_time`   datetime     DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`)
  ,UNIQUE KEY `uk_user_course` (`user_id`, `course_id`)
  ,KEY `idx_order` (`order_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE utf8mb4_general_ci COMMENT = '课程授权表（权限核心，end_at为空表示长期有效）';

-- 题库表
CREATE TABLE `question_bank` (
  `id`            bigint       NOT NULL COMMENT '主键ID（雪花ID）',
  `subject_id` bigint NULL COMMENT '科目ID',
  `name` varchar(200) NULL COMMENT '题库名称',
  `description` varchar(500) NULL COMMENT '题库描述',
  `status` char(1) NULL COMMENT '状态（0启用 1停用）',
  `tenant_id`     bigint       DEFAULT NULL COMMENT '租户编号',
  `create_dept`   bigint       DEFAULT NULL COMMENT '创建部门',
  `create_by`     bigint       DEFAULT NULL COMMENT '创建者',
  `create_time`   datetime     DEFAULT NULL COMMENT '创建时间',
  `update_by`     bigint       DEFAULT NULL COMMENT '更新者',
  `update_time`   datetime     DEFAULT NULL COMMENT '更新时间',
  `del_flag`      char(1)      DEFAULT '0' COMMENT '删除标志（0存在 1删除）',
  PRIMARY KEY (`id`)
  ,KEY `idx_subject` (`subject_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE utf8mb4_general_ci COMMENT = '题库表';

-- 题库章节/知识点表
CREATE TABLE `question_chapter` (
  `id`            bigint       NOT NULL COMMENT '主键ID（雪花ID）',
  `bank_id` bigint NULL COMMENT '题库ID',
  `parent_id` bigint NULL COMMENT '上级章节ID（0=顶级）',
  `name` varchar(200) NULL COMMENT '章节名称',
  `sort_num` int NULL COMMENT '排序号',
  `tenant_id`     bigint       DEFAULT NULL COMMENT '租户编号',
  `create_dept`   bigint       DEFAULT NULL COMMENT '创建部门',
  `create_by`     bigint       DEFAULT NULL COMMENT '创建者',
  `create_time`   datetime     DEFAULT NULL COMMENT '创建时间',
  `update_by`     bigint       DEFAULT NULL COMMENT '更新者',
  `update_time`   datetime     DEFAULT NULL COMMENT '更新时间',
  `del_flag`      char(1)      DEFAULT '0' COMMENT '删除标志（0存在 1删除）',
  PRIMARY KEY (`id`)
  ,KEY `idx_bank` (`bank_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE utf8mb4_general_ci COMMENT = '题库章节/知识点表';

-- 题目表
CREATE TABLE `question` (
  `id`            bigint       NOT NULL COMMENT '主键ID（雪花ID）',
  `bank_id` bigint NULL COMMENT '题库ID',
  `chapter_id` bigint NULL COMMENT '章节ID',
  `question_type` varchar(16) NULL COMMENT '题型（SINGLE单选/MULTI多选/JUDGE判断/BLANK填空/SHORT简答）',
  `stem` text NULL COMMENT '题干',
  `options_json` json NULL COMMENT '选项JSON',
  `answer_json` json NULL COMMENT '答案JSON',
  `analysis` text NULL COMMENT '解析',
  `difficulty` varchar(8) NULL COMMENT '难度（EASY/NORMAL/HARD）',
  `source` varchar(128) NULL COMMENT '题目来源',
  `status` char(1) NULL COMMENT '状态（0启用 1停用）',
  `version` int NULL COMMENT '版本号',
  `tenant_id`     bigint       DEFAULT NULL COMMENT '租户编号',
  `create_dept`   bigint       DEFAULT NULL COMMENT '创建部门',
  `create_by`     bigint       DEFAULT NULL COMMENT '创建者',
  `create_time`   datetime     DEFAULT NULL COMMENT '创建时间',
  `update_by`     bigint       DEFAULT NULL COMMENT '更新者',
  `update_time`   datetime     DEFAULT NULL COMMENT '更新时间',
  `del_flag`      char(1)      DEFAULT '0' COMMENT '删除标志（0存在 1删除）',
  PRIMARY KEY (`id`)
  ,KEY `idx_bank_chapter` (`bank_id`, `chapter_id`)
  ,KEY `idx_type` (`question_type`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE utf8mb4_general_ci COMMENT = '题目表';

-- 视频学习进度表（断点续看）
CREATE TABLE `learning_progress` (
  `id`            bigint       NOT NULL COMMENT '主键ID（雪花ID）',
  `user_id` bigint NULL COMMENT '学员用户ID',
  `course_id` bigint NULL COMMENT '课程ID',
  `video_id` bigint NULL COMMENT '视频课时ID',
  `last_position_seconds` int NULL COMMENT '最后播放位置（秒）',
  `watched_seconds` int NULL COMMENT '累计观看时长（秒）',
  `completed` tinyint NULL COMMENT '是否完成（0否 1是）',
  `tenant_id`     bigint       DEFAULT NULL COMMENT '租户编号',
  `create_dept`   bigint       DEFAULT NULL COMMENT '创建部门',
  `create_by`     bigint       DEFAULT NULL COMMENT '创建者',
  `create_time`   datetime     DEFAULT NULL COMMENT '创建时间',
  `update_by`     bigint       DEFAULT NULL COMMENT '更新者',
  `update_time`   datetime     DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`)
  ,UNIQUE KEY `uk_user_video` (`user_id`, `video_id`)
  ,KEY `idx_course` (`course_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE utf8mb4_general_ci COMMENT = '视频学习进度表（断点续看）';

-- 学时统计表（按日汇总）
CREATE TABLE `study_record` (
  `id`            bigint       NOT NULL COMMENT '主键ID（雪花ID）',
  `user_id` bigint NULL COMMENT '学员用户ID',
  `course_id` bigint NULL COMMENT '课程ID',
  `video_id` bigint NULL COMMENT '视频课时ID',
  `study_date` date NULL COMMENT '学习日期',
  `duration_seconds` int NULL COMMENT '当日学习时长（秒）',
  `tenant_id`     bigint       DEFAULT NULL COMMENT '租户编号',
  `create_dept`   bigint       DEFAULT NULL COMMENT '创建部门',
  `create_by`     bigint       DEFAULT NULL COMMENT '创建者',
  `create_time`   datetime     DEFAULT NULL COMMENT '创建时间',
  `update_by`     bigint       DEFAULT NULL COMMENT '更新者',
  `update_time`   datetime     DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`)
  ,UNIQUE KEY `uk_user_video_date` (`user_id`, `video_id`, `study_date`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE utf8mb4_general_ci COMMENT = '学时统计表（按日汇总）';

-- 练习会话表
CREATE TABLE `practice_session` (
  `id`            bigint       NOT NULL COMMENT '主键ID（雪花ID）',
  `user_id` bigint NULL COMMENT '学员用户ID',
  `bank_id` bigint NULL COMMENT '题库ID',
  `course_id` bigint NULL COMMENT '课程ID（课程内练习时）',
  `mode` varchar(16) NULL COMMENT '练习模式（ORDER顺序/RANDOM随机/WRONG错题重练）',
  `question_total` int NULL COMMENT '题目总数',
  `current_index` int NULL COMMENT '当前题号',
  `correct_count` int NULL COMMENT '答对数',
  `wrong_count` int NULL COMMENT '答错数',
  `status` varchar(16) NULL COMMENT '状态（IN_PROGRESS进行中/FINISHED已完成）',
  `tenant_id`     bigint       DEFAULT NULL COMMENT '租户编号',
  `create_dept`   bigint       DEFAULT NULL COMMENT '创建部门',
  `create_by`     bigint       DEFAULT NULL COMMENT '创建者',
  `create_time`   datetime     DEFAULT NULL COMMENT '创建时间',
  `update_by`     bigint       DEFAULT NULL COMMENT '更新者',
  `update_time`   datetime     DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`)
  ,KEY `idx_user` (`user_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE utf8mb4_general_ci COMMENT = '练习会话表';

-- 错题本表
CREATE TABLE `wrong_book` (
  `id`            bigint       NOT NULL COMMENT '主键ID（雪花ID）',
  `user_id` bigint NULL COMMENT '学员用户ID',
  `question_id` bigint NULL COMMENT '题目ID',
  `bank_id` bigint NULL COMMENT '题库ID',
  `wrong_count` int NULL COMMENT '累计答错次数',
  `last_wrong_at` datetime NULL COMMENT '最近答错时间',
  `status` varchar(8) NULL COMMENT '状态（0在错题本 1已移除）',
  `tenant_id`     bigint       DEFAULT NULL COMMENT '租户编号',
  `create_dept`   bigint       DEFAULT NULL COMMENT '创建部门',
  `create_by`     bigint       DEFAULT NULL COMMENT '创建者',
  `create_time`   datetime     DEFAULT NULL COMMENT '创建时间',
  `update_by`     bigint       DEFAULT NULL COMMENT '更新者',
  `update_time`   datetime     DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`)
  ,UNIQUE KEY `uk_user_question` (`user_id`, `question_id`)
  ,KEY `idx_bank` (`bank_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE utf8mb4_general_ci COMMENT = '错题本表';

-- 题目收藏表
CREATE TABLE `question_favorite` (
  `id`            bigint       NOT NULL COMMENT '主键ID（雪花ID）',
  `user_id` bigint NULL COMMENT '学员用户ID',
  `question_id` bigint NULL COMMENT '题目ID',
  `bank_id` bigint NULL COMMENT '题库ID',
  `tenant_id`     bigint       DEFAULT NULL COMMENT '租户编号',
  `create_dept`   bigint       DEFAULT NULL COMMENT '创建部门',
  `create_by`     bigint       DEFAULT NULL COMMENT '创建者',
  `create_time`   datetime     DEFAULT NULL COMMENT '创建时间',
  `update_by`     bigint       DEFAULT NULL COMMENT '更新者',
  `update_time`   datetime     DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`)
  ,UNIQUE KEY `uk_user_question` (`user_id`, `question_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE utf8mb4_general_ci COMMENT = '题目收藏表';

-- 模拟考试蓝图表（按真实考试题型/题量/分值/时长组卷）
CREATE TABLE `exam_blueprint` (
  `id`            bigint       NOT NULL COMMENT '主键ID（雪花ID）',
  `course_id` bigint NULL COMMENT '课程ID',
  `name` varchar(200) NULL COMMENT '蓝图名称（如：低压电工作业理论模拟卷）',
  `duration_minutes` int NULL COMMENT '考试时长（分钟）',
  `total_score` int NULL COMMENT '总分',
  `pass_score` int NULL COMMENT '及格分',
  `rules_json` json NULL COMMENT '组卷规则JSON（题型/数量/分值/抽题范围）',
  `status` char(1) NULL COMMENT '状态（0启用 1停用）',
  `tenant_id`     bigint       DEFAULT NULL COMMENT '租户编号',
  `create_dept`   bigint       DEFAULT NULL COMMENT '创建部门',
  `create_by`     bigint       DEFAULT NULL COMMENT '创建者',
  `create_time`   datetime     DEFAULT NULL COMMENT '创建时间',
  `update_by`     bigint       DEFAULT NULL COMMENT '更新者',
  `update_time`   datetime     DEFAULT NULL COMMENT '更新时间',
  `del_flag`      char(1)      DEFAULT '0' COMMENT '删除标志（0存在 1删除）',
  PRIMARY KEY (`id`)
  ,KEY `idx_course` (`course_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE utf8mb4_general_ci COMMENT = '模拟考试蓝图表（按真实考试题型/题量/分值/时长组卷）';

-- 试卷表（蓝图快照）
CREATE TABLE `exam_paper` (
  `id`            bigint       NOT NULL COMMENT '主键ID（雪花ID）',
  `blueprint_id` bigint NULL COMMENT '蓝图ID',
  `course_id` bigint NULL COMMENT '课程ID',
  `title` varchar(200) NULL COMMENT '试卷标题',
  `snapshot_json` json NULL COMMENT '试卷内容快照（题目/选项/答案/分值）',
  `status` char(1) NULL COMMENT '状态（0启用 1停用）',
  `tenant_id`     bigint       DEFAULT NULL COMMENT '租户编号',
  `create_dept`   bigint       DEFAULT NULL COMMENT '创建部门',
  `create_by`     bigint       DEFAULT NULL COMMENT '创建者',
  `create_time`   datetime     DEFAULT NULL COMMENT '创建时间',
  `update_by`     bigint       DEFAULT NULL COMMENT '更新者',
  `update_time`   datetime     DEFAULT NULL COMMENT '更新时间',
  `del_flag`      char(1)      DEFAULT '0' COMMENT '删除标志（0存在 1删除）',
  PRIMARY KEY (`id`)
  ,KEY `idx_blueprint` (`blueprint_id`)
  ,KEY `idx_course` (`course_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE utf8mb4_general_ci COMMENT = '试卷表（蓝图快照）';

-- 考试记录表
CREATE TABLE `exam_attempt` (
  `id`            bigint       NOT NULL COMMENT '主键ID（雪花ID）',
  `paper_id` bigint NULL COMMENT '试卷ID',
  `user_id` bigint NULL COMMENT '学员用户ID',
  `status` varchar(16) NULL COMMENT '状态（IN_PROGRESS作答中/SUBMITTED已交卷/GRADED已判分）',
  `score` int NULL COMMENT '得分',
  `started_at` datetime NULL COMMENT '开始时间',
  `submitted_at` datetime NULL COMMENT '交卷时间',
  `tenant_id`     bigint       DEFAULT NULL COMMENT '租户编号',
  `create_dept`   bigint       DEFAULT NULL COMMENT '创建部门',
  `create_by`     bigint       DEFAULT NULL COMMENT '创建者',
  `create_time`   datetime     DEFAULT NULL COMMENT '创建时间',
  `update_by`     bigint       DEFAULT NULL COMMENT '更新者',
  `update_time`   datetime     DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`)
  ,KEY `idx_paper_user` (`paper_id`, `user_id`)
  ,KEY `idx_user` (`user_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE utf8mb4_general_ci COMMENT = '考试记录表';

-- 订单表（只负责交易；PAID后生成课程授权）
CREATE TABLE `trade_order` (
  `id`            bigint       NOT NULL COMMENT '主键ID（雪花ID）',
  `order_no` varchar(64) NULL COMMENT '订单号',
  `user_id` bigint NULL COMMENT '学员用户ID',
  `course_id` bigint NULL COMMENT '课程ID',
  `amount` decimal(10,2) NULL COMMENT '实付金额（元）',
  `status` varchar(16) NULL COMMENT '状态（PENDING待支付/PAID已支付/CLOSED已关闭）',
  `channel` varchar(16) NULL COMMENT '渠道（WXPAY微信虚拟支付/REDEEM兑换码/MANUAL后台开通）',
  `paid_at` datetime NULL COMMENT '支付时间',
  `tenant_id`     bigint       DEFAULT NULL COMMENT '租户编号',
  `create_dept`   bigint       DEFAULT NULL COMMENT '创建部门',
  `create_by`     bigint       DEFAULT NULL COMMENT '创建者',
  `create_time`   datetime     DEFAULT NULL COMMENT '创建时间',
  `update_by`     bigint       DEFAULT NULL COMMENT '更新者',
  `update_time`   datetime     DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`)
  ,UNIQUE KEY `uk_order_no` (`order_no`)
  ,KEY `idx_user` (`user_id`)
  ,KEY `idx_course` (`course_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE utf8mb4_general_ci COMMENT = '订单表（只负责交易；PAID后生成课程授权）';

-- 支付记录表
CREATE TABLE `payment_record` (
  `id`            bigint       NOT NULL COMMENT '主键ID（雪花ID）',
  `order_id` bigint NULL COMMENT '订单ID',
  `transaction_id` varchar(64) NULL COMMENT '渠道交易号',
  `amount` decimal(10,2) NULL COMMENT '支付金额（元）',
  `channel` varchar(16) NULL COMMENT '支付渠道',
  `status` varchar(16) NULL COMMENT '状态（SUCCESS/FAILED）',
  `tenant_id`     bigint       DEFAULT NULL COMMENT '租户编号',
  `create_dept`   bigint       DEFAULT NULL COMMENT '创建部门',
  `create_by`     bigint       DEFAULT NULL COMMENT '创建者',
  `create_time`   datetime     DEFAULT NULL COMMENT '创建时间',
  `update_by`     bigint       DEFAULT NULL COMMENT '更新者',
  `update_time`   datetime     DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`)
  ,KEY `idx_order` (`order_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE utf8mb4_general_ci COMMENT = '支付记录表';

-- 兑换码（开课码）批次表
CREATE TABLE `redeem_code_batch` (
  `id`            bigint       NOT NULL COMMENT '主键ID（雪花ID）',
  `batch_no` varchar(64) NULL COMMENT '批次号',
  `course_id` bigint NULL COMMENT '绑定课程ID',
  `total` int NULL COMMENT '生成数量',
  `generated_by` bigint NULL COMMENT '生成人ID',
  `remark` varchar(500) NULL COMMENT '批次备注（用途：团报/赠课/补课）',
  `status` varchar(16) NULL COMMENT '状态（ACTIVE有效 INVALID已作废）',
  `tenant_id`     bigint       DEFAULT NULL COMMENT '租户编号',
  `create_dept`   bigint       DEFAULT NULL COMMENT '创建部门',
  `create_by`     bigint       DEFAULT NULL COMMENT '创建者',
  `create_time`   datetime     DEFAULT NULL COMMENT '创建时间',
  `update_by`     bigint       DEFAULT NULL COMMENT '更新者',
  `update_time`   datetime     DEFAULT NULL COMMENT '更新时间',
  `del_flag`      char(1)      DEFAULT '0' COMMENT '删除标志（0存在 1删除）',
  PRIMARY KEY (`id`)
  ,UNIQUE KEY `uk_batch_no` (`batch_no`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE utf8mb4_general_ci COMMENT = '兑换码（开课码）批次表';

-- 兑换码表（与在线支付授予同等课程权益）
CREATE TABLE `redeem_code` (
  `id`            bigint       NOT NULL COMMENT '主键ID（雪花ID）',
  `batch_id` bigint NULL COMMENT '批次ID',
  `code` varchar(32) NULL COMMENT '兑换码',
  `course_id` bigint NULL COMMENT '绑定课程ID',
  `status` varchar(16) NULL COMMENT '状态（UNUSED未使用/REDEEMED已核销/INVALID已作废）',
  `redeemed_by` bigint NULL COMMENT '兑换学员用户ID',
  `redeemed_at` datetime NULL COMMENT '兑换时间',
  `tenant_id`     bigint       DEFAULT NULL COMMENT '租户编号',
  `create_dept`   bigint       DEFAULT NULL COMMENT '创建部门',
  `create_by`     bigint       DEFAULT NULL COMMENT '创建者',
  `create_time`   datetime     DEFAULT NULL COMMENT '创建时间',
  `update_by`     bigint       DEFAULT NULL COMMENT '更新者',
  `update_time`   datetime     DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`)
  ,UNIQUE KEY `uk_code` (`code`)
  ,KEY `idx_batch` (`batch_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE utf8mb4_general_ci COMMENT = '兑换码表（与在线支付授予同等课程权益）';
