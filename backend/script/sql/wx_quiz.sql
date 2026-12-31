-- ----------------------------------------------------------------------------
-- 微信刷题小程序 业务库建表脚本（对应需求文档附录 A 数据模型草案）
-- 约定：
--   1. 主键 id 为 bigint，由应用侧雪花算法(ASSIGN_ID)生成，DDL 不设自增；
--   2. 通用列：created_at / updated_at / deleted，由数据库默认值维护，应用不写入；
--   3. 金额单位为“分”(bigint)，时长单位为“秒”(int)；
--   4. 状态/类型列统一用 varchar 存枚举，枚举值写入列注释；
--   5. order / user 为 MySQL 保留字，表名一律加反引号；
--   6. 管理端账号、角色、操作日志、系统配置复用基座表：
--      app_user->不涉及 / admin_user -> sys_user / role -> sys_role(+sys_role_menu)
--      operation_log -> sys_oper_log / app_config -> sys_config，权限码挂 sys_menu.perms；
--   7. 引擎 InnoDB，字符集 utf8mb4。
-- ----------------------------------------------------------------------------

-- ----------------------------
-- D.1 学员与账号（小程序端用户，与管理端 sys_user 隔离）
-- ----------------------------
create table app_user
(
    id          bigint       not null comment '主键',
    openid      varchar(64)  default null comment '微信 openid（账密注册账号为空，唯一索引允许多个 NULL）',
    unionid     varchar(64)  default null comment '微信 unionid',
    username    varchar(30)  default null comment '登录用户名（FR-A11/A12 账密登录；微信登录账号为空；全局唯一）',
    password_hash varchar(100) default null comment '登录密码哈希（BCrypt；微信登录账号为空）',
    session_key varchar(128) default null comment '微信 session_key（最近一次登录刷新，虚拟支付用户态签名用）',
    nickname    varchar(64)  default null comment '微信昵称',
    avatar     varchar(500) default null comment '头像 URL',
    phone      varchar(32)  default null comment '手机号（加密存储）',
    id_card    varchar(18)  default null comment '身份证号（FR-A10 首登绑定提示，机构实名核验用）',
    status     varchar(20)  not null default 'NORMAL' comment '账号状态：NORMAL 正常 / BANNED 禁用',
    deleted    tinyint      not null default 0 comment '逻辑删除：0 否 / 1 是',
    created_at datetime    not null default current_timestamp comment '创建时间',
    updated_at datetime    not null default current_timestamp on update current_timestamp comment '更新时间',
    primary key (id),
    unique key uk_app_user_openid (openid),
    unique key uk_app_user_username (username),
    key idx_app_user_phone (phone),
    key idx_app_user_id_card (id_card),
    key idx_app_user_created (created_at)
) engine = innodb comment = '小程序学员账号（微信登录）';

create table user_profile
(
    id               bigint       not null comment '主键',
    user_id          bigint       not null comment '学员 id（app_user.id）',
    real_name        varchar(64)  default null comment '真实姓名（机构核验用）',
    company          varchar(128) default null comment '所在单位',
    class_name       varchar(64)  default null comment '班级',
    target_work_type varchar(64)  default null comment '目标工种',
    rank_opt_in      tinyint      not null default 0 comment '排行榜实名上榜（FR-E17）：0 默认匿名 / 1 实名显示昵称',
    deleted          tinyint      not null default 0 comment '逻辑删除：0 否 / 1 是',
    created_at       datetime    not null default current_timestamp comment '创建时间',
    updated_at       datetime    not null default current_timestamp on update current_timestamp comment '更新时间',
    primary key (id),
    unique key uk_user_profile_user (user_id)
) engine = innodb comment = '学员扩展资料';

-- ----------------------------
-- D.2 课程目录：培训项目 → 工种 → 科目 → 课程 → 视频/题库绑定
-- ----------------------------
create table training_project
(
    id          bigint       not null comment '主键',
    name        varchar(64)  not null comment '项目名称，如：特种作业、消防安全操作员',
    code        varchar(32)  not null comment '项目编码',
    description varchar(500) default null comment '简介',
    sort        int          not null default 0 comment '排序号',
    status      varchar(20)  not null default 'ENABLED' comment '状态：ENABLED 启用 / DISABLED 停用',
    deleted     tinyint      not null default 0 comment '逻辑删除：0 否 / 1 是',
    created_at  datetime    not null default current_timestamp comment '创建时间',
    updated_at  datetime    not null default current_timestamp on update current_timestamp comment '更新时间',
    primary key (id),
    unique key uk_training_project_code (code)
) engine = innodb comment = '培训项目';

create table work_type
(
    id          bigint       not null comment '主键',
    project_id  bigint       not null comment '培训项目 id',
    name        varchar(64)  not null comment '工种名称，如：低压电工、消防设施操作员',
    code        varchar(32)  not null comment '工种编码',
    description varchar(500) default null comment '简介',
    sort        int          not null default 0 comment '排序号',
    status      varchar(20)  not null default 'ENABLED' comment '状态：ENABLED 启用 / DISABLED 停用',
    deleted     tinyint      not null default 0 comment '逻辑删除：0 否 / 1 是',
    created_at  datetime    not null default current_timestamp comment '创建时间',
    updated_at  datetime    not null default current_timestamp on update current_timestamp comment '更新时间',
    primary key (id),
    key idx_work_type_project (project_id, status, sort)
) engine = innodb comment = '工种';

create table subject
(
    id          bigint      not null comment '主键',
    work_type_id bigint     not null comment '工种 id',
    name        varchar(64) not null comment '科目名称，如：安全生产理论知识、法律法规',
    code        varchar(32) default null comment '科目编码',
    sort        int         not null default 0 comment '排序号',
    status      varchar(20) not null default 'ENABLED' comment '状态：ENABLED 启用 / DISABLED 停用',
    deleted     tinyint     not null default 0 comment '逻辑删除：0 否 / 1 是',
    created_at  datetime   not null default current_timestamp comment '创建时间',
    updated_at  datetime   not null default current_timestamp on update current_timestamp comment '更新时间',
    primary key (id),
    key idx_subject_work_type (work_type_id, status, sort)
) engine = innodb comment = '科目';

