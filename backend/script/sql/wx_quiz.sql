-- ----------------------------------------------------------------------------
-- 微信刷题小程序 业务建表脚本（MySQL 8.0 / InnoDB / utf8mb4）
--
-- 依据：《微信刷题小程序-需求文档》附录 D（字段级表设计）D.1–D.10，
--       含评审补充的 banner / announcement / agreement 三表，
--       以及附录 D.5 约束引用的 question_version（题目版本快照，见附录 A）。
-- 基座：RuoYi-Vue-Plus 5.6.2（本仓库 backend/，MIT 许可），
--       基座系统表见 script/sql/ry_vue_5.X.sql，需先于本脚本执行。
--
-- 基座映射（附录 D.10 中以下四表由基座系统表承接，不在本脚本重复建表）：
--   admin_user    → sys_user     （后台管理员账号，登录走基座 Sa-Token 体系）
--   role          → sys_role     （角色；附录 G 的 62 个权限码挂 sys_menu.perms，
--                                  角色-权限经 sys_role_menu 关联）
--   operation_log → sys_oper_log （后台操作/审计日志）
--   app_config    → sys_config   （小程序系统配置，key-value）
--
-- 通用约定（与需求文档 C.0 一致）：
--   金额一律为「分」的整数；视频/学习时长一律为「秒」的整数；进度为 0-100 整数；
--   时间统一 datetime；通用列 created_at / updated_at / deleted（0 正常 1 删除）。
--   过程与事实表（练习/考试作答、学时、支付、兑换日志等）不做软删，不设 deleted。
--
-- 命名注意：
--   `user` 与函数名冲突、`order` 为保留字，DDL 及后续 ORM（MyBatis-Plus
--   @TableName("`order`")）中必须始终使用反引号。
-- ----------------------------------------------------------------------------

-- ----------------------------------------------------------------------------
-- D.1 账号
-- ----------------------------------------------------------------------------

-- ----------------------------
-- 学员表（微信小程序端账号，与管理端 sys_user 隔离）
-- ----------------------------
create table `user`
(
    id            bigint unsigned not null auto_increment comment '主键',
    openid        varchar(64)     not null                comment '微信 openid',
    unionid       varchar(64)     default null            comment '开放平台 unionid',
    nickname      varchar(64)     default null            comment '昵称',
    avatar        varchar(512)    default null            comment '头像地址',
    phone         varchar(64)     default null            comment '手机号密文（展示时脱敏）',
    status        tinyint         not null default 1      comment '状态（1 正常 2 注销冷静期 3 已注销 0 禁用）',
    last_login_at datetime        default null            comment '最近登录时间',
    created_at    datetime        not null default current_timestamp comment '创建时间',
    updated_at    datetime        not null default current_timestamp on update current_timestamp comment '更新时间',
    deleted       tinyint         not null default 0      comment '删除标志（0 正常 1 删除）',
    primary key (id),
    unique key uk_openid (openid),
    key idx_unionid (unionid),
    key idx_phone (phone),
    key idx_created_at (created_at)
) engine = innodb default charset = utf8mb4 comment = '学员账号';

-- ----------------------------
-- 学员资料表（一人一条）
-- ----------------------------
create table `user_profile`
(
    id                  bigint unsigned not null auto_increment comment '主键',
    user_id             bigint unsigned not null                comment '学员 id',
    real_name           varchar(32)     default null            comment '姓名',
    company             varchar(128)    default null            comment '单位',
    class_name          varchar(64)     default null            comment '班级',
    target_work_type_id bigint unsigned default null            comment '目标工种 id（work_type.id）',
    remark              varchar(255)    default null            comment '备注',
    created_at          datetime        not null default current_timestamp comment '创建时间',
    updated_at          datetime        not null default current_timestamp on update current_timestamp comment '更新时间',
    deleted             tinyint         not null default 0      comment '删除标志（0 正常 1 删除）',
    primary key (id),
    unique key uk_user_id (user_id)
) engine = innodb default charset = utf8mb4 comment = '学员资料';

-- ----------------------------------------------------------------------------
-- D.2 目录（培训项目 → 工种 → 科目）
-- ----------------------------------------------------------------------------

create table training_project
(
    id          bigint unsigned not null auto_increment comment '主键',
    code        varchar(32)     not null                comment '项目编码',
    name        varchar(64)     not null                comment '项目名称',
    description varchar(255)    default null            comment '描述',
    sort        int             not null default 0      comment '排序',
    status      tinyint         not null default 1      comment '状态（1 启用 0 停用）',
    created_at  datetime        not null default current_timestamp comment '创建时间',
    updated_at  datetime        not null default current_timestamp on update current_timestamp comment '更新时间',
    deleted     tinyint         not null default 0      comment '删除标志（0 正常 1 删除）',
    primary key (id),
    unique key uk_code (code),
    key idx_status_sort (status, sort)
) engine = innodb default charset = utf8mb4 comment = '培训项目';

