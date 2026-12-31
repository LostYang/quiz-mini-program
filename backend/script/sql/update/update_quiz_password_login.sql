-- 账密登录增量脚本（存量库执行；新库直接执行 wx_quiz.sql + wx_quiz_menu.sql 全量脚本）
-- ⚠ 发版顺序（必须遵守）：先在各环境执行本脚本，再发布依赖 username/password_hash 列的后端新版本；
--   顺序颠倒会导致 /api/auth/login（AppUser 全列查询）报 Unknown column 'username'，
--   学员端登录全面失败。app_user 仅新增可空列与唯一索引，无历史数据回填，锁表风险可忽略。
-- 1) app_user 增加 username / password_hash（FR-A11/A12 账密注册登录，微信登录账号两列为空）
--    注意：username 唯一索引允许多个 NULL（微信账号不受影响）
alter table app_user
    add column username varchar(30) default null comment '登录用户名（FR-A11/A12 账密登录；微信登录账号为空；全局唯一）' after unionid,
    add column password_hash varchar(100) default null comment '登录密码哈希（BCrypt；微信登录账号为空）' after username,
    add unique key uk_app_user_username (username);
-- 1.1) openid 改为可空：账密注册账号无 openid（Field 'openid' doesn't have a default value 会导致注册失败）
alter table app_user
    modify column openid varchar(64) default null comment '微信 openid（账密注册账号为空，唯一索引允许多个 NULL）';
-- 2) 学员管理下新增按钮权限（FR-AU10 新建学员账号 / 重置密码）
delete from sys_menu where menu_id between 1761500000000000153 and 1761500000000000154;
insert into sys_menu values(1761500000000000153, '新建学员账号', 1761500000000000071, 3, '', null, '', 'N', 'Y', 'F', '0', '0', 'quiz:student:add', '#', '', '', 103, 1, sysdate(), null, null, '后台创建账密学员账号（FR-A13），学员免注册直接登录');
insert into sys_menu values(1761500000000000154, '重置学员密码', 1761500000000000071, 4, '', null, '', 'N', 'Y', 'F', '0', '0', 'quiz:student:resetPwd', '#', '', '', 103, 1, sysdate(), null, null, '重置账密学员登录密码，新密码一次性返回');