create table course
(
    id                   bigint        not null comment '主键',
    work_type_id         bigint        not null comment '工种 id',
    primary_subject_id   bigint        default null comment '主科目 id',
    name                 varchar(128)  not null comment '课程名称',
    cover                varchar(500)  default null comment '封面 URL',
    summary              text          default null comment '课程简介（富文本）',
    charge_type          varchar(20)   not null default 'FREE' comment '收费类型：FREE 免费 / PAID 收费',
    price                bigint        not null default 0 comment '现价（分），收费课程必填',
    original_price       bigint        default null comment '原价（分）',
    video_count          int           not null default 0 comment '视频课时数（冗余统计）',
    total_duration       int           not null default 0 comment '视频总时长（秒，冗余统计）',
    trial_video_count    int           not null default 0 comment '可试看课时数',
    trial_minutes        int           not null default 0 comment '试看时长（分钟，0 表示不限制时长按课时）',
    trial_question_count int           not null default 0 comment '可试做题目数',
    status               varchar(20)   not null default 'OFF' comment '状态：ON 上架 / OFF 下架',
    sort                 int           not null default 0 comment '排序号',
    learn_mode           varchar(20)   not null default 'FREE' comment '学习模式：FREE 自由学习 / SEQUENTIAL 顺序解锁（章节任务点全部完成后解锁下一章）',
    deleted              tinyint       not null default 0 comment '逻辑删除：0 否 / 1 是',
    created_at           datetime     not null default current_timestamp comment '创建时间',
    updated_at           datetime     not null default current_timestamp on update current_timestamp comment '更新时间',
    primary key (id),
    key idx_course_work_type (work_type_id, status, sort)
) engine = innodb comment = '课程（售卖与授权的基本单元：视频课时+题库）';

create table course_bank
(
    id         bigint      not null comment '主键',
    course_id  bigint      not null comment '课程 id',
    bank_id    bigint      not null comment '题库 id',
    is_primary tinyint     not null default 0 comment '是否主题库：0 否 / 1 是',
    sort       int         not null default 0 comment '排序号',
    deleted    tinyint     not null default 0 comment '逻辑删除：0 否 / 1 是',
    created_at datetime   not null default current_timestamp comment '创建时间',
    updated_at datetime   not null default current_timestamp on update current_timestamp comment '更新时间',
    primary key (id),
    unique key uk_course_bank (course_id, bank_id)
) engine = innodb comment = '课程-题库绑定（一课程可绑多题库）';

create table course_video_chapter
(
    id         bigint      not null comment '主键',
    course_id  bigint      not null comment '课程 id',
    name       varchar(128) not null comment '章节名称',
    sort       int         not null default 0 comment '排序号',
    status     varchar(20) not null default 'ON' comment '状态：ON 上架 / OFF 下架',
    deleted    tinyint     not null default 0 comment '逻辑删除：0 否 / 1 是',
    created_at datetime   not null default current_timestamp comment '创建时间',
    updated_at datetime   not null default current_timestamp on update current_timestamp comment '更新时间',
    primary key (id),
    key idx_cvc_course (course_id, status, sort)
) engine = innodb comment = '课程视频章节';

create table course_video
(
    id               bigint       not null comment '主键',
    course_id        bigint       not null comment '课程 id',
    chapter_id       bigint       not null comment '章节 id',
    title            varchar(128) not null comment '课时标题',
    cover            varchar(500) default null comment '封面 URL',
    duration         int          not null default 0 comment '时长（秒）',
    file_url         varchar(500) default null comment '原始视频地址（私有存储）',
    hls_url          varchar(500) default null comment 'HLS 播放地址（转码后）',
    free_trial       tinyint      not null default 0 comment '是否试看课时：0 否 / 1 是',
    transcode_status varchar(20)  not null default 'PENDING' comment '转码状态：PENDING 待转码 / PROCESSING 转码中 / SUCCESS 成功 / FAILED 失败',
    transcode_error  varchar(500) default null comment '最近一次转码失败原因（FR-AV13）',
    transcode_attempts int        not null default 0 comment '转码尝试次数（含管理端重试累计）',
    version          int          not null default 1 comment '视频版本（替换视频保留课时记录）',
    sort             int          not null default 0 comment '排序号',
    status           varchar(20)  not null default 'ON' comment '状态：ON 上架 / OFF 下架',
    deleted          tinyint      not null default 0 comment '逻辑删除：0 否 / 1 是',
    created_at       datetime    not null default current_timestamp comment '创建时间',
    updated_at       datetime    not null default current_timestamp on update current_timestamp comment '更新时间',
    primary key (id),
    key idx_cv_chapter (chapter_id, sort, status),
    key idx_cv_course (course_id, status)
) engine = innodb comment = '课程视频课时';

create table video_task
(
    id           bigint       not null comment '主键',
    chapter_id   bigint       not null comment '章节 id',
    type         varchar(20)  not null comment '任务点类型：VIDEO 视频观看 / PRACTICE 章节练习 / EXAM 模拟考试',
    target_value int          not null default 1 comment '目标值：VIDEO 为百分比(90=90%)，PRACTICE 为题数，EXAM 为次数',
    sort         int          not null default 0 comment '排序号',
    deleted      tinyint      not null default 0 comment '逻辑删除：0 否 / 1 是',
    created_at   datetime    not null default current_timestamp comment '创建时间',
    updated_at   datetime    not null default current_timestamp on update current_timestamp comment '更新时间',
    primary key (id),
    key idx_video_task_chapter (chapter_id, sort)
) engine = innodb comment = '章节任务点配置';

-- ----------------------------
-- D.3 题库：题库 → 章节 → 题目（+版本）
-- ----------------------------
create table question_bank
(
    id          bigint       not null comment '主键',
    subject_id  bigint       not null comment '科目 id',
    name        varchar(128) not null comment '题库名称',
    cover       varchar(500) default null comment '封面 URL',
    description varchar(500) default null comment '简介',
    question_count int       not null default 0 comment '题目数（冗余统计）',
    status      varchar(20)  not null default 'ON' comment '状态：ON 上架 / OFF 下架',
    deleted     tinyint      not null default 0 comment '逻辑删除：0 否 / 1 是',
    created_at  datetime    not null default current_timestamp comment '创建时间',
    updated_at  datetime    not null default current_timestamp on update current_timestamp comment '更新时间',
    primary key (id),
    key idx_qb_subject (subject_id, status)
) engine = innodb comment = '题库';

create table chapter
(
    id         bigint       not null comment '主键',
    bank_id    bigint       not null comment '题库 id',
    parent_id  bigint       not null default 0 comment '父章节 id，0 为根章节',
    name       varchar(128) not null comment '章节/知识点名称',
    sort       int          not null default 0 comment '排序号',
    deleted    tinyint      not null default 0 comment '逻辑删除：0 否 / 1 是',
    created_at datetime    not null default current_timestamp comment '创建时间',
    updated_at datetime    not null default current_timestamp on update current_timestamp comment '更新时间',
    primary key (id),
    key idx_chapter_bank (bank_id, parent_id, sort)
) engine = innodb comment = '题库章节/知识点（树形）';

