-- 成绩排行榜增量脚本（存量库执行；新库直接执行 wx_quiz.sql 全量脚本）
-- user_profile 增加排行榜匿名/实名开关（FR-E17/FR-AP09：默认匿名，opt-in 实名上榜）
alter table user_profile
    add column rank_opt_in tinyint not null default 0 comment '排行榜实名上榜（FR-E17）：0 默认匿名 / 1 实名显示昵称' after target_work_type;
