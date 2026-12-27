-- 虚拟支付接入增量脚本（存量库执行；新库直接执行 wx_quiz.sql 全量脚本）
-- 1) app_user 增加 session_key：虚拟支付用户态签名（hmac_sha256(session_key, signData)）依赖，
--    每次登录刷新，session_key 过期（错误码 -15007）时客户端重新 wx.login 即可
alter table app_user
    add column session_key varchar(128) default null comment '微信 session_key（最近一次登录刷新，虚拟支付用户态签名用）' after unionid;