create table question
(
    id              bigint        not null comment '主键',
    bank_id         bigint        not null comment '题库 id',
    chapter_id      bigint        default null comment '章节 id',
    type            varchar(20)   not null comment '题型：JUDGE 判断 / SINGLE 单选 / MULTI 多选 / CASE 案例 / SHORT_ANSWER 简答',
    stem            text          not null comment '题干（富文本，支持图片）',
    stem_images     json          default null comment '题干图片 URL 数组（FR-C08）',
    options_json    json          default null comment '选项数组 [{key,content,isCorrect,sort,image}]',
    answer_json     json          default null comment '正确答案（如 ["A","B"]，判断 ["R"]，简答参考答案数组）',
    analysis        text          default null comment '解析（富文本）',
    analysis_images json          default null comment '解析图片 URL 数组（FR-C08）',
    difficulty      varchar(20)   not null default 'MEDIUM' comment '难度：EASY 简单 / MEDIUM 中等 / HARD 困难',
    source          varchar(128)  default null comment '来源（自建/机构/大纲版本等）',
    syllabus_version varchar(32)  default null comment '考试大纲版本',
    status          varchar(20)   not null default 'DRAFT' comment '状态：DRAFT 草稿 / PUBLISHED 已发布 / OFF 已下架',
    version         int           not null default 1 comment '题目版本号，修改+1',
    deleted         tinyint       not null default 0 comment '逻辑删除：0 否 / 1 是',
    created_at      datetime     not null default current_timestamp comment '创建时间',
    updated_at      datetime     not null default current_timestamp on update current_timestamp comment '更新时间',
    primary key (id),
    key idx_question_bank (bank_id, chapter_id, type, difficulty, status),
    key idx_question_status (status)
) engine = innodb comment = '题目';

create table question_version
(
    id            bigint      not null comment '主键',
    question_id   bigint      not null comment '题目 id',
    version       int         not null comment '版本号',
    snapshot_json json        not null comment '题目快照（题干/选项/答案/解析）',
    operator_id   bigint      default null comment '操作人（sys_user.user_id）',
    created_at    datetime   not null default current_timestamp comment '创建时间',
    primary key (id),
    key idx_qv_question (question_id, version)
) engine = innodb comment = '题目历史版本（修改留痕，历史答题不回溯）';

-- ----------------------------
-- D.4 学习记录：进度/学时/练习/错题/收藏/笔记
-- ----------------------------
create table learning_progress
(
    id                    bigint    not null comment '主键',
    user_id               bigint    not null comment '学员 id',
    course_id             bigint    not null comment '课程 id',
    video_id              bigint    not null comment '课时 id',
    last_position_seconds int       not null default 0 comment '断点位置（秒）',
    watched_seconds       int       not null default 0 comment '已观看有效时长（秒）',
    completed             tinyint   not null default 0 comment '是否看完（>=90%）：0 否 / 1 是',
    deleted               tinyint   not null default 0 comment '逻辑删除：0 否 / 1 是',
    created_at            datetime not null default current_timestamp comment '创建时间',
    updated_at            datetime not null default current_timestamp on update current_timestamp comment '更新时间',
    primary key (id),
    unique key uk_lp_user_video (user_id, video_id),
    key idx_lp_course (course_id, user_id)
) engine = innodb comment = '视频学习进度（断点续看）';

create table study_record
(
    id               bigint   not null comment '主键',
    user_id          bigint   not null comment '学员 id',
    course_id        bigint   not null comment '课程 id',
    video_id         bigint   not null comment '课时 id',
    study_date       date     not null comment '学习日期',
    duration_seconds int      not null default 0 comment '当日学习时长（秒）',
    deleted          tinyint  not null default 0 comment '逻辑删除：0 否 / 1 是',
    created_at       datetime not null default current_timestamp comment '创建时间',
    updated_at       datetime not null default current_timestamp on update current_timestamp comment '更新时间',
    primary key (id),
    unique key uk_sr_user_course_date (user_id, course_id, video_id, study_date),
    key idx_sr_date (study_date)
) engine = innodb comment = '学时统计（按日累计）';

create table practice_session
(
    id          bigint      not null comment '主键',
    user_id     bigint      not null comment '学员 id',
    course_id   bigint      not null comment '课程 id',
    bank_id     bigint      default null comment '题库 id',
    chapter_id  bigint      default null comment '章节 id',
    mode        varchar(20) not null comment '练习模式：SEQUENCE 顺序 / RANDOM 随机 / CHAPTER 章节 / WRONG 错题重练 / FAVORITE 收藏练习',
    status      varchar(20) not null default 'IN_PROGRESS' comment '状态：IN_PROGRESS 进行中 / FINISHED 已完成',
    total       int         not null default 0 comment '本次总题数',
    correct     int         not null default 0 comment '答对题数',
    started_at  datetime   not null default current_timestamp comment '开始时间',
    finished_at datetime   default null comment '完成时间',
    deleted     tinyint     not null default 0 comment '逻辑删除：0 否 / 1 是',
    created_at  datetime   not null default current_timestamp comment '创建时间',
    updated_at  datetime   not null default current_timestamp on update current_timestamp comment '更新时间',
    primary key (id),
    key idx_ps_user (user_id, course_id, status),
    key idx_ps_started (started_at)
) engine = innodb comment = '练习会话';

create table practice_answer
(
    id           bigint      not null comment '主键',
    session_id   bigint      not null comment '练习会话 id',
    question_id  bigint      not null comment '题目 id',
    user_answer  json        default null comment '用户答案（选项 key 数组或文本）',
    is_correct   tinyint     not null default 0 comment '是否答对：0 否 / 1 是',
    duration_ms  int         not null default 0 comment '作答用时（毫秒）',
    answered_at  datetime   not null default current_timestamp comment '作答时间',
    created_at   datetime   not null default current_timestamp comment '创建时间',
    primary key (id),
    unique key uk_pa_session_question (session_id, question_id),
    key idx_pa_question (question_id)
) engine = innodb comment = '练习作答明细';