create table work_type
(
    id          bigint unsigned not null auto_increment comment '主键',
    project_id  bigint unsigned not null                comment '所属培训项目 id',
    code        varchar(32)     not null                comment '工种编码（项目内唯一）',
    name        varchar(64)     not null                comment '工种名称',
    description varchar(255)    default null            comment '描述',
    sort        int             not null default 0      comment '排序',
    status      tinyint         not null default 1      comment '状态（1 启用 0 停用）',
    created_at  datetime        not null default current_timestamp comment '创建时间',
    updated_at  datetime        not null default current_timestamp on update current_timestamp comment '更新时间',
    deleted     tinyint         not null default 0      comment '删除标志（0 正常 1 删除）',
    primary key (id),
    unique key uk_project_code (project_id, code),
    key idx_project_status (project_id, status)
) engine = innodb default charset = utf8mb4 comment = '工种';

create table subject
(
    id          bigint unsigned not null auto_increment comment '主键',
    work_type_id bigint unsigned not null               comment '所属工种 id',
    code        varchar(32)     not null                comment '科目编码（工种内唯一）',
    name        varchar(64)     not null                comment '科目名称',
    sort        int             not null default 0      comment '排序',
    status      tinyint         not null default 1      comment '状态（1 启用 0 停用）',
    created_at  datetime        not null default current_timestamp comment '创建时间',
    updated_at  datetime        not null default current_timestamp on update current_timestamp comment '更新时间',
    deleted     tinyint         not null default 0      comment '删除标志（0 正常 1 删除）',
    primary key (id),
    unique key uk_work_type_code (work_type_id, code),
    key idx_work_type (work_type_id)
) engine = innodb default charset = utf8mb4 comment = '科目';

-- ----------------------------------------------------------------------------
-- D.3 课程与视频
-- ----------------------------------------------------------------------------

-- ----------------------------
-- 课程表（交易与授权的基本单位：视频课时 + 题库）
-- 约束：改价只影响新订单，历史订单价格快照存 `order`.course_snapshot
-- ----------------------------
create table course
(
    id                   bigint unsigned not null auto_increment comment '主键',
    work_type_id         bigint unsigned not null                comment '所属工种 id',
    primary_subject_id   bigint unsigned default null            comment '主科目 id（subject.id）',
    name                 varchar(128)    not null                comment '课程名称',
    cover                varchar(512)    default null            comment '封面图',
    summary              varchar(500)    default null            comment '简介',
    detail               longtext        default null            comment '详情富文本',
    charge_type          tinyint         not null default 1      comment '收费类型（0 免费 1 收费）',
    price                int             not null default 0      comment '现价（分）',
    original_price       int             default null            comment '划线价（分）',
    video_count          int             not null default 0      comment '课时数（随发布更新）',
    total_duration       int             not null default 0      comment '总时长（秒）',
    trial_video_count    int             not null default 0      comment '可试看课时数',
    trial_question_count int             not null default 0      comment '可试做题数',
    status               tinyint         not null default 0      comment '状态（0 草稿 1 上架 2 下架）',
    sort                 int             not null default 0      comment '排序',
    published_at         datetime        default null            comment '上架时间',
    created_at           datetime        not null default current_timestamp comment '创建时间',
    updated_at           datetime        not null default current_timestamp on update current_timestamp comment '更新时间',
    deleted              tinyint         not null default 0      comment '删除标志（0 正常 1 删除）',
    primary key (id),
    key idx_work_type_status_sort (work_type_id, status, sort),
    key idx_subject (primary_subject_id),
    key idx_charge_type (charge_type)
) engine = innodb default charset = utf8mb4 comment = '课程';

create table course_video_chapter
(
    id         bigint unsigned not null auto_increment comment '主键',
    course_id  bigint unsigned not null                comment '课程 id',
    name       varchar(128)    not null                comment '章节名',
    sort       int             not null default 0      comment '排序',
    status     tinyint         not null default 1      comment '状态（1 启用 0 停用）',
    created_at datetime        not null default current_timestamp comment '创建时间',
    updated_at datetime        not null default current_timestamp on update current_timestamp comment '更新时间',
    deleted    tinyint         not null default 0      comment '删除标志（0 正常 1 删除）',
    primary key (id),
    key idx_course_sort (course_id, sort)
) engine = innodb default charset = utf8mb4 comment = '课程视频章节';

-- ----------------------------
-- 视频课时表
-- 约束：transcode_status 不为 2（成功）时禁止发布；
--       已发布课时换片需递增 version 并保留旧版播放地址供在学学员访问
-- ----------------------------
create table course_video
(
    id               bigint unsigned not null auto_increment comment '主键',
    course_id        bigint unsigned not null                comment '课程 id',
    chapter_id       bigint unsigned not null                comment '章节 id',
    title            varchar(128)    not null                comment '课时标题',
    cover            varchar(512)    default null            comment '封面图',
    duration         int             not null default 0      comment '时长（秒）',
    file_id          varchar(128)    default null            comment '云点播 FileId',
    source_url       varchar(512)    default null            comment '源文件私有地址（不对外下发）',
    hls_url          varchar(512)    default null            comment '转码后播放地址（下发前仍需签名）',
    free_trial       tinyint         not null default 0      comment '是否可试看（1 可试看 0 否）',
    sort             int             not null default 0      comment '排序',
    transcode_status tinyint         not null default 0      comment '转码状态（0 待转码 1 转码中 2 成功 3 失败）',
    transcode_error  varchar(500)    default null            comment '转码失败原因',
    status           tinyint         not null default 0      comment '状态（0 草稿 1 已发布 2 已下架）',
    version          int             not null default 1      comment '版本号（换片递增）',
    published_at     datetime        default null            comment '发布时间',
    created_at       datetime        not null default current_timestamp comment '创建时间',
    updated_at       datetime        not null default current_timestamp on update current_timestamp comment '更新时间',
    deleted          tinyint         not null default 0      comment '删除标志（0 正常 1 删除）',
    primary key (id),
    key idx_course_chapter_sort (course_id, chapter_id, sort),
    key idx_transcode (transcode_status)
) engine = innodb default charset = utf8mb4 comment = '课程视频课时';

