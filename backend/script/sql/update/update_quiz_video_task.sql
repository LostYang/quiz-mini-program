-- 学习任务点与章节顺序解锁增量脚本（存量库执行；新库直接执行 wx_quiz.sql + wx_quiz_seed.sql）
-- 1) 课程学习模式：FREE 自由学习（默认）/ SEQUENTIAL 顺序解锁（需求 FR-V10/V11）
alter table course
    add column learn_mode varchar(20) not null default 'FREE' comment '学习模式：FREE 自由学习 / SEQUENTIAL 顺序解锁（章节任务点全部完成后解锁下一章）' after sort;

-- 2) 章节任务点配置表（幂等：早期库若已建则跳过）
create table if not exists video_task
(
    id           bigint      not null comment '主键',
    chapter_id   bigint      not null comment '课程视频章节 id（course_video_chapter.id）',
    type         varchar(20) not null comment '类型：VIDEO 视频观看 / PRACTICE 章节练习 / EXAM 模拟考试',
    target_value int         not null default 1 comment '目标值：VIDEO 完成率门槛%（仅展示）/ PRACTICE 做题数 / EXAM 及格次数',
    sort         int         not null default 0 comment '排序号',
    deleted      tinyint     not null default 0 comment '逻辑删除：0 否 / 1 是',
    created_at   datetime    not null default current_timestamp comment '创建时间',
    updated_at   datetime    not null default current_timestamp on update current_timestamp comment '更新时间',
    primary key (id),
    key idx_video_task_chapter (chapter_id, sort)
) engine = innodb comment = '章节任务点（视频/练习/考试，全部完成→章节完成）';