create table wrong_book
(
    id             bigint   not null comment '主键',
    user_id        bigint   not null comment '学员 id',
    course_id      bigint   not null comment '课程 id',
    question_id    bigint   not null comment '题目 id',
    wrong_count    int      not null default 1 comment '累计答错次数',
    last_wrong_at  datetime not null default current_timestamp comment '最近答错时间',
    mastered       tinyint  not null default 0 comment '是否已掌握：0 否 / 1 是',
    removed        tinyint  not null default 0 comment '是否已移出：0 否 / 1 是',
    deleted        tinyint  not null default 0 comment '逻辑删除：0 否 / 1 是',
    created_at     datetime not null default current_timestamp comment '创建时间',
    updated_at     datetime not null default current_timestamp on update current_timestamp comment '更新时间',
    primary key (id),
    unique key uk_wb_user_question (user_id, course_id, question_id)
) engine = innodb comment = '错题本';

create table favorite
(
    id         bigint   not null comment '主键',
    user_id    bigint   not null comment '学员 id',
    question_id bigint  not null comment '题目 id',
    created_at datetime not null default current_timestamp comment '收藏时间',
    primary key (id),
    unique key uk_fav_user_question (user_id, question_id)
) engine = innodb comment = '题目收藏';

create table note
(
    id         bigint      not null comment '主键',
    user_id    bigint      not null comment '学员 id',
    question_id bigint     not null comment '题目 id',
    content    varchar(2000) not null comment '笔记内容',
    deleted    tinyint     not null default 0 comment '逻辑删除：0 否 / 1 是',
    created_at datetime    not null default current_timestamp comment '创建时间',
    updated_at datetime    not null default current_timestamp on update current_timestamp comment '更新时间',
    primary key (id),
    unique key uk_note_user_question (user_id, question_id)
) engine = innodb comment = '题目笔记';

-- ----------------------------
-- D.5 模拟考试：蓝图 → 试卷 → 考试记录
-- ----------------------------
create table exam_blueprint
(
    id            bigint       not null comment '主键',
    course_id     bigint       not null comment '课程 id',
    work_type_id  bigint       default null comment '工种 id',
    name          varchar(128) not null comment '蓝图名称，如：低压电工理论模拟考试',
    duration      int          not null comment '考试时长（分钟）',
    total_score   int          not null comment '总分',
    pass_score    int          not null comment '及格线',
    rules_json    json         not null comment '组卷规则 [{type,questionCount,scorePerQuestion}]，需满足题量x分值=总分',
    version       int          not null default 1 comment '蓝图版本，变更+1',
    status        varchar(20)  not null default 'ON' comment '状态：ON 启用 / OFF 停用',
    deleted       tinyint      not null default 0 comment '逻辑删除：0 否 / 1 是',
    created_at    datetime    not null default current_timestamp comment '创建时间',
    updated_at    datetime    not null default current_timestamp on update current_timestamp comment '更新时间',
    primary key (id),
    key idx_eb_course (course_id, status)
) engine = innodb comment = '考试蓝图（真实考试题型/题量/分值/时长/及格线）';

create table exam_paper
(
    id            bigint       not null comment '主键',
    blueprint_id  bigint       not null comment '蓝图 id',
    course_id     bigint       not null comment '课程 id',
    title         varchar(128) not null comment '试卷标题',
    paper_type    varchar(20)  not null default 'RANDOM' comment '组卷类型：RANDOM 随机卷 / FIXED 固定卷',
    snapshot_json json         default null comment '固定卷题目快照',
    status        varchar(20)  not null default 'ON' comment '状态：ON 启用 / OFF 停用',
    deleted       tinyint      not null default 0 comment '逻辑删除：0 否 / 1 是',
    created_at    datetime    not null default current_timestamp comment '创建时间',
    updated_at    datetime    not null default current_timestamp on update current_timestamp comment '更新时间',
    primary key (id),
    key idx_ep_blueprint (blueprint_id, status)
) engine = innodb comment = '试卷';

create table exam_paper_question
(
    id          bigint   not null comment '主键',
    paper_id    bigint   not null comment '试卷 id',
    question_id bigint   not null comment '题目 id',
    score       int      not null default 1 comment '该题分值',
    sort        int      not null default 0 comment '排序号',
    primary key (id),
    unique key uk_epq_paper_question (paper_id, question_id)
) engine = innodb comment = '固定卷题目明细';

create table exam_attempt
(
    id           bigint      not null comment '主键',
    paper_id     bigint      not null comment '试卷 id',
    blueprint_id bigint      not null comment '蓝图 id',
    course_id    bigint      not null comment '课程 id',
    user_id      bigint      not null comment '学员 id',
    status       varchar(20) not null default 'IN_PROGRESS' comment '状态：IN_PROGRESS 进行中 / SUBMITTED 已交卷 / AUTO_SUBMITTED 超时自动交卷',
    total_score  int         not null default 0 comment '卷面总分（快照）',
    score        int         default null comment '得分',
    passed       tinyint     default null comment '是否及格：0 否 / 1 是',
    started_at   datetime   not null default current_timestamp comment '开始时间',
    deadline_at  datetime   default null comment '截止时间（started_at+时长，服务器时间为准）',
    submitted_at datetime   default null comment '交卷时间',
    switch_count int        not null default 0 comment '切屏次数（防作弊记录，仅提示与记录）',
    deleted      tinyint     not null default 0 comment '逻辑删除：0 否 / 1 是',
    created_at   datetime   not null default current_timestamp comment '创建时间',
    updated_at   datetime   not null default current_timestamp on update current_timestamp comment '更新时间',
    primary key (id),
    key idx_ea_user (user_id, course_id, status),
    key idx_ea_paper (paper_id)
) engine = innodb comment = '考试记录（attempt）';

create table exam_answer
(
    id            bigint   not null comment '主键',
    attempt_id    bigint   not null comment '考试记录 id',
    question_id   bigint   not null comment '题目 id',
    user_answer   json     default null comment '用户答案',
    answer_snapshot json   default null comment '判分时的正确答案快照',
    score         int      not null default 0 comment '得分',
    is_correct    tinyint  not null default 0 comment '是否答对：0 否 / 1 是 / 2 主观题未判分',
    answered_at   datetime default null comment '作答时间',
    created_at    datetime not null default current_timestamp comment '创建时间',
    primary key (id),
    unique key uk_exa_attempt_question (attempt_id, question_id)
) engine = innodb comment = '考试作答明细';