create table video_task
(
    id           bigint unsigned not null auto_increment comment '主键',
    course_id    bigint unsigned not null                comment '课程 id',
    chapter_id   bigint unsigned not null                comment '章节 id',
    type         tinyint         not null                comment '任务类型（1 看完视频 2 练习N题 3 完成模拟考试 4 学时达标）',
    target_value int             not null default 0      comment '目标值（题数/秒数）',
    sort         int             not null default 0      comment '排序',
    created_at   datetime        not null default current_timestamp comment '创建时间',
    updated_at   datetime        not null default current_timestamp on update current_timestamp comment '更新时间',
    deleted      tinyint         not null default 0      comment '删除标志（0 正常 1 删除）',
    primary key (id),
    key idx_chapter (chapter_id)
) engine = innodb default charset = utf8mb4 comment = '章节任务点';

-- ----------------------------------------------------------------------------
-- D.4 学习过程
-- ----------------------------------------------------------------------------

-- ----------------------------
-- 断点与完成度表
-- 约束（AC-12 防刷）：仅 watched_segments 区间并集增长，
--       拖拽到末尾不增加 watched_seconds；完成判定 ≥90%
-- ----------------------------
create table learning_progress
(
    id                   bigint unsigned not null auto_increment comment '主键',
    user_id              bigint unsigned not null                comment '学员 id',
    course_id            bigint unsigned not null                comment '课程 id',
    video_id             bigint unsigned not null                comment '课时 id',
    last_position_seconds int            not null default 0      comment '最近播放位置（秒）',
    watched_seconds      int             not null default 0      comment '有效观看秒数（已看片段并集）',
    watched_segments     json            default null            comment '已看区间数组，如 [[0,30],[45,80]]',
    progress             tinyint         not null default 0      comment '完成度 0-100',
    completed            tinyint         not null default 0      comment '是否完成（1 完成 0 否）',
    completed_at         datetime        default null            comment '完成时间',
    created_at           datetime        not null default current_timestamp comment '创建时间',
    updated_at           datetime        not null default current_timestamp on update current_timestamp comment '最近上报时间',
    primary key (id),
    unique key uk_user_video (user_id, video_id),
    key idx_course_user (course_id, user_id)
) engine = innodb default charset = utf8mb4 comment = '学习断点与完成度';

-- ----------------------------
-- 学时表
-- 约束（AC-14）：只统计前台播放心跳，暂停/切后台不计入
-- ----------------------------
create table study_record
(
    id               bigint unsigned not null auto_increment comment '主键',
    user_id          bigint unsigned not null                comment '学员 id',
    course_id        bigint unsigned not null                comment '课程 id',
    video_id         bigint unsigned default null            comment '课时 id（NULL 表示按课程汇总的行）',
    study_date       date            not null                comment '学习日期',
    duration_seconds int             not null default 0      comment '当日累计有效秒数',
    created_at       datetime        not null default current_timestamp comment '创建时间',
    updated_at       datetime        not null default current_timestamp on update current_timestamp comment '更新时间',
    primary key (id),
    unique key uk_user_video_date (user_id, video_id, study_date),
    key idx_user_course_date (user_id, course_id, study_date)
) engine = innodb default charset = utf8mb4 comment = '学时统计（按学员×课时×日）';

-- ----------------------------------------------------------------------------
-- D.5 题库
-- ----------------------------------------------------------------------------

create table question_bank
(
    id             bigint unsigned not null auto_increment comment '主键',
    subject_id     bigint unsigned not null                comment '科目 id（subject.id）',
    name           varchar(128)    not null                comment '题库名称',
    cover          varchar(512)    default null            comment '封面图',
    description    varchar(500)    default null            comment '描述',
    question_count int             not null default 0      comment '题目数（随发布更新）',
    status         tinyint         not null default 1      comment '状态（1 启用 0 停用）',
    created_at     datetime        not null default current_timestamp comment '创建时间',
    updated_at     datetime        not null default current_timestamp on update current_timestamp comment '更新时间',
    deleted        tinyint         not null default 0      comment '删除标志（0 正常 1 删除）',
    primary key (id),
    key idx_subject_status (subject_id, status)
) engine = innodb default charset = utf8mb4 comment = '题库';

