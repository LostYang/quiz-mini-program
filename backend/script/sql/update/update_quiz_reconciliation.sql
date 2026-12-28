-- 电子对账单增量脚本（存量库执行；新库直接执行 wx_quiz.sql + wx_quiz_menu.sql 全量脚本）
-- 财务按日对账单：菜单与按钮权限（需求 §8.12 FR-AO06/AO07，无退款流程）
-- 幂等：重复执行先清理旧记录
delete from sys_menu where menu_id in (1761500000000000079, 1761500000000000151, 1761500000000000152);
insert into sys_menu values(1761500000000000079, '电子对账单', 1761500000000000061, 5, 'reconciliation', null, 'quiz/reconciliation/index', 'N', 'Y', 'C', '0', '0', 'quiz:reconciliation:list', 'excel', '', '', 103, 1, sysdate(), null, null, '财务按日对账单下载（与虚拟支付账单核对，含微信交易号，无退款）');
insert into sys_menu values(1761500000000000151, '对账单查询', 1761500000000000079, 1, '', null, '', 'N', 'Y', 'F', '0', '0', 'quiz:reconciliation:query', '#', '', '', 103, 1, sysdate(), null, null, '当日对账明细分页（含微信交易号）');
insert into sys_menu values(1761500000000000152, '对账单导出', 1761500000000000079, 2, '', null, '', 'N', 'Y', 'F', '0', '0', 'quiz:reconciliation:export', '#', '', '', 103, 1, sysdate(), null, null, '按日期范围导出对账明细 Excel');
