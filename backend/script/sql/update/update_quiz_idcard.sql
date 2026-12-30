-- 首登身份信息绑定增量脚本（存量库执行；新库直接执行 wx_quiz.sql 全量脚本）
-- 1) app_user 增加 id_card：FR-A10 微信登录成功后提示绑定身份证号与手机号，
--    未绑齐前每次登录继续提示（可跳过）；身份证号用于机构实名核验
alter table app_user
    add column id_card varchar(18) default null comment '身份证号（FR-A10 首登绑定提示，机构实名核验用）' after phone,
    add key idx_app_user_id_card (id_card);