-- ----------------------------
-- 章节/知识点树（parent_id = 0 为根）
-- ----------------------------
create table chapter
(
    id         bigint unsigned not null auto_increment comment '主键',
    bank_id    bigint unsigned not null                comment '题库 id',
    parent_id  bigint unsigned not null default 0      comment '父章节 id（0 为根）',
    name       varchar(128)    not null                comment '章节名称',
    sort       int             not null default 0      comment '排序',
    status     tinyint         not null default 1      comment '状态（1 启用 0 停用）',
    created_at datetime        not null default current_timestamp comment '创建时间',
    updated_at datetime        not null default current_timestamp on update current_timestamp comment '更新时间',
    deleted    tinyint         not null default 0      comment '删除标志（0 正常 1 删除）',
    primary key (id),
    key idx_bank_parent_sort (bank_id, parent_id, sort)
) engine = innodb default charset = utf8mb4 comment = '题库章节';

-- ----------------------------
-- 题目表
-- 约束：已发布（status=2）题目修改必须生成 question_version 快照；
--       考试试卷引用快照，不随题库变化
-- ----------------------------
create table question
(
    id               bigint unsigned not null auto_increment comment '主键',
    bank_id          bigint unsigned not null                comment '题库 id',
    chapter_id       bigint unsigned not null                comment '章节 id',
    type             tinyint         not null                comment '题型（1 判断 2 单选 3 多选 4 案例 5 简答）',
    stem             text            not null                comment '题干',
    options_json     json            default null            comment '选项数组，如 [{"key":"A","content":"..."}]',
    answer_json      json            not null                comment '答案，如 ["A"]、["A","C"]、true',
    analysis         text            default null            comment '解析',
    difficulty       tinyint         not null default 2      comment '难度（1 易 2 中 3 难）',
    source           varchar(64)     default null            comment '来源',
    syllabus_version varchar(32)     default null            comment '大纲版本',
    status           tinyint         not null default 0      comment '状态（0 草稿 1 待审 2 已发布 3 停用）',
    version          int             not null default 1      comment '版本号（修改递增，供快照引用）',
    created_by       bigint unsigned default null            comment '创建人（sys_user.user_id）',
    created_at       datetime        not null default current_timestamp comment '创建时间',
    updated_at       datetime        not null default current_timestamp on update current_timestamp comment '更新时间',
    deleted          tinyint         not null default 0      comment '删除标志（0 正常 1 删除）',
    primary key (id),
    key idx_bank_chapter_type (bank_id, chapter_id, type, status),
    key idx_status_updated (status, updated_at)
) engine = innodb default charset = utf8mb4 comment = '题目';

-- ----------------------------
-- 题目版本快照表（附录 A 实体，D.5 约束引用；不可变，只插入）
-- ----------------------------
create table question_version
(
    id            bigint unsigned not null auto_increment comment '主键',
    question_id   bigint unsigned not null                comment '题目 id',
    version       int             not null                comment '题目版本号（question.version）',
    snapshot_json json            not null                comment '题目完整快照（题干/选项/答案/解析）',
    operator_id   bigint unsigned default null            comment '操作人（sys_user.user_id）',
    created_at    datetime        not null default current_timestamp comment '创建时间',
    primary key (id),
    unique key uk_question_version (question_id, version)
) engine = innodb default charset = utf8mb4 comment = '题目版本快照';

-- ----------------------------
-- 课程-题库绑定表（解绑做物理删除，不设软删以免与 uk 冲突）
-- ----------------------------
create table course_bank
(
    id         bigint unsigned not null auto_increment comment '主键',
    course_id  bigint unsigned not null                comment '课程 id',
    bank_id    bigint unsigned not null                comment '题库 id',
    is_primary tinyint         not null default 0      comment '是否主题库（1 是 0 否）',
    sort       int             not null default 0      comment '排序',
    created_at datetime        not null default current_timestamp comment '创建时间',
    updated_at datetime        not null default current_timestamp on update current_timestamp comment '更新时间',
    primary key (id),
    unique key uk_course_bank (course_id, bank_id)
) engine = innodb default charset = utf8mb4 comment = '课程-题库绑定';

-- ----------------------------------------------------------------------------
-- D.6 练习与错题
-- ----------------------------------------------------------------------------

create table practice_session
(
    id          bigint unsigned not null auto_increment comment '主键',
    user_id     bigint unsigned not null                comment '学员 id',
    course_id   bigint unsigned not null                comment '课程 id',
    bank_id     bigint unsigned default null            comment '题库 id（错题模式可为空）',
    chapter_id  bigint unsigned default null            comment '章节 id',
    mode        tinyint         not null                comment '练习模式（1 顺序 2 随机 3 章节 4 错题）',
    status      tinyint         not null default 1      comment '状态（1 进行中 2 已结束）',
    total       int             not null default 0      comment '总题数',
    answered    int             not null default 0      comment '已答题数',
    correct     int             not null default 0      comment '答对题数',
    started_at  datetime        not null                comment '开始时间',
    finished_at datetime        default null            comment '结束时间',
    created_at  datetime        not null default current_timestamp comment '创建时间',
    updated_at  datetime        not null default current_timestamp on update current_timestamp comment '更新时间',
    primary key (id),
    key idx_user_course_created (user_id, course_id, created_at)
) engine = innodb default charset = utf8mb4 comment = '练习会话';

