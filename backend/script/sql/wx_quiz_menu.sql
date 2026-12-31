-- ----------------------------------------------------------------------------
-- 刷题小程序业务菜单（配套 wx_quiz.sql 业务表 + ruoyi-quiz 模块）
-- 菜单 ID 号段：1761500000000000001 ~ 1761500000000000999，与基座（17614xxx）不冲突
-- 说明：
--   1. 管理端业务接口前缀 /quiz/**，权限码 quiz:*:*，与 ruoyi-quiz 模块 @SaCheckPermission 对齐；
--   2. 第一切片（课程管理/兑换码批次/兑换码明细/课程授权）已实现后端接口与页面；
--   3. 其余菜单为规划态：页面骨架已建（views/quiz/**），后端接口落地后即可使用；
--   4. 超级管理员（user_id=1）默认拥有全部权限；普通角色需在「系统管理-角色管理」分配。
--   5. 需在 sys_user 默认密码库执行：先 ry_vue.sql（基座）、wx_quiz.sql（业务表），再执行本文件。
-- ----------------------------------------------------------------------------

-- 一、顶级目录：刷题业务
insert into sys_menu values(1761500000000000001, '刷题业务', 0, 2, 'quiz', null, '', 'N', 'Y', 'M', '0', '0', '', 'education', '', '', 103, 1, sysdate(), null, null, '刷题小程序业务管理');

-- 二、数据看板
insert into sys_menu values(1761500000000000011, '数据看板', 1761500000000000001, 1, 'dashboard', 'quiz/dashboard/index', '', 'N', 'Y', 'C', '0', '0', 'quiz:dashboard:view', 'chart', '', '', 103, 1, sysdate(), null, null, '业务数据看板（需求 7.1）');

-- 三、目录与课程
insert into sys_menu values(1761500000000000021, '目录与课程', 1761500000000000001, 2, 'catalog', null, '', 'N', 'Y', 'M', '0', '0', '', 'tree', '', '', 103, 1, sysdate(), null, null, '培训项目/工种/科目/课程/视频（需求 7.2-7.3）');
-- 培训项目管理（规划）
insert into sys_menu values(1761500000000000031, '培训项目管理', 1761500000000000021, 1, 'trainingProject', 'quiz/trainingProject/index', '', 'N', 'Y', 'C', '0', '0', 'quiz:trainingProject:list', 'education', '', '', 103, 1, sysdate(), null, null, '培训项目 CRUD（需求 7.2 FR-CC01）');
-- 工种管理（规划）
insert into sys_menu values(1761500000000000032, '工种管理', 1761500000000000021, 2, 'workType', 'quiz/workType/index', '', 'N', 'Y', 'C', '0', '0', 'quiz:workType:list', 'skill', '', '', 103, 1, sysdate(), null, null, '工种 CRUD（需求 7.2 FR-CC02）');
-- 科目管理（规划）
insert into sys_menu values(1761500000000000033, '科目管理', 1761500000000000021, 3, 'subject', 'quiz/subject/index', '', 'N', 'Y', 'C', '0', '0', 'quiz:subject:list', 'documentation', '', '', 103, 1, sysdate(), null, null, '科目 CRUD（需求 7.2 FR-CC03）');
-- 课程管理（第一切片，已实现）
insert into sys_menu values(1761500000000000034, '课程管理', 1761500000000000021, 4, 'course', 'quiz/course/index', '', 'N', 'Y', 'C', '0', '0', 'quiz:course:list', 'education', '', '', 103, 1, sysdate(), null, null, '课程 CRUD 与上下架（需求 7.2 FR-CC04~14）');
insert into sys_menu values(1761500000000000035, '课程查询', 1761500000000000034, 1, '', null, '', 'N', 'Y', 'F', '0', '0', 'quiz:course:query', '#', '', '', 103, 1, sysdate(), null, null, '');
insert into sys_menu values(1761500000000000036, '课程新增', 1761500000000000034, 2, '', null, '', 'N', 'Y', 'F', '0', '0', 'quiz:course:add', '#', '', '', 103, 1, sysdate(), null, null, '');
insert into sys_menu values(1761500000000000037, '课程修改', 1761500000000000034, 3, '', null, '', 'N', 'Y', 'F', '0', '0', 'quiz:course:edit', '#', '', '', 103, 1, sysdate(), null, null, '含上架/下架与题库绑定维护');
insert into sys_menu values(1761500000000000039, '课程删除', 1761500000000000034, 4, '', null, '', 'N', 'Y', 'F', '0', '0', 'quiz:course:remove', '#', '', '', 103, 1, sysdate(), null, null, '仅可删除从未开通/售出的课程');
-- 视频课程管理（规划）
insert into sys_menu values(1761500000000000038, '视频课程管理', 1761500000000000021, 5, 'video', 'quiz/video/index', '', 'N', 'Y', 'C', '0', '0', 'quiz:video:list', 'component', '', '', 103, 1, sysdate(), null, null, '视频上传/章节/试看（需求 7.3）');

-- 四、题库与考试
insert into sys_menu values(1761500000000000041, '题库与考试', 1761500000000000001, 3, 'exam', null, '', 'N', 'Y', 'M', '0', '0', '', 'documentation', '', '', 103, 1, sysdate(), null, null, '题库/题目/蓝图/考试记录（需求 7.4-7.6）');
-- 题库管理（规划）
insert into sys_menu values(1761500000000000051, '题库管理', 1761500000000000041, 1, 'questionBank', 'quiz/questionBank/index', '', 'N', 'Y', 'C', '0', '0', 'quiz:questionBank:list', 'list', '', '', 103, 1, sysdate(), null, null, '题库 CRUD（需求 7.4 FR-AQ01~02）');
-- 题目管理（规划）
insert into sys_menu values(1761500000000000052, '题目管理', 1761500000000000041, 2, 'question', 'quiz/question/index', '', 'N', 'Y', 'C', '0', '0', 'quiz:question:list', 'edit', '', '', 103, 1, sysdate(), null, null, '题目 CRUD（需求 7.4 FR-AQ03~11）');
-- 题目导入导出（规划）
insert into sys_menu values(1761500000000000053, '题目导入导出', 1761500000000000041, 3, 'questionImport', 'quiz/questionImport/index', '', 'N', 'Y', 'C', '0', '0', 'quiz:question:import', 'excel', '', '', 103, 1, sysdate(), null, null, 'Excel 批量导入导出（需求 7.5）');
-- 考试蓝图（规划）
insert into sys_menu values(1761500000000000054, '考试蓝图', 1761500000000000041, 4, 'examBlueprint', 'quiz/examBlueprint/index', '', 'N', 'Y', 'C', '0', '0', 'quiz:examBlueprint:list', 'form', '', '', 103, 1, sysdate(), null, null, '蓝图 CRUD 与组卷（需求 7.6 FR-AP01~06）');
-- 考试记录（规划）
insert into sys_menu values(1761500000000000055, '考试记录', 1761500000000000041, 5, 'examRecord', 'quiz/examRecord/index', '', 'N', 'Y', 'C', '0', '0', 'quiz:examRecord:list', 'log', '', '', 103, 1, sysdate(), null, null, '考试记录与成绩（需求 7.6 FR-AP07~10）');
-- 纠错工单（已实现：学员端提交 + 管理端处理回复）
insert into sys_menu values(1761500000000000056, '纠错工单', 1761500000000000041, 6, 'feedback', 'quiz/feedback/index', '', 'N', 'Y', 'C', '0', '0', 'quiz:feedback:list', 'message', '', '', 103, 1, sysdate(), null, null, '题目纠错列表与处理回复（需求 7.4 FR-AQ10）');
insert into sys_menu values(1761500000000000057, '工单处理', 1761500000000000056, 1, '', null, '', 'N', 'Y', 'F', '0', '0', 'quiz:feedback:edit', '#', '', '', 103, 1, sysdate(), null, null, '处理状态与回复学员');

-- 五、学员与交易
insert into sys_menu values(1761500000000000061, '学员与交易', 1761500000000000001, 4, 'student', null, '', 'N', 'Y', 'M', '0', '0', '', 'peoples', '', '', 103, 1, sysdate(), null, null, '学员/授权/订单/售后（需求 7.7-7.8）');
-- 学员管理（规划）
insert into sys_menu values(1761500000000000071, '学员管理', 1761500000000000061, 1, 'student', 'quiz/student/index', '', 'N', 'Y', 'C', '0', '0', 'quiz:student:list', 'peoples', '', '', 103, 1, sysdate(), null, null, '学员列表与详情（需求 7.7 FR-AU01~09）');
-- 课程授权（第一切片，已实现）
insert into sys_menu values(1761500000000000072, '课程授权', 1761500000000000061, 2, 'enrollment', 'quiz/enrollment/index', '', 'N', 'Y', 'C', '0', '0', 'quiz:enrollment:list', 'guide', '', '', 103, 1, sysdate(), null, null, '授权查询/手动开通/回收（需求 7.10）');
insert into sys_menu values(1761500000000000073, '手动开通', 1761500000000000072, 1, '', null, '', 'N', 'Y', 'F', '0', '0', 'quiz:enrollment:add', '#', '', '', 103, 1, sysdate(), null, null, '');
insert into sys_menu values(1761500000000000074, '回收授权', 1761500000000000072, 2, '', null, '', 'N', 'Y', 'F', '0', '0', 'quiz:enrollment:revoke', '#', '', '', 103, 1, sysdate(), null, null, '仅限违规/错误开通/转班，不退款');
-- 订单管理（规划）
insert into sys_menu values(1761500000000000075, '订单管理', 1761500000000000061, 3, 'order', 'quiz/order/index', '', 'N', 'Y', 'C', '0', '0', 'quiz:order:list', 'shopping', '', '', 103, 1, sysdate(), null, null, '订单列表与详情（需求 7.8 FR-AO01~11，无退款入口）');
-- 售后工单（规划）
insert into sys_menu values(1761500000000000076, '售后工单', 1761500000000000061, 4, 'afterSales', 'quiz/afterSales/index', '', 'N', 'Y', 'C', '0', '0', 'quiz:afterSales:list', 'message', '', '', 103, 1, sysdate(), null, null, '售后工单处理（需求 7.8 FR-AO04~05，不退款）');
insert into sys_menu values(1761500000000000077, '工单查询', 1761500000000000076, 1, '', null, '', 'N', 'Y', 'F', '0', '0', 'quiz:afterSales:query', '#', '', '', 103, 1, sysdate(), null, null, '');
insert into sys_menu values(1761500000000000078, '工单处理', 1761500000000000076, 2, '', null, '', 'N', 'Y', 'F', '0', '0', 'quiz:afterSales:process', '#', '', '', 103, 1, sysdate(), null, null, '技术修复/补发授权/内容更正，不退款');
-- 电子对账单（已实现：按日汇总/当日明细/Excel 导出，需求 §8.12 FR-AO06/AO07）
insert into sys_menu values(1761500000000000079, '电子对账单', 1761500000000000061, 5, 'reconciliation', 'quiz/reconciliation/index', '', 'N', 'Y', 'C', '0', '0', 'quiz:reconciliation:list', 'excel', '', '', 103, 1, sysdate(), null, null, '财务按日对账单下载（与虚拟支付账单核对，含微信交易号，无退款）');

-- 六、兑换码
insert into sys_menu values(1761500000000000081, '兑换码', 1761500000000000001, 5, 'redeem', null, '', 'N', 'Y', 'M', '0', '0', '', 'money', '', '', 103, 1, sysdate(), null, null, '兑换码批次与明细（需求 7.9）');
-- 兑换码批次（第一切片，已实现）
insert into sys_menu values(1761500000000000091, '兑换码批次', 1761500000000000081, 1, 'batch', 'quiz/redeem/batch/index', '', 'N', 'Y', 'C', '0', '0', 'quiz:redeem:list', 'money', '', '', 103, 1, sysdate(), null, null, '批次创建/进度/停用（需求 7.9 FR-ARC01~02）');
insert into sys_menu values(1761500000000000092, '批次查询', 1761500000000000091, 1, '', null, '', 'N', 'Y', 'F', '0', '0', 'quiz:redeem:query', '#', '', '', 103, 1, sysdate(), null, null, '');
insert into sys_menu values(1761500000000000093, '批次创建', 1761500000000000091, 2, '', null, '', 'N', 'Y', 'F', '0', '0', 'quiz:redeem:add', '#', '', '', 103, 1, sysdate(), null, null, '');
insert into sys_menu values(1761500000000000094, '批次停用', 1761500000000000091, 3, '', null, '', 'N', 'Y', 'F', '0', '0', 'quiz:redeem:disable', '#', '', '', 103, 1, sysdate(), null, null, '含单码作废');
-- 兑换码明细（第一切片，已实现）
insert into sys_menu values(1761500000000000095, '兑换码明细', 1761500000000000081, 2, 'code', 'quiz/redeem/code/index', '', 'N', 'Y', 'C', '0', '0', 'quiz:redeem:list', 'list', '', '', 103, 1, sysdate(), null, null, '码明细/状态/核销记录（需求 7.9 FR-ARC03）');

-- 七、运营内容
insert into sys_menu values(1761500000000000101, '运营内容', 1761500000000000001, 6, 'operation', 'quiz/operation/index', '', 'N', 'Y', 'C', '0', '0', 'quiz:operation:list', 'star', '', '', 103, 1, sysdate(), null, null, 'Banner/公告/推荐位/客服/协议（需求 7.12）');

-- 七(二)、订阅消息（FR-K03：模板配置/消息下发/发送日志）
insert into sys_menu values(1761500000000000102, '订阅消息', 1761500000000000001, 7, 'msgTemplate', 'quiz/msgTemplate/index', '', 'N', 'Y', 'C', '0', '0', 'quiz:msgTemplate:list', 'message', '', '', 103, 1, sysdate(), null, null, '订阅消息模板/下发/日志（需求 FR-K03）');

-- ----------------------------------------------------------------------------
-- 八、按钮级权限补全（页面补全切片：与 ruoyi-quiz 各 Controller @SaCheckPermission 对齐）
--   菜单 ID 号段 1761500000000000111 起；delete 先行保证可重复执行。
--   批次①：培训项目/工种/科目/题库（含题库章节管理，复用题库按钮权限）
-- ----------------------------------------------------------------------------
delete from sys_menu where menu_id between 1761500000000000111 and 1761500000000000126;
insert into sys_menu values(1761500000000000111, '项目查询', 1761500000000000031, 1, '', null, '', 'N', 'Y', 'F', '0', '0', 'quiz:trainingProject:query', '#', '', '', 103, 1, sysdate(), null, null, '');
insert into sys_menu values(1761500000000000112, '项目新增', 1761500000000000031, 2, '', null, '', 'N', 'Y', 'F', '0', '0', 'quiz:trainingProject:add', '#', '', '', 103, 1, sysdate(), null, null, '');
insert into sys_menu values(1761500000000000113, '项目修改', 1761500000000000031, 3, '', null, '', 'N', 'Y', 'F', '0', '0', 'quiz:trainingProject:edit', '#', '', '', 103, 1, sysdate(), null, null, '含启用/停用');
insert into sys_menu values(1761500000000000114, '项目删除', 1761500000000000031, 4, '', null, '', 'N', 'Y', 'F', '0', '0', 'quiz:trainingProject:remove', '#', '', '', 103, 1, sysdate(), null, null, '批量删除，存在下级数据拒绝');
insert into sys_menu values(1761500000000000115, '工种查询', 1761500000000000032, 1, '', null, '', 'N', 'Y', 'F', '0', '0', 'quiz:workType:query', '#', '', '', 103, 1, sysdate(), null, null, '');
insert into sys_menu values(1761500000000000116, '工种新增', 1761500000000000032, 2, '', null, '', 'N', 'Y', 'F', '0', '0', 'quiz:workType:add', '#', '', '', 103, 1, sysdate(), null, null, '');
insert into sys_menu values(1761500000000000117, '工种修改', 1761500000000000032, 3, '', null, '', 'N', 'Y', 'F', '0', '0', 'quiz:workType:edit', '#', '', '', 103, 1, sysdate(), null, null, '含启用/停用');
insert into sys_menu values(1761500000000000118, '工种删除', 1761500000000000032, 4, '', null, '', 'N', 'Y', 'F', '0', '0', 'quiz:workType:remove', '#', '', '', 103, 1, sysdate(), null, null, '批量删除，存在下级数据拒绝');
insert into sys_menu values(1761500000000000119, '科目查询', 1761500000000000033, 1, '', null, '', 'N', 'Y', 'F', '0', '0', 'quiz:subject:query', '#', '', '', 103, 1, sysdate(), null, null, '');
insert into sys_menu values(1761500000000000120, '科目新增', 1761500000000000033, 2, '', null, '', 'N', 'Y', 'F', '0', '0', 'quiz:subject:add', '#', '', '', 103, 1, sysdate(), null, null, '');
insert into sys_menu values(1761500000000000121, '科目修改', 1761500000000000033, 3, '', null, '', 'N', 'Y', 'F', '0', '0', 'quiz:subject:edit', '#', '', '', 103, 1, sysdate(), null, null, '含启用/停用');
insert into sys_menu values(1761500000000000122, '科目删除', 1761500000000000033, 4, '', null, '', 'N', 'Y', 'F', '0', '0', 'quiz:subject:remove', '#', '', '', 103, 1, sysdate(), null, null, '批量删除，存在下级数据拒绝');
insert into sys_menu values(1761500000000000123, '题库查询', 1761500000000000051, 1, '', null, '', 'N', 'Y', 'F', '0', '0', 'quiz:questionBank:query', '#', '', '', 103, 1, sysdate(), null, null, '含章节树查询');
insert into sys_menu values(1761500000000000124, '题库新增', 1761500000000000051, 2, '', null, '', 'N', 'Y', 'F', '0', '0', 'quiz:questionBank:add', '#', '', '', 103, 1, sysdate(), null, null, '含新增章节');
insert into sys_menu values(1761500000000000125, '题库修改', 1761500000000000051, 3, '', null, '', 'N', 'Y', 'F', '0', '0', 'quiz:questionBank:edit', '#', '', '', 103, 1, sysdate(), null, null, '含上架/下架与章节修改');
insert into sys_menu values(1761500000000000126, '题库删除', 1761500000000000051, 4, '', null, '', 'N', 'Y', 'F', '0', '0', 'quiz:questionBank:remove', '#', '', '', 103, 1, sysdate(), null, null, '批量删除，含章节删除');
--   批次②：题目管理（052）/ 导入导出（053，导入权限由菜单本身携带 quiz:question:import）
delete from sys_menu where menu_id between 1761500000000000127 and 1761500000000000131;
insert into sys_menu values(1761500000000000127, '题目查询', 1761500000000000052, 1, '', null, '', 'N', 'Y', 'F', '0', '0', 'quiz:question:query', '#', '', '', 103, 1, sysdate(), null, null, '含题目预览');
insert into sys_menu values(1761500000000000128, '题目新增', 1761500000000000052, 2, '', null, '', 'N', 'Y', 'F', '0', '0', 'quiz:question:add', '#', '', '', 103, 1, sysdate(), null, null, '多题型编辑');
insert into sys_menu values(1761500000000000129, '题目修改', 1761500000000000052, 3, '', null, '', 'N', 'Y', 'F', '0', '0', 'quiz:question:edit', '#', '', '', 103, 1, sysdate(), null, null, '已发布内容变更自动升版留痕，含状态变更');
insert into sys_menu values(1761500000000000130, '题目删除', 1761500000000000052, 4, '', null, '', 'N', 'Y', 'F', '0', '0', 'quiz:question:remove', '#', '', '', 103, 1, sysdate(), null, null, '批量删除');
insert into sys_menu values(1761500000000000131, '题目导出', 1761500000000000053, 1, '', null, '', 'N', 'Y', 'F', '0', '0', 'quiz:question:export', '#', '', '', 103, 1, sysdate(), null, null, '按条件导出 Excel');
--   批次③：订单管理（075）/ 学员管理（071）/ 考试记录（055，列表权限由菜单本身携带）
delete from sys_menu where menu_id between 1761500000000000132 and 1761500000000000138;
insert into sys_menu values(1761500000000000132, '订单查询', 1761500000000000075, 1, '', null, '', 'N', 'Y', 'F', '0', '0', 'quiz:order:query', '#', '', '', 103, 1, sysdate(), null, null, '含订单详情与支付流水');
insert into sys_menu values(1761500000000000133, '订单导出', 1761500000000000075, 2, '', null, '', 'N', 'Y', 'F', '0', '0', 'quiz:order:export', '#', '', '', 103, 1, sysdate(), null, null, '按筛选条件导出对账 Excel');
insert into sys_menu values(1761500000000000134, '线下收款登记', 1761500000000000075, 3, '', null, '', 'N', 'Y', 'F', '0', '0', 'quiz:order:confirm', '#', '', '', 103, 1, sysdate(), null, null, '线下渠道订单登记收款并开通授权');
insert into sys_menu values(1761500000000000135, '学员查询', 1761500000000000071, 1, '', null, '', 'N', 'Y', 'F', '0', '0', 'quiz:student:query', '#', '', '', 103, 1, sysdate(), null, null, '含学员详情与课程授权列表');
insert into sys_menu values(1761500000000000136, '学员编辑', 1761500000000000071, 2, '', null, '', 'N', 'Y', 'F', '0', '0', 'quiz:student:edit', '#', '', '', 103, 1, sysdate(), null, null, '资料维护与账号禁用/启用');
insert into sys_menu values(1761500000000000137, '考试记录查询', 1761500000000000055, 1, '', null, '', 'N', 'Y', 'F', '0', '0', 'quiz:examRecord:query', '#', '', '', 103, 1, sysdate(), null, null, '含作答明细查看');
insert into sys_menu values(1761500000000000138, '考试记录导出', 1761500000000000055, 2, '', null, '', 'N', 'Y', 'F', '0', '0', 'quiz:examRecord:export', '#', '', '', 103, 1, sysdate(), null, null, '按筛选条件导出成绩 Excel');
--   批次④：考试蓝图（054）/ 运营内容（101，列表权限由菜单本身携带）
delete from sys_menu where menu_id between 1761500000000000139 and 1761500000000000146;
insert into sys_menu values(1761500000000000139, '蓝图查询', 1761500000000000054, 1, '', null, '', 'N', 'Y', 'F', '0', '0', 'quiz:examBlueprint:query', '#', '', '', 103, 1, sysdate(), null, null, '含详情与组卷预览');
insert into sys_menu values(1761500000000000140, '蓝图新增', 1761500000000000054, 2, '', null, '', 'N', 'Y', 'F', '0', '0', 'quiz:examBlueprint:add', '#', '', '', 103, 1, sysdate(), null, null, '');
insert into sys_menu values(1761500000000000141, '蓝图修改', 1761500000000000054, 3, '', null, '', 'N', 'Y', 'F', '0', '0', 'quiz:examBlueprint:edit', '#', '', '', 103, 1, sysdate(), null, null, '含启停，修改自动升版');
insert into sys_menu values(1761500000000000142, '蓝图删除', 1761500000000000054, 4, '', null, '', 'N', 'Y', 'F', '0', '0', 'quiz:examBlueprint:remove', '#', '', '', 103, 1, sysdate(), null, null, '');
insert into sys_menu values(1761500000000000143, '运营内容查询', 1761500000000000101, 1, '', null, '', 'N', 'Y', 'F', '0', '0', 'quiz:operation:query', '#', '', '', 103, 1, sysdate(), null, null, '含公告详情');
insert into sys_menu values(1761500000000000144, '运营内容新增', 1761500000000000101, 2, '', null, '', 'N', 'Y', 'F', '0', '0', 'quiz:operation:add', '#', '', '', 103, 1, sysdate(), null, null, 'Banner/公告/每日一练');
insert into sys_menu values(1761500000000000145, '运营内容修改', 1761500000000000101, 3, '', null, '', 'N', 'Y', 'F', '0', '0', 'quiz:operation:edit', '#', '', '', 103, 1, sysdate(), null, null, '含上下线切换');
insert into sys_menu values(1761500000000000146, '运营内容删除', 1761500000000000101, 4, '', null, '', 'N', 'Y', 'F', '0', '0', 'quiz:operation:remove', '#', '', '', 103, 1, sysdate(), null, null, '');
--   批次⑤：订阅消息（102）
delete from sys_menu where menu_id between 1761500000000000147 and 1761500000000000150;
insert into sys_menu values(1761500000000000147, '模板查询', 1761500000000000102, 1, '', null, '', 'N', 'Y', 'F', '0', '0', 'quiz:msgTemplate:query', '#', '', '', 103, 1, sysdate(), null, null, '含订阅人数统计');
insert into sys_menu values(1761500000000000148, '模板修改', 1761500000000000102, 2, '', null, '', 'N', 'Y', 'F', '0', '0', 'quiz:msgTemplate:edit', '#', '', '', 103, 1, sysdate(), null, null, '模板 id 配置与启停');
insert into sys_menu values(1761500000000000149, '消息发送', 1761500000000000102, 3, '', null, '', 'N', 'Y', 'F', '0', '0', 'quiz:msgSend:send', '#', '', '', 103, 1, sysdate(), null, null, '学习/考试提醒与新课上线消息下发');
insert into sys_menu values(1761500000000000150, '发送日志查询', 1761500000000000102, 4, '', null, '', 'N', 'Y', 'F', '0', '0', 'quiz:msgSend:query', '#', '', '', 103, 1, sysdate(), null, null, '');
--   批次⑥：电子对账单（079，列表权限由菜单本身携带）
delete from sys_menu where menu_id between 1761500000000000151 and 1761500000000000152;
insert into sys_menu values(1761500000000000151, '对账单查询', 1761500000000000079, 1, '', null, '', 'N', 'Y', 'F', '0', '0', 'quiz:reconciliation:query', '#', '', '', 103, 1, sysdate(), null, null, '当日对账明细分页（含微信交易号）');
insert into sys_menu values(1761500000000000152, '对账单导出', 1761500000000000079, 2, '', null, '', 'N', 'Y', 'F', '0', '0', 'quiz:reconciliation:export', '#', '', '', 103, 1, sysdate(), null, null, '按日期范围导出对账明细 Excel');
--   批次⑦：学员账密账号（FR-A13/AU10，挂在学员管理 071 下）
delete from sys_menu where menu_id between 1761500000000000153 and 1761500000000000154;
insert into sys_menu values(1761500000000000153, '新建学员账号', 1761500000000000071, 3, '', null, '', 'N', 'Y', 'F', '0', '0', 'quiz:student:add', '#', '', '', 103, 1, sysdate(), null, null, '后台创建账密学员账号（FR-A13），学员免注册直接登录');
insert into sys_menu values(1761500000000000154, '重置学员密码', 1761500000000000071, 4, '', null, '', 'N', 'Y', 'F', '0', '0', 'quiz:student:resetPwd', '#', '', '', 103, 1, sysdate(), null, null, '重置账密学员登录密码，新密码一次性返回');