-- ----------------------------
-- D.6 交易与授权：订单 → 支付 → 课程授权；售后工单（无退款）
-- ----------------------------
create table `order`
(
    id           bigint       not null comment '主键',
    order_no     varchar(32)  not null comment '订单号（幂等键）',
    user_id      bigint       not null comment '学员 id',
    course_id    bigint       not null comment '课程 id',
    course_name  varchar(128) not null comment '课程名称快照',
    amount       bigint       not null default 0 comment '实付金额（分）；兑换开通为 0',
    status       varchar(20)  not null default 'CREATED' comment '状态：CREATED 已创建 / PENDING 待支付 / PAID 已支付 / CLOSED 已关闭 / FAILED 支付失败',
    channel      varchar(20)  not null default 'WXPAY' comment '渠道：WXPAY 虚拟支付 / REDEEM 兑换码 / OFFLINE 线下 / FREE 免费 / MANUAL 手动',
    remark       varchar(255) default null comment '备注（线下凭证号等）',
    paid_at      datetime     default null comment '支付时间',
    deleted      tinyint      not null default 0 comment '逻辑删除：0 否 / 1 是',
    created_at   datetime    not null default current_timestamp comment '创建时间',
    updated_at   datetime    not null default current_timestamp on update current_timestamp comment '更新时间',
    primary key (id),
    unique key uk_order_no (order_no),
    key idx_order_user (user_id, status, created_at),
    key idx_order_course (course_id)
) engine = innodb comment = '课程订单（无退款状态）';

create table payment_record
(
    id             bigint       not null comment '主键',
    order_id       bigint       not null comment '订单 id',
    transaction_id varchar(64)  not null comment '微信虚拟支付交易号',
    amount         bigint       not null comment '支付金额（分）',
    channel        varchar(20)  not null default 'WXPAY' comment '支付渠道：WXPAY',
    status         varchar(20)  not null default 'SUCCESS' comment '状态：SUCCESS 成功 / REFUNDED 渠道侧退款（仅账务登记）',
    raw_json       json         default null comment '回调/查单原始报文',
    created_at     datetime    not null default current_timestamp comment '创建时间',
    primary key (id),
    unique key uk_pr_transaction (transaction_id),
    key idx_pr_order (order_id)
) engine = innodb comment = '支付记录';

create table course_enrollment
(
    id             bigint      not null comment '主键',
    user_id        bigint      not null comment '学员 id',
    course_id      bigint      not null comment '课程 id',
    order_id       bigint      default null comment '订单 id',
    redeem_code_id bigint      default null comment '兑换码 id（来源 REDEEM 时）',
    source         varchar(20) not null comment '来源：FREE 免费开通 / PURCHASE 在线支付 / REDEEM 兑换码 / OFFLINE 线下收费 / GIFT 赠课 / MANUAL 人工调整',
    start_at       datetime   not null default current_timestamp comment '开通时间',
    end_at         datetime   default null comment '到期时间，NULL 表示长期有效（本产品固定为 NULL）',
    status         varchar(20) not null default 'ACTIVE' comment '状态：ACTIVE 生效中 / REVOKED 已回收（违规/错误开通/转班，不因退款回收）',
    revoked_reason varchar(255) default null comment '回收原因',
    created_at     datetime   not null default current_timestamp comment '创建时间',
    updated_at     datetime   not null default current_timestamp on update current_timestamp comment '更新时间',
    primary key (id),
    unique key uk_enrollment_user_course (user_id, course_id),
    key idx_enrollment_course (course_id, status)
) engine = innodb comment = '课程授权（权限核心；回收后重新开通走“复活”更新而非新插入）';

create table after_sales_ticket
(
    id          bigint       not null comment '主键',
    ticket_no   varchar(32)  not null comment '工单号',
    user_id     bigint       not null comment '学员 id',
    order_id    bigint       default null comment '订单 id',
    course_id   bigint       default null comment '课程 id',
    type        varchar(20)  not null comment '类型：VIDEO 视频无法播放 / ACCOUNT 账号换绑 / UNLOCKED 课程未解锁 / CONTENT 内容错误 / OTHER 其他',
    content     varchar(1000) not null comment '问题描述',
    reply       varchar(1000) default null comment '处理回复',
    status      varchar(20)  not null default 'OPEN' comment '状态：OPEN 待处理 / PROCESSING 处理中 / RESOLVED 已解决 / CLOSED 已关闭',
    operator_id bigint       default null comment '处理人（sys_user.user_id）',
    deleted     tinyint      not null default 0 comment '逻辑删除：0 否 / 1 是',
    created_at  datetime    not null default current_timestamp comment '创建时间',
    updated_at  datetime    not null default current_timestamp on update current_timestamp comment '更新时间',
    primary key (id),
    unique key uk_ast_ticket_no (ticket_no),
    key idx_ast_user (user_id, status, created_at)
) engine = innodb comment = '售后工单（仅技术修复/补发授权/内容更正，无退款）';

-- ----------------------------
-- D.7 兑换码（开课码）：批次 → 码 → 兑换尝试日志
-- ----------------------------
create table redeem_code_batch
(
    id          bigint       not null comment '主键',
    batch_no    varchar(32)  not null comment '批次号',
    name        varchar(128) not null comment '批次名称，如：低压电工 12 月班团报',
    course_id   bigint       not null comment '绑定课程 id（一个批次一门课程）',
    code_type   varchar(20)  not null default 'SINGLE' comment '码类型：SINGLE 一码一用 / MULTI 多次码（P2）',
    total_count int          not null comment '生成数量',
    prefix      varchar(8)   default null comment '码前缀',
    valid_from  datetime     default null comment '生效时间（NULL 立即生效）',
    valid_until datetime     default null comment '失效时间（NULL 永久有效）',
    channel     varchar(64)  default null comment '发放渠道备注（线下招生/团报/赠课/补课）',
    status      varchar(20)  not null default 'ACTIVE' comment '状态：ACTIVE 进行中 / DISABLED 已停用（未使用码立即不可兑换）',
    created_by  bigint       default null comment '创建人（sys_user.user_id）',
    deleted     tinyint      not null default 0 comment '逻辑删除：0 否 / 1 是',
    created_at  datetime    not null default current_timestamp comment '创建时间',
    updated_at  datetime    not null default current_timestamp on update current_timestamp comment '更新时间',
    primary key (id),
    unique key uk_rcb_batch_no (batch_no),
    key idx_rcb_course (course_id, status)
) engine = innodb comment = '兑换码批次';