create table practice_answer
(
    id          bigint unsigned not null auto_increment comment '主键',
    session_id  bigint unsigned not null                comment '练习会话 id',
    question_id bigint unsigned not null                comment '题目 id',
    user_answer json            default null            comment '学员答案',
    is_correct  tinyint         not null default 0      comment '是否正确（1 对 0 错）',
    duration_ms int             not null default 0      comment '作答耗时（毫秒）',
    answered_at datetime        not null                comment '作答时间',
    created_at  datetime        not null default current_timestamp comment '创建时间',
    primary key (id),
    unique key uk_session_question (session_id, question_id)
) engine = innodb default charset = utf8mb4 comment = '练习作答明细';

create table wrong_book
(
    id            bigint unsigned not null auto_increment comment '主键',
    user_id       bigint unsigned not null                comment '学员 id',
    course_id     bigint unsigned not null                comment '课程 id',
    question_id   bigint unsigned not null                comment '题目 id',
    wrong_count   int             not null default 1      comment '累计答错次数',
    last_wrong_at datetime        not null                comment '最近答错时间',
    mastered      tinyint         not null default 0      comment '已掌握（1 是 0 否）',
    removed       tinyint         not null default 0      comment '已移出错题本（1 是 0 否）',
    created_at    datetime        not null default current_timestamp comment '创建时间',
    updated_at    datetime        not null default current_timestamp on update current_timestamp comment '更新时间',
    primary key (id),
    unique key uk_user_course_question (user_id, course_id, question_id),
    key idx_user_mastered (user_id, mastered)
) engine = innodb default charset = utf8mb4 comment = '错题本';

create table favorite
(
    id          bigint unsigned not null auto_increment comment '主键',
    user_id     bigint unsigned not null                comment '学员 id',
    question_id bigint unsigned not null                comment '题目 id',
    created_at  datetime        not null default current_timestamp comment '收藏时间',
    primary key (id),
    unique key uk_user_question (user_id, question_id)
) engine = innodb default charset = utf8mb4 comment = '收藏';

create table note
(
    id          bigint unsigned not null auto_increment comment '主键',
    user_id     bigint unsigned not null                comment '学员 id',
    question_id bigint unsigned not null                comment '题目 id',
    content     varchar(1000)   not null                comment '笔记内容（一题一条）',
    created_at  datetime        not null default current_timestamp comment '创建时间',
    updated_at  datetime        not null default current_timestamp on update current_timestamp comment '更新时间',
    primary key (id),
    unique key uk_user_question (user_id, question_id)
) engine = innodb default charset = utf8mb4 comment = '题目笔记';

-- ----------------------------------------------------------------------------
-- D.7 考试
-- ----------------------------------------------------------------------------

-- ----------------------------
-- 考试蓝图表
-- 约束（AC-19）：rules_json 校验题型题量与总分一致才允许发布；
--       组卷按章节占比抽题，题量不足直接失败
-- ----------------------------
create table exam_blueprint
(
    id          bigint unsigned not null auto_increment comment '主键',
    course_id   bigint unsigned not null                comment '课程 id',
    name        varchar(128)    not null                comment '蓝图名称',
    duration    int             not null                comment '考试时长（秒）',
    total_score int             not null                comment '总分',
    pass_score  int             not null                comment '及格分',
    rules_json  json            not null                comment '组卷规则（题型/题量/分值/章节占比）',
    status      tinyint         not null default 0      comment '状态（0 草稿 1 已发布 2 停用）',
    version     int             not null default 1      comment '版本号（修改递增）',
    created_at  datetime        not null default current_timestamp comment '创建时间',
    updated_at  datetime        not null default current_timestamp on update current_timestamp comment '更新时间',
    primary key (id),
    key idx_course_status (course_id, status)
) engine = innodb default charset = utf8mb4 comment = '考试蓝图';

create table exam_paper
(
    id             bigint unsigned not null auto_increment comment '主键',
    blueprint_id   bigint unsigned not null                comment '蓝图 id',
    course_id      bigint unsigned not null                comment '课程 id',
    title          varchar(128)    not null                comment '试卷标题',
    question_count int             not null default 0      comment '题目数',
    snapshot_json  json            not null                comment '题目与答案快照',
    status         tinyint         not null default 1      comment '状态（1 有效 0 作废）',
    generated_at   datetime        not null                comment '组卷时间',
    created_at     datetime        not null default current_timestamp comment '创建时间',
    updated_at     datetime        not null default current_timestamp on update current_timestamp comment '更新时间',
    primary key (id),
    key idx_blueprint (blueprint_id)
) engine = innodb default charset = utf8mb4 comment = '考试试卷';

create table exam_paper_question
(
    id               bigint unsigned not null auto_increment comment '主键',
    paper_id         bigint unsigned not null                comment '试卷 id',
    question_id      bigint unsigned not null                comment '题目 id',
    question_version int             not null                comment '引用的题目版本号',
    score            int             not null default 0      comment '该题分值',
    sort             int             not null default 0      comment '题序',
    created_at       datetime        not null default current_timestamp comment '创建时间',
    primary key (id),
    unique key uk_paper_question (paper_id, question_id)
) engine = innodb default charset = utf8mb4 comment = '试卷题目';

