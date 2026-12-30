-- 首登身份信息绑定增量脚本（存量库执行；新库直接执行 wx_quiz.sql 全量脚本）
-- ⚠ 发版顺序（必须遵守）：先在各环境执行本脚本，再发布依赖 id_card 列的后端新版本；
--   顺序颠倒会导致 /api/auth/login（AppUser 全列查询）报 Unknown column 'id_card'，
--   学员端登录全面失败。app_user 为学员账号表，仅新增可空列与二级索引，无历史数据回填，
--   各环境（含生产）执行耗时与锁表风险可忽略。
-- 1) app_user 增加 id_card：FR-A10 微信登录成功后提示绑定身份证号与手机号，
--    未绑齐前每次登录继续提示（可跳过）；身份证号用于机构实名核验
alter table app_user
    add column id_card varchar(18) default null comment '身份证号（FR-A10 首登绑定提示，机构实名核验用）' after phone,
    add key idx_app_user_id_card (id_card);