create table redeem_code
(
    id              bigint       not null comment '主键',
    batch_id        bigint       not null comment '批次 id',
    code_hash       varchar(64)  not null comment '码哈希（SHA-256，明文不落库）',
    code_suffix     varchar(8)   not null comment '码尾号（明文后 4 位，用于展示）',
    course_id       bigint       not null comment '课程 id（冗余自批次）',
    status          varchar(20)  not null default 'UNUSED' comment '状态：UNUSED 未使用 / LOCKED 核销锁定（瞬时态） / REDEEMED 已核销 / DISABLED 已作废 / EXPIRED 已过期',
    assigned_user_id bigint      default null comment '预绑定学员 id（P1，NULL 表示首兑绑定）',
    redeemed_by     bigint       default null comment '核销学员 id',
    redeemed_at     datetime     default null comment '核销时间',
    enrollment_id   bigint       default null comment '兑换生成的课程授权 id',
    redeem_ip       varchar(64)  default null comment '核销 IP',
    redeem_ua       varchar(255) default null comment '核销设备 UA',
    fail_count      int          not null default 0 comment '该码错误尝试次数',
    valid_from      datetime     default null comment '生效时间（冗余自批次）',
    valid_until     datetime     default null comment '失效时间（冗余自批次）',
    disabled_reason varchar(255) default null comment '作废原因',
    created_by      bigint       default null comment '生成人（sys_user.user_id）',
    deleted         tinyint      not null default 0 comment '逻辑删除：0 否 / 1 是',
    created_at      datetime    not null default current_timestamp comment '创建时间',
    updated_at      datetime    not null default current_timestamp on update current_timestamp comment '更新时间',
    primary key (id),
    unique key uk_rc_code_hash (code_hash),
    key idx_rc_batch (batch_id, status),
    key idx_rc_course (course_id, status),
    key idx_rc_redeemed (redeemed_by, redeemed_at)
) engine = innodb comment = '兑换码（开课码）';

create table redeem_attempt_log
(
    id          bigint       not null comment '主键',
    code_masked varchar(32)  not null comment '输入的码（脱敏，仅保留首尾各 2 位）',
    user_id     bigint       default null comment '尝试学员 id（未登录为 NULL）',
    ip          varchar(64)  default null comment '来源 IP',
    result      varchar(20)  not null comment '结果：SUCCESS 成功 / FAILED 失败',
    fail_reason varchar(20)  default null comment '失败原因：NOT_FOUND 无效 / USED 已使用 / EXPIRED 已过期 / DISABLED 已作废 / OWNED 已拥有课程 / BATCH_DISABLED 批次停用 / COURSE_OFF 课程下架 / ASSIGNED 非预绑定账号',
    created_at  datetime    not null default current_timestamp comment '尝试时间',
    primary key (id),
    key idx_ral_user (user_id, created_at),
    key idx_ral_created (created_at)
) engine = innodb comment = '兑换尝试与风控日志（防暴力枚举）';

-- ----------------------------
-- D.8 运营内容：Banner/公告/每日一练/优惠券
-- ----------------------------
create table banner
(
    id         bigint       not null comment '主键',
    image      varchar(500) not null comment '图片 URL',
    link_type  varchar(20)  not null default 'COURSE' comment '跳转类型：COURSE 课程 / ANNOUNCEMENT 公告 / NONE 无跳转',
    link_value varchar(128) default null comment '跳转目标（课程 id 或公告 id）',
    title      varchar(64)  default null comment '标题',
    sort       int          not null default 0 comment '排序号',
    status     varchar(20)  not null default 'ON' comment '状态：ON 上线 / OFF 下线',
    deleted    tinyint      not null default 0 comment '逻辑删除：0 否 / 1 是',
    created_at datetime    not null default current_timestamp comment '创建时间',
    updated_at datetime    not null default current_timestamp on update current_timestamp comment '更新时间',
    primary key (id)
) engine = innodb comment = '首页 Banner';

create table announcement
(
    id         bigint       not null comment '主键',
    title      varchar(128) not null comment '标题',
    content    text         not null comment '内容（富文本）',
    start_at   datetime     default null comment '开始展示时间',
    end_at     datetime     default null comment '结束展示时间',
    status     varchar(20)  not null default 'ON' comment '状态：ON 上线 / OFF 下线',
    deleted    tinyint      not null default 0 comment '逻辑删除：0 否 / 1 是',
    created_at datetime    not null default current_timestamp comment '创建时间',
    updated_at datetime    not null default current_timestamp on update current_timestamp comment '更新时间',
    primary key (id)
) engine = innodb comment = '公告';

create table daily_challenge
(
    id           bigint  not null comment '主键',
    challenge_date date  not null comment '日期',
    course_id    bigint  not null comment '课程 id',
    question_ids json    not null comment '题目 id 数组',
    deleted      tinyint not null default 0 comment '逻辑删除：0 否 / 1 是',
    created_at   datetime not null default current_timestamp comment '创建时间',
    updated_at   datetime not null default current_timestamp on update current_timestamp comment '更新时间',
    primary key (id),
    unique key uk_dc_date_course (challenge_date, course_id)
) engine = innodb comment = '每日一练';

create table agreement
(
    id         bigint       not null comment '主键',
    type       varchar(20)  not null comment '类型：USER 用户协议 / PRIVACY 隐私政策 / COURSE 课程服务协议 / PURCHASE 购买协议 / AFTER_SALES 售后规则',
    title      varchar(128) not null comment '标题',
    content    text         not null comment '内容（富文本）',
    status     varchar(20)  not null default 'ON' comment '状态：ON 上线 / OFF 下线',
    deleted    tinyint      not null default 0 comment '逻辑删除：0 否 / 1 是',
    created_at datetime     not null default current_timestamp comment '创建时间',
    updated_at datetime     not null default current_timestamp on update current_timestamp comment '更新时间',
    primary key (id),
    key idx_agreement_type (type)
) engine = innodb comment = '协议（用户/隐私/课程/购买/售后，需求 FR-AC06）';

create table customer_service
(
    id         bigint       not null comment '主键（固定 1，单行配置）',
    phone      varchar(32)  default null comment '客服电话',
    wechat_id  varchar(64)  default null comment '客服微信号',
    work_time  varchar(128) default null comment '服务时间说明',
    qr_code    varchar(500) default null comment '客服二维码图片 URL',
    status     varchar(20)  not null default 'ON' comment '状态：ON 展示 / OFF 隐藏',
    deleted    tinyint      not null default 0 comment '逻辑删除：0 否 / 1 是',
    created_at datetime     not null default current_timestamp comment '创建时间',
    updated_at datetime     not null default current_timestamp on update current_timestamp comment '更新时间',
    primary key (id)
) engine = innodb comment = '客服信息（需求 FR-AC05，小程序我的页展示）';