create table exam_attempt
(
    id           bigint unsigned not null auto_increment comment '主键',
    paper_id     bigint unsigned not null                comment '试卷 id',
    user_id      bigint unsigned not null                comment '学员 id',
    status       tinyint         not null default 1      comment '状态（1 进行中 2 已交卷 3 超时交卷 4 作废）',
    score        int             default null            comment '得分（交卷判分后写入）',
    passed       tinyint         default null            comment '是否及格（1 及格 0 未及格）',
    started_at   datetime        not null                comment '开考时间',
    submitted_at datetime        default null            comment '交卷时间',
    created_at   datetime        not null default current_timestamp comment '创建时间',
    updated_at   datetime        not null default current_timestamp on update current_timestamp comment '更新时间',
    primary key (id),
    key idx_user_paper (user_id, paper_id),
    key idx_user_created (user_id, created_at)
) engine = innodb default charset = utf8mb4 comment = '考试记录';

create table exam_answer
(
    id          bigint unsigned not null auto_increment comment '主键',
    attempt_id  bigint unsigned not null                comment '考试记录 id',
    question_id bigint unsigned not null                comment '题目 id',
    user_answer json            default null            comment '学员答案（暂存/交卷）',
    score       int             default null            comment '该题得分',
    is_correct  tinyint         default null            comment '是否正确（1 对 0 错；多选漏选按规则判）',
    created_at  datetime        not null default current_timestamp comment '创建时间',
    primary key (id),
    unique key uk_attempt_question (attempt_id, question_id)
) engine = innodb default charset = utf8mb4 comment = '考试作答明细';

-- ----------------------------------------------------------------------------
-- D.8 授权与交易
-- ----------------------------------------------------------------------------

-- ----------------------------
-- 课程授权表（权限核心）
-- 约束：一人一课一条（uk_user_course）；再次开通复活原记录，
--       更新 source/关联单号/生效时间，来源变更写操作日志；
--       end_at 恒为 NULL（长期有效）
-- ----------------------------
create table course_enrollment
(
    id             bigint unsigned not null auto_increment comment '主键',
    user_id        bigint unsigned not null                comment '学员 id',
    course_id      bigint unsigned not null                comment '课程 id',
    order_id       bigint unsigned default null            comment '订单 id（购买来源）',
    redeem_code_id bigint unsigned default null            comment '兑换码 id（兑换来源）',
    source         tinyint         not null                comment '来源（1 购买 2 兑换 3 免费 4 线下 5 赠送 6 手工）',
    start_at       datetime        not null                comment '生效时间',
    end_at         datetime        default null            comment '失效时间（NULL 表示长期有效）',
    status         tinyint         not null default 1      comment '状态（1 生效 2 作废）',
    created_at     datetime        not null default current_timestamp comment '创建时间',
    updated_at     datetime        not null default current_timestamp on update current_timestamp comment '更新时间',
    deleted        tinyint         not null default 0      comment '删除标志（0 正常 1 删除；复活机制下恒为 0）',
    primary key (id),
    unique key uk_user_course (user_id, course_id),
    key idx_user_course_status (user_id, course_id, status)
) engine = innodb default charset = utf8mb4 comment = '课程授权';

-- ----------------------------
-- 订单表（order 为 MySQL 保留字，任何引用必须带反引号）
-- 约束：订单 30 分钟未支付关单（expire_at）；course_snapshot 保存下单时
--       课程名/价格/范围快照，改价不影响历史订单；兑换开通可写 amount=0
--       的开通记录（channel=3）供对账
-- ----------------------------
create table `order`
(
    id              bigint unsigned not null auto_increment comment '主键',
    order_no        varchar(32)     not null                comment '业务单号',
    user_id         bigint unsigned not null                comment '学员 id',
    course_id       bigint unsigned not null                comment '课程 id',
    course_snapshot json            not null                comment '下单时课程快照（名称/价格/视频与题库范围/长期有效/不退款）',
    amount          int             not null                comment '应付金额（分）',
    original_amount int             default null            comment '原价（分）',
    discount_amount int             not null default 0      comment '优惠金额（分）',
    status          tinyint         not null default 0      comment '状态（0 待支付 1 已支付 2 已关闭 3 已取消 4 支付异常）',
    channel         tinyint         not null default 1      comment '渠道（1 微信虚拟支付 2 线下 3 兑换 4 其他）',
    idempotency_key varchar(64)     default null            comment '下单幂等键（UUID，按用户+接口+Key 去重 24h）',
    expire_at       datetime        default null            comment '关单时间（默认下单后 30 分钟）',
    paid_at         datetime        default null            comment '支付时间',
    closed_at       datetime        default null            comment '关闭时间',
    created_at      datetime        not null default current_timestamp comment '创建时间',
    updated_at      datetime        not null default current_timestamp on update current_timestamp comment '更新时间',
    deleted         tinyint         not null default 0      comment '删除标志（0 正常 1 删除）',
    primary key (id),
    unique key uk_order_no (order_no),
    unique key uk_user_idem (user_id, idempotency_key),
    key idx_user_status_created (user_id, status, created_at),
    key idx_course_created (course_id, created_at)
) engine = innodb default charset = utf8mb4 comment = '课程订单';