create table coupon
(
    id          bigint       not null comment '主键',
    name        varchar(64)  not null comment '名称',
    type        varchar(20)  not null default 'AMOUNT' comment '类型：AMOUNT 满减 / DISCOUNT 折扣',
    value       bigint       not null default 0 comment '面额（分）或折扣（百分比 1-99）',
    min_amount  bigint       not null default 0 comment '使用门槛（分）',
    scope       varchar(20)  not null default 'ALL' comment '适用范围：ALL 全部课程 / PROJECT 指定培训项目 / COURSE 指定课程',
    scope_value bigint       default null comment '范围目标 id',
    start_at    datetime     default null comment '生效时间',
    end_at      datetime     default null comment '失效时间',
    status      varchar(20)  not null default 'ON' comment '状态：ON 启用 / OFF 停用',
    deleted     tinyint      not null default 0 comment '逻辑删除：0 否 / 1 是',
    created_at  datetime    not null default current_timestamp comment '创建时间',
    updated_at  datetime    not null default current_timestamp on update current_timestamp comment '更新时间',
    primary key (id),
    key idx_coupon_status (status)
) engine = innodb comment = '优惠券（P1）';

-- ----------------------------
-- D.9 会员（可选扩展，MVP 不启用）
-- ----------------------------
create table membership_plan
(
    id             bigint       not null comment '主键',
    name           varchar(64)  not null comment '套餐名称，如：全课程通',
    scope_json     json         not null comment '覆盖范围 [{scope, value}]，ALL 全部 / PROJECT 项目 / COURSE 课程',
    price          bigint       not null comment '价格（分）',
    original_price bigint       default null comment '原价（分）',
    duration_days  int          not null comment '有效天数',
    status         varchar(20)  not null default 'OFF' comment '状态：ON 启用 / OFF 停用',
    deleted        tinyint      not null default 0 comment '逻辑删除：0 否 / 1 是',
    created_at     datetime    not null default current_timestamp comment '创建时间',
    updated_at     datetime    not null default current_timestamp on update current_timestamp comment '更新时间',
    primary key (id)
) engine = innodb comment = '会员套餐（P2 可选）';

create table membership_enrollment
(
    id         bigint      not null comment '主键',
    user_id    bigint      not null comment '学员 id',
    plan_id    bigint      not null comment '套餐 id',
    start_at   datetime   not null default current_timestamp comment '开始时间',
    end_at     datetime   not null comment '到期时间',
    status     varchar(20) not null default 'ACTIVE' comment '状态：ACTIVE 生效中 / EXPIRED 已到期 / REVOKED 已回收',
    deleted    tinyint     not null default 0 comment '逻辑删除：0 否 / 1 是',
    created_at datetime   not null default current_timestamp comment '创建时间',
    updated_at datetime   not null default current_timestamp on update current_timestamp comment '更新时间',
    primary key (id),
    key idx_me_user (user_id, status)
) engine = innodb comment = '会员授权（P2 可选）';

-- ----------------------------
-- 题目纠错工单（FR-C11/FR-F12/FR-AQ10）
-- ----------------------------
create table question_feedback
(
    id          bigint        not null comment '主键',
    user_id     bigint        not null comment '提交学员 id',
    question_id bigint        not null comment '题目 id',
    bank_id     bigint        default null comment '题库 id（冗余，便于管理端筛选）',
    type        varchar(20)   not null comment '类型：ANSWER 答案错误 / ANALYSIS 解析错误 / TYPO 错别字 / IMAGE 图片问题 / OTHER 其他',
    content     varchar(1000) not null comment '问题描述',
    status      varchar(20)   not null default 'PENDING' comment '状态：PENDING 待处理 / ACCEPTED 已采纳 / REJECTED 不成立 / CLOSED 已关闭',
    reply       varchar(1000) default null comment '处理回复（学员端可见）',
    handled_by  bigint        default null comment '处理人（sys_user id）',
    handled_at  datetime      default null comment '处理时间',
    deleted     tinyint       not null default 0 comment '逻辑删除：0 否 / 1 是',
    created_at  datetime      not null default current_timestamp comment '创建时间',
    updated_at  datetime      not null default current_timestamp on update current_timestamp comment '更新时间',
    primary key (id),
    key idx_qf_user (user_id, status),
    key idx_qf_status (status, created_at),
    key idx_qf_question (question_id)
) engine = innodb comment = '题目纠错工单';

-- ----------------------------
-- 订阅消息（FR-K03：学习提醒/考试提醒/新课上线，用户主动订阅，不做到期提醒）
-- ----------------------------
create table message_template
(
    id          bigint       not null comment '主键',
    scene       varchar(32)  not null comment '订阅场景：LEARN_REMIND 学习提醒 / EXAM_REMIND 考试提醒 / NEW_COURSE 新课上线',
    name        varchar(64)  not null comment '场景名称（展示用）',
    template_id varchar(64)  default null comment '微信订阅消息模板 id（公众平台申请后回填）',
    status      varchar(20)  not null default 'ON' comment '状态：ON 启用 / OFF 停用',
    remark      varchar(255) default null comment '备注（模板字段说明等）',
    deleted     tinyint      not null default 0 comment '逻辑删除：0 否 / 1 是',
    created_at  datetime     not null default current_timestamp comment '创建时间',
    updated_at  datetime     not null default current_timestamp on update current_timestamp comment '更新时间',
    primary key (id),
    unique key uk_message_template_scene (scene)
) engine = innodb comment = '订阅消息模板（固定三场景，后台维护模板 id 与启停）';

create table user_subscribe
(
    id         bigint      not null comment '主键',
    user_id    bigint      not null comment '学员 id',
    scene      varchar(32) not null comment '订阅场景（同 message_template.scene）',
    times      int         not null default 0 comment '剩余可下发次数（微信一次性订阅：前端授权一次 +1，下发成功 -1）',
    deleted    tinyint     not null default 0 comment '逻辑删除：0 否 / 1 是',
    created_at datetime    not null default current_timestamp comment '创建时间',
    updated_at datetime    not null default current_timestamp on update current_timestamp comment '更新时间',
    primary key (id),
    unique key uk_user_subscribe (user_id, scene)
) engine = innodb comment = '学员订阅关系（一次性订阅额度）';