create table payment_record
(
    id             bigint unsigned not null auto_increment comment '主键',
    order_id       bigint unsigned not null                comment '订单 id',
    order_no       varchar(32)     not null                comment '冗余业务单号（便于对账）',
    transaction_id varchar(64)     not null                comment '渠道流水号',
    amount         int             not null                comment '实付金额（分）',
    channel        tinyint         not null default 1      comment '支付渠道（1 微信虚拟支付）',
    status         tinyint         not null default 0      comment '状态（0 处理中 1 成功 2 失败）',
    raw_json       json            default null            comment '渠道原始报文（回调/查单）',
    notified_at    datetime        default null            comment '回调到达时间',
    created_at     datetime        not null default current_timestamp comment '创建时间',
    primary key (id),
    unique key uk_transaction (transaction_id),
    key idx_order (order_id)
) engine = innodb default charset = utf8mb4 comment = '支付记录';

-- ----------------------------------------------------------------------------
-- D.9 兑换码（开课码）
-- ----------------------------------------------------------------------------

create table redeem_code_batch
(
    id              bigint unsigned not null auto_increment comment '主键',
    batch_no        varchar(32)     not null                comment '批次号',
    name            varchar(64)     not null                comment '批次名称',
    course_id       bigint unsigned not null                comment '关联课程 id（一码对应一门课）',
    code_type       tinyint         not null default 1      comment '码类型（1 一码一用 2 通用多次（P1））',
    total_count     int             not null                comment '计划生成数量',
    generated_count int             not null default 0      comment '已生成数量',
    redeemed_count  int             not null default 0      comment '已核销数量',
    prefix          varchar(16)     default null            comment '码前缀',
    valid_from      datetime        default null            comment '生效时间',
    valid_until     datetime        default null            comment '失效时间',
    channel         varchar(32)     default null            comment '发放渠道（线下/合作方）',
    status          tinyint         not null default 1      comment '状态（1 启用 2 停用）',
    remark          varchar(255)    default null            comment '备注',
    created_by      bigint unsigned not null                comment '创建人（sys_user.user_id）',
    created_at      datetime        not null default current_timestamp comment '创建时间',
    updated_at      datetime        not null default current_timestamp on update current_timestamp comment '更新时间',
    deleted         tinyint         not null default 0      comment '删除标志（0 正常 1 删除）',
    primary key (id),
    unique key uk_batch_no (batch_no),
    key idx_course_status (course_id, status),
    key idx_created_at (created_at)
) engine = innodb default charset = utf8mb4 comment = '兑换码批次';

-- ----------------------------
-- 兑换码表（明文不落库：code_hash = SHA-256(明文+盐)）
-- 并发控制（AC-31）：核销用条件更新保证幂等——
--   UPDATE redeem_code SET status=3, redeemed_by=?, redeemed_at=NOW()
--   WHERE id=? AND status=1;
--   受影响行数为 1 才继续创建授权，否则回滚并返回对应错误码（50401~50405）
-- ----------------------------
create table redeem_code
(
    id               bigint unsigned not null auto_increment comment '主键',
    batch_id         bigint unsigned not null                comment '批次 id',
    course_id        bigint unsigned not null                comment '课程 id（冗余，便于校验）',
    code_hash        char(64)        not null                comment '明文加盐 SHA-256（唯一；明文不落库）',
    code_suffix      char(4)         not null                comment '明文后 4 位（展示与客诉核对）',
    status           tinyint         not null default 1      comment '状态（1 未使用 2 锁定中 3 已兑换 4 已作废 5 已过期）',
    assigned_user_id bigint unsigned default null            comment '预绑定学员 id（P1）',
    redeemed_by      bigint unsigned default null            comment '核销学员 id',
    redeemed_at      datetime        default null            comment '核销时间',
    enrollment_id    bigint unsigned default null            comment '生成的授权记录 id（course_enrollment.id）',
    redeem_ip        varchar(45)     default null            comment '核销 IP',
    redeem_ua        varchar(255)    default null            comment '核销设备信息',
    fail_count       int             not null default 0      comment '该码错误尝试次数',
    valid_from       datetime        default null            comment '生效时间（空则取批次）',
    valid_until      datetime        default null            comment '失效时间（空则取批次）',
    disabled_reason  varchar(200)    default null            comment '作废原因',
    created_by       bigint unsigned default null            comment '生成人（sys_user.user_id）',
    created_at       datetime        not null default current_timestamp comment '创建时间',
    updated_at       datetime        not null default current_timestamp on update current_timestamp comment '更新时间',
    deleted          tinyint         not null default 0      comment '删除标志（0 正常 1 删除）',
    primary key (id),
    unique key uk_code_hash (code_hash),
    key idx_batch_status (batch_id, status),
    key idx_course_status (course_id, status),
    key idx_redeemed (redeemed_by, redeemed_at)
) engine = innodb default charset = utf8mb4 comment = '兑换码';

-- ----------------------------
-- 兑换尝试日志表（限流与防刷，留存不少于 6 个月）
-- ----------------------------
create table redeem_attempt_log
(
    id          bigint unsigned not null auto_increment comment '主键',
    code_masked varchar(32)     not null                comment '脱敏码（如 AB12****EF）',
    user_id     bigint unsigned not null                comment '学员 id',
    ip          varchar(45)     not null                comment '来源 IP',
    result      tinyint         not null                comment '结果（1 成功 2 失败）',
    fail_reason varchar(64)     default null            comment '失败原因（错误码/摘要）',
    created_at  datetime        not null default current_timestamp comment '创建时间',
    primary key (id),
    key idx_user_created (user_id, created_at),
    key idx_code_created (code_masked, created_at),
    key idx_ip_created (ip, created_at)
) engine = innodb default charset = utf8mb4 comment = '兑换尝试日志';

-- ----------------------------------------------------------------------------
-- D.10 售后与运营
-- （admin_user/role/operation_log/app_config 由基座 sys_user/sys_role/
--   sys_oper_log/sys_config 承接，见文件头「基座映射」）
-- ----------------------------------------------------------------------------

create table after_sales_ticket
(
    id          bigint unsigned not null auto_increment comment '主键',
    ticket_no   varchar(32)     not null                comment '工单号',
    user_id     bigint unsigned not null                comment '学员 id',
    order_id    bigint unsigned default null            comment '订单 id（可空）',
    course_id   bigint unsigned default null            comment '课程 id（可空）',
    type        tinyint         not null                comment '类型（1 无法播放 2 未解锁 3 内容错误 4 其他）',
    content     text            not null                comment '问题描述',
    images      json            default null            comment '截图 url 数组',
    status      tinyint         not null default 1      comment '状态（1 待处理 2 处理中 3 已回复 4 已关闭）',
    operator_id bigint unsigned default null            comment '处理人（sys_user.user_id）',
    reply       text            default null            comment '回复内容',
    replied_at  datetime        default null            comment '回复时间',
    created_at  datetime        not null default current_timestamp comment '创建时间',
    updated_at  datetime        not null default current_timestamp on update current_timestamp comment '更新时间',
    deleted     tinyint         not null default 0      comment '删除标志（0 正常 1 删除）',
    primary key (id),
    unique key uk_ticket_no (ticket_no),
    key idx_user_status (user_id, status),
    key idx_status_created (status, created_at)
) engine = innodb default charset = utf8mb4 comment = '售后工单（无退款）';

create table banner
(
    id         bigint unsigned not null auto_increment comment '主键',
    title      varchar(64)     not null                comment '标题',
    image      varchar(512)    not null                comment '图片地址',
    link_type  tinyint         not null default 4      comment '跳转类型（1 课程 2 公告 3 页面 4 无跳转）',
    link_value varchar(255)    default null            comment '跳转目标（课程 id/公告 id/页面路径）',
    sort       int             not null default 0      comment '排序',
    status     tinyint         not null default 1      comment '状态（1 上线 0 下线）',
    start_at   datetime        default null            comment '开始时间',
    end_at     datetime        default null            comment '结束时间（下线或过期后前台不返回）',
    created_at datetime        not null default current_timestamp comment '创建时间',
    updated_at datetime        not null default current_timestamp on update current_timestamp comment '更新时间',
    deleted    tinyint         not null default 0      comment '删除标志（0 正常 1 删除）',
    primary key (id),
    key idx_status_sort (status, sort)
) engine = innodb default charset = utf8mb4 comment = '运营轮播位';

create table announcement
(
    id         bigint unsigned not null auto_increment comment '主键',
    title      varchar(128)    not null                comment '公告标题',
    type       tinyint         not null default 1      comment '类型（1 列表公告 2 弹窗（P1））',
    content    longtext        not null                comment '公告正文（富文本）',
    start_at   datetime        default null            comment '开始时间',
    end_at     datetime        default null            comment '结束时间',
    status     tinyint         not null default 1      comment '状态（1 上线 0 下线）',
    created_at datetime        not null default current_timestamp comment '创建时间',
    updated_at datetime        not null default current_timestamp on update current_timestamp comment '更新时间',
    deleted    tinyint         not null default 0      comment '删除标志（0 正常 1 删除）',
    primary key (id),
    key idx_status_start (status, start_at)
) engine = innodb default charset = utf8mb4 comment = '公告';

create table agreement
(
    id           bigint unsigned not null auto_increment comment '主键',
    type         tinyint         not null                comment '类型（1 用户协议 2 隐私政策 3 购买协议 4 开源许可）',
    version      varchar(32)     not null                comment '版本号',
    content      longtext        not null                comment '协议正文（富文本）',
    status       tinyint         not null default 0      comment '状态（0 草稿 1 已发布）',
    published_at datetime        default null            comment '发布时间',
    created_at   datetime        not null default current_timestamp comment '创建时间',
    updated_at   datetime        not null default current_timestamp on update current_timestamp comment '更新时间',
    deleted      tinyint         not null default 0      comment '删除标志（0 正常 1 删除）',
    primary key (id),
    unique key uk_type_version (type, version)
) engine = innodb default charset = utf8mb4 comment = '协议与政策（按 type 取最新已发布版本，历史版本留存备查）';