create table message_send_log
(
    id          bigint       not null comment '主键',
    scene       varchar(32)  not null comment '订阅场景',
    template_id varchar(64)  default null comment '下发使用的模板 id',
    user_id     bigint       not null comment '学员 id',
    openid      varchar(64)  default null comment '接收者 openid',
    content     varchar(255) default null comment '消息内容摘要（thing1 文案，如课程名/提醒语）',
    errcode     int          default null comment '微信返回 errcode（43101=用户未订阅或额度不足）',
    errmsg      varchar(255) default null comment '微信返回 errmsg（含本地失败原因）',
    status      varchar(20)  not null comment '状态：SUCCESS 成功 / FAIL 失败 / SKIP 联调跳过（mock 模式）',
    deleted     tinyint      not null default 0 comment '逻辑删除：0 否 / 1 是',
    created_at  datetime     not null default current_timestamp comment '创建时间',
    updated_at  datetime     not null default current_timestamp on update current_timestamp comment '更新时间',
    primary key (id),
    key idx_msl_scene (scene, created_at),
    key idx_msl_user (user_id)
) engine = innodb comment = '订阅消息下发日志';

-- 场景种子数据（固定三场景；下发时使用字段 thing1=内容/课程名、time2=时间）
insert into message_template (id, scene, name, template_id, status, remark) values
(1761500000000001001, 'LEARN_REMIND', '学习提醒', null, 'ON', '模板字段：thing1=提醒内容（≤20字）、time2=时间；申请模板时保持字段一致'),
(1761500000000001002, 'EXAM_REMIND', '考试提醒', null, 'ON', '模板字段：thing1=提醒内容（≤20字）、time2=时间；申请模板时保持字段一致'),
(1761500000000001003, 'NEW_COURSE', '新课上线', null, 'ON', '模板字段：thing1=课程名称（≤20字）、time2=时间；申请模板时保持字段一致');

-- ----------------------------
-- D.10 管理端映射（不建表，复用基座）
--   admin_user     -> sys_user
--   role           -> sys_role（权限码挂 sys_menu.perms，角色经 sys_role_menu 关联）
--   operation_log  -> sys_oper_log
--   app_config     -> sys_config
-- ----------------------------


-- ----------------------------
-- 增量变更（仅已按旧版初始化过的库执行一次；全新部署无需执行）
-- FR-E16 切屏防作弊记录：exam_attempt 增加切屏次数
-- ----------------------------
alter table exam_attempt
    add column switch_count int not null default 0 comment '切屏次数（防作弊记录，仅提示与记录）' after submitted_at;

-- ----------------------------
-- FR-AV02/AV13 视频转码执行器：course_video 增加转码失败原因与尝试次数
-- ----------------------------
alter table course_video
    add column transcode_error varchar(500) default null comment '最近一次转码失败原因（FR-AV13）' after transcode_status,
    add column transcode_attempts int not null default 0 comment '转码尝试次数（含管理端重试累计）' after transcode_error;

-- ----------------------------
-- FR-K03 订阅消息：模板/订阅关系/下发日志三张表与场景种子数据
-- ----------------------------
create table message_template
(
    id          bigint       not null comment '主键',
    scene       varchar(32)  not null comment '订阅场景：LEARN_REMIND 学习提醒 / EXAM_REMIND 考试提醒 / NEW_COURSE 新课上线',
    name        varchar(64)  not null comment '场景名称（展示用）',
    template_id varchar(64)  default null comment '微信订阅消息模板 id（公众平台申请后回填）',
    status      varchar(20)  not null default 'ON' comment '状态：ON 启用 / OFF 停用',
    remark      varchar(255) default null comment '备注（模板字段说明等）',
    deleted     tinyint      not null default 0 comment '逻辑删除：0 否 / 1 是',
    created_at  datetime     not null default current_timestamp comment '创建时间',
    updated_at  datetime     not null default current_timestamp on update current_timestamp comment '更新时间',
    primary key (id),
    unique key uk_message_template_scene (scene)
) engine = innodb comment = '订阅消息模板（固定三场景，后台维护模板 id 与启停）';

create table user_subscribe
(
    id         bigint      not null comment '主键',
    user_id    bigint      not null comment '学员 id',
    scene      varchar(32) not null comment '订阅场景（同 message_template.scene）',
    times      int         not null default 0 comment '剩余可下发次数（微信一次性订阅：前端授权一次 +1，下发成功 -1）',
    deleted    tinyint     not null default 0 comment '逻辑删除：0 否 / 1 是',
    created_at datetime    not null default current_timestamp comment '创建时间',
    updated_at datetime    not null default current_timestamp on update current_timestamp comment '更新时间',
    primary key (id),
    unique key uk_user_subscribe (user_id, scene)
) engine = innodb comment = '学员订阅关系（一次性订阅额度）';

create table message_send_log
(
    id          bigint       not null comment '主键',
    scene       varchar(32)  not null comment '订阅场景',
    template_id varchar(64)  default null comment '下发使用的模板 id',
    user_id     bigint       not null comment '学员 id',
    openid      varchar(64)  default null comment '接收者 openid',
    content     varchar(255) default null comment '消息内容摘要（thing1 文案，如课程名/提醒语）',
    errcode     int          default null comment '微信返回 errcode（43101=用户未订阅或额度不足）',
    errmsg      varchar(255) default null comment '微信返回 errmsg（含本地失败原因）',
    status      varchar(20)  not null comment '状态：SUCCESS 成功 / FAIL 失败 / SKIP 联调跳过（mock 模式）',
    deleted     tinyint      not null default 0 comment '逻辑删除：0 否 / 1 是',
    created_at  datetime     not null default current_timestamp comment '创建时间',
    updated_at  datetime     not null default current_timestamp on update current_timestamp comment '更新时间',
    primary key (id),
    key idx_msl_scene (scene, created_at),
    key idx_msl_user (user_id)
) engine = innodb comment = '订阅消息下发日志';

delete from message_template where id in (1761500000000001001, 1761500000000001002, 1761500000000001003);
insert into message_template (id, scene, name, template_id, status, remark) values
(1761500000000001001, 'LEARN_REMIND', '学习提醒', null, 'ON', '模板字段：thing1=提醒内容（≤20字）、time2=时间；申请模板时保持字段一致'),
(1761500000000001002, 'EXAM_REMIND', '考试提醒', null, 'ON', '模板字段：thing1=提醒内容（≤20字）、time2=时间；申请模板时保持字段一致'),
(1761500000000001003, 'NEW_COURSE', '新课上线', null, 'ON', '模板字段：thing1=课程名称（≤20字）、time2=时间；申请模板时保持字段一致');
