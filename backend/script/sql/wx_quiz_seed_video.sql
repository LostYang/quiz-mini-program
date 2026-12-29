-- ----------------------------------------------------------------------------
-- 视频课程扩充种子数据（在 wx_quiz.sql + wx_quiz_seed.sql 之后执行）
-- 用途：本地/联调环境的视频课程批量样例；
--      1) 为免费课/冲刺课补充视频章节与课时；
--      2) 新增 2 个工种、3 门新课程（含顺序解锁 SEQUENTIAL、任务点、考试蓝图）；
--      3) 回写 course 冗余统计（video_count / total_duration）。
-- 播放地址均为公网演示外链（http(s) 直出，不走 MinIO/转码），联调可直接播放。
-- 幂等（insert ignore + update），可重复执行。
-- ----------------------------------------------------------------------------

-- ----------------------------
-- 新增工种与科目（高压电工 / 熔化焊接与热切割）
-- ----------------------------
insert ignore into work_type (id, project_id, name, code, description, sort, status)
values (8800000000000020002, 8800000000000010001, '高压电工', 'HJDG', '高压电工作业理论与实操', 2, 'ENABLED'),
       (8800000000000020003, 8800000000000010001, '熔化焊接与热切割', 'RHQG', '熔化焊接与热切割作业理论与实操', 3, 'ENABLED');

insert ignore into subject (id, work_type_id, name, code, sort, status)
values (8800000000000030002, 8800000000000020002, '高压运行与维护理论', 'GYWH', 1, 'ENABLED'),
       (8800000000000030003, 8800000000000020003, '焊接与热切割安全理论', 'HJAQ', 1, 'ENABLED');

-- ----------------------------
-- 新增课程（C 高压电工精讲 / D 焊接精讲 / E 低压实操免费示范）
-- ----------------------------
insert ignore into course (id, work_type_id, primary_subject_id, name, cover, summary, charge_type, price, original_price,
                           video_count, total_duration, trial_video_count, trial_minutes, trial_question_count, status, sort, learn_mode)
values
(8800000000000000902, 8800000000000020002, 8800000000000030002, '高压电工理论精讲课',
 'https://dummyimage.com/600x400/7c3aed/ffffff&text=HJDG-JC',
 '覆盖电力系统基础、高压安全作业技术、典型事故案例与应急处置，顺序解锁学习，配题库与模拟考试。',
 'PAID', 39900, 49900, 8, 1439, 2, 15, 5, 'ON', 4, 'SEQUENTIAL'),
(8800000000000000903, 8800000000000020003, 8800000000000030003, '熔化焊接与热切割精讲课',
 'https://dummyimage.com/600x400/e11d48/ffffff&text=RHQG-JC',
 '气焊气割、电焊作业安全与动火作业管理，配题库与模拟考试。',
 'PAID', 25900, 32900, 6, 190, 1, 0, 3, 'ON', 5, 'FREE'),
(8800000000000000904, 8800000000000020001, 8800000000000030001, '低压电工实操示范免费课',
 'https://dummyimage.com/600x400/0ea5e9/ffffff&text=DYDG-SC',
 '纯视频实操示范课：仪表使用、配电接线、触电急救，登录免费开通。',
 'FREE', 0, null, 3, 135, 0, 0, 0, 'ON', 6, 'FREE');

-- 新课程绑定示范题库（E 免费示范课不绑题库，验证纯视频课空态）
insert ignore into course_bank (id, course_id, bank_id, is_primary, sort)
values (8800000000000000804, 8800000000000000902, 8800000000000000001, 1, 1),
       (8800000000000000805, 8800000000000000903, 8800000000000000001, 1, 1);

-- 新课程考试蓝图（题量/分值与示范蓝图同模板）
insert ignore into exam_blueprint (id, course_id, work_type_id, name, duration, total_score, pass_score, rules_json, version, status)
values (8800000000000003002, 8800000000000000902, 8800000000000020002, '高压电工理论模拟考试',
        20, 100, 60,
        '[{"type":"JUDGE","questionCount":4,"scorePerQuestion":10},{"type":"SINGLE","questionCount":4,"scorePerQuestion":10},{"type":"MULTI","questionCount":4,"scorePerQuestion":5}]',
        1, 'ON'),
       (8800000000000003003, 8800000000000000903, 8800000000000020003, '焊接与热切割理论模拟考试',
        20, 100, 60,
        '[{"type":"JUDGE","questionCount":4,"scorePerQuestion":10},{"type":"SINGLE","questionCount":4,"scorePerQuestion":10},{"type":"MULTI","questionCount":4,"scorePerQuestion":5}]',
        1, 'ON');

-- ----------------------------
-- A. 免费通识课补视频（2 章 6 课时，试看 2）
-- ----------------------------
insert ignore into course_video_chapter (id, course_id, name, sort, status)
values (8800000000000000911, 8800000000000000901, '第一章 安全意识与危险源辨识', 1, 'ON'),
       (8800000000000000912, 8800000000000000901, '第二章 应急处置与消防基础', 2, 'ON');

insert ignore into course_video (id, course_id, chapter_id, title, duration, file_url, free_trial, transcode_status, version, sort, status)
values
(8800000000000000921, 8800000000000000901, 8800000000000000911, '事故成因与海因里希法则（试看）', 33,
 'https://media.w3.org/2010/05/bunny/trailer.mp4', 1, 'SUCCESS', 1, 1, 'ON'),
(8800000000000000922, 8800000000000000901, 8800000000000000911, '危险源辨识与风险分级管控', 60,
 'https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerFun.mp4', 0, 'SUCCESS', 1, 2, 'ON'),
(8800000000000000923, 8800000000000000901, 8800000000000000911, '安全生产责任制与“三管三必须”', 52,
 'https://media.w3.org/2010/05/sintel/trailer.mp4', 0, 'SUCCESS', 1, 3, 'ON'),
(8800000000000000924, 8800000000000000901, 8800000000000000912, '火灾等级与事故报告流程（试看）', 15,
 'https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4', 1, 'SUCCESS', 1, 1, 'ON'),
(8800000000000000925, 8800000000000000901, 8800000000000000912, '灭火器材分类与选用', 15,
 'https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerEscapes.mp4', 0, 'SUCCESS', 1, 2, 'ON'),
(8800000000000000926, 8800000000000000901, 8800000000000000912, '疏散逃生与自救互救', 15,
 'https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerJoyrides.mp4', 0, 'SUCCESS', 1, 3, 'ON');

update course set video_count = 6, total_duration = 190, trial_video_count = 2
where id = 8800000000000000901 and deleted = 0;

-- ----------------------------
-- B. 考前冲刺课补视频（1 章 3 课时，付费无试看）
-- ----------------------------
insert ignore into course_video_chapter (id, course_id, name, sort, status)
values (8800000000000000931, 2136864724491403266, '第一章 考前高频考点串讲', 1, 'ON');

insert ignore into course_video (id, course_id, chapter_id, title, duration, file_url, free_trial, transcode_status, version, sort, status)
values
(8800000000000000941, 2136864724491403266, 8800000000000000931, '判断题高频考点串讲', 596,
 'https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4', 0, 'SUCCESS', 1, 1, 'ON'),
(8800000000000000942, 2136864724491403266, 8800000000000000931, '单选题高频考点串讲', 653,
 'https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ElephantsDream.mp4', 0, 'SUCCESS', 1, 2, 'ON'),
(8800000000000000943, 2136864724491403266, 8800000000000000931, '多选题易错点与答题技巧', 888,
 'https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/Sintel.mp4', 0, 'SUCCESS', 1, 3, 'ON');

update course set video_count = 3, total_duration = 2137
where id = 2136864724491403266 and deleted = 0;

-- ----------------------------
-- C. 高压电工理论精讲课（3 章 8 课时，顺序解锁，试看 2）
-- ----------------------------
insert ignore into course_video_chapter (id, course_id, name, sort, status)
values (8800000000000000951, 8800000000000000902, '第一章 电力系统与高压设备', 1, 'ON'),
       (8800000000000000952, 8800000000000000902, '第二章 高压安全作业技术', 2, 'ON'),
       (8800000000000000953, 8800000000000000902, '第三章 高压事故案例与应急', 3, 'ON');

insert ignore into course_video (id, course_id, chapter_id, title, duration, file_url, free_trial, transcode_status, version, sort, status)
values
(8800000000000000961, 8800000000000000902, 8800000000000000951, '电力系统基本概念（试看）', 33,
 'https://media.w3.org/2010/05/bunny/trailer.mp4', 1, 'SUCCESS', 1, 1, 'ON'),
(8800000000000000962, 8800000000000000902, 8800000000000000951, '高压电器与开关设备', 60,
 'https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerFun.mp4', 0, 'SUCCESS', 1, 2, 'ON'),
(8800000000000000963, 8800000000000000902, 8800000000000000951, '变配电站运行管理', 15,
 'https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4', 0, 'SUCCESS', 1, 3, 'ON'),
(8800000000000000964, 8800000000000000902, 8800000000000000952, '停送电操作与倒闸操作票（试看）', 52,
 'https://media.w3.org/2010/05/sintel/trailer.mp4', 1, 'SUCCESS', 1, 1, 'ON'),
(8800000000000000965, 8800000000000000902, 8800000000000000952, '高压验电、接地与安全遮栏', 15,
 'https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerEscapes.mp4', 0, 'SUCCESS', 1, 2, 'ON'),
(8800000000000000966, 8800000000000000902, 8800000000000000952, '带电作业安全距离', 15,
 'https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerJoyrides.mp4', 0, 'SUCCESS', 1, 3, 'ON'),
(8800000000000000967, 8800000000000000902, 8800000000000000953, '典型高压触电事故案例分析', 596,
 'https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4', 0, 'SUCCESS', 1, 1, 'ON'),
(8800000000000000968, 8800000000000000902, 8800000000000000953, '高压触电急救与应急处置', 653,
 'https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ElephantsDream.mp4', 0, 'SUCCESS', 1, 2, 'ON');

-- ----------------------------
-- D. 熔化焊接与热切割精讲课（2 章 6 课时，试看 1）
-- ----------------------------
insert ignore into course_video_chapter (id, course_id, name, sort, status)
values (8800000000000000971, 8800000000000000903, '第一章 焊接安全基础', 1, 'ON'),
       (8800000000000000972, 8800000000000000903, '第二章 动火作业与职业健康', 2, 'ON');

insert ignore into course_video (id, course_id, chapter_id, title, duration, file_url, free_trial, transcode_status, version, sort, status)
values
(8800000000000000981, 8800000000000000903, 8800000000000000971, '焊接与热切割作业危险源（试看）', 33,
 'https://media.w3.org/2010/05/bunny/trailer.mp4', 1, 'SUCCESS', 1, 1, 'ON'),
(8800000000000000982, 8800000000000000903, 8800000000000000971, '气焊气割安全操作', 60,
 'https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerFun.mp4', 0, 'SUCCESS', 1, 2, 'ON'),
(8800000000000000983, 8800000000000000903, 8800000000000000971, '电焊作业安全要求', 15,
 'https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4', 0, 'SUCCESS', 1, 3, 'ON'),
(8800000000000000984, 8800000000000000903, 8800000000000000972, '动火作业分级审批', 52,
 'https://media.w3.org/2010/05/sintel/trailer.mp4', 0, 'SUCCESS', 1, 1, 'ON'),
(8800000000000000985, 8800000000000000903, 8800000000000000972, '焊接烟尘与职业健康防护', 15,
 'https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerEscapes.mp4', 0, 'SUCCESS', 1, 2, 'ON'),
(8800000000000000986, 8800000000000000903, 8800000000000000972, '焊接防火防爆与应急处置', 15,
 'https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerJoyrides.mp4', 0, 'SUCCESS', 1, 3, 'ON');

-- ----------------------------
-- E. 低压电工实操示范免费课（1 章 3 课时，纯视频无题库）
-- ----------------------------
insert ignore into course_video_chapter (id, course_id, name, sort, status)
values (8800000000000000991, 8800000000000000904, '第一章 实操示范', 1, 'ON');

insert ignore into course_video (id, course_id, chapter_id, title, duration, file_url, free_trial, transcode_status, version, sort, status)
values
(8800000000000000995, 8800000000000000904, 8800000000000000991, '电工仪表使用示范：万用表与兆欧表', 15,
 'https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4', 1, 'SUCCESS', 1, 1, 'ON'),
(8800000000000000996, 8800000000000000904, 8800000000000000991, '低压配电接线操作示范', 60,
 'https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerFun.mp4', 0, 'SUCCESS', 1, 2, 'ON'),
(8800000000000000997, 8800000000000000904, 8800000000000000991, '触电急救心肺复苏实操示范', 60,
 'https://media.w3.org/2010/05/bunny/movie.mp4', 0, 'SUCCESS', 1, 3, 'ON');

-- ----------------------------
-- 章节任务点（VIDEO 完成率门槛 / PRACTICE 做题数 / EXAM 及格次数）
-- C 高压精讲课为 SEQUENTIAL：三章任务点全部完成后解锁下一章
-- ----------------------------
insert ignore into video_task (id, chapter_id, type, target_value, sort)
values
-- 免费通识课
(8800000000000000601, 8800000000000000911, 'VIDEO', 90, 1),
(8800000000000000602, 8800000000000000911, 'PRACTICE', 5, 2),
(8800000000000000603, 8800000000000000912, 'VIDEO', 90, 1),
(8800000000000000604, 8800000000000000912, 'PRACTICE', 5, 2),
-- 考前冲刺课
(8800000000000000605, 8800000000000000931, 'VIDEO', 90, 1),
(8800000000000000606, 8800000000000000931, 'PRACTICE', 10, 2),
-- 原精讲课（示范种子章节）
(8800000000000000619, 8800000000000000201, 'VIDEO', 90, 1),
(8800000000000000620, 8800000000000000201, 'PRACTICE', 5, 2),
(8800000000000000621, 8800000000000000202, 'VIDEO', 90, 1),
(8800000000000000622, 8800000000000000202, 'PRACTICE', 5, 2),
(8800000000000000623, 8800000000000000202, 'EXAM', 1, 3),
-- C 高压电工精讲课（顺序解锁）
(8800000000000000607, 8800000000000000951, 'VIDEO', 90, 1),
(8800000000000000608, 8800000000000000951, 'PRACTICE', 5, 2),
(8800000000000000609, 8800000000000000952, 'VIDEO', 90, 1),
(8800000000000000610, 8800000000000000952, 'PRACTICE', 5, 2),
(8800000000000000611, 8800000000000000953, 'VIDEO', 90, 1),
(8800000000000000612, 8800000000000000953, 'EXAM', 1, 2),
-- D 焊接精讲课
(8800000000000000613, 8800000000000000971, 'VIDEO', 90, 1),
(8800000000000000614, 8800000000000000971, 'PRACTICE', 5, 2),
(8800000000000000615, 8800000000000000972, 'VIDEO', 90, 1),
(8800000000000000616, 8800000000000000972, 'PRACTICE', 5, 2),
(8800000000000000617, 8800000000000000972, 'EXAM', 1, 3),
-- E 实操示范免费课（纯视频）
(8800000000000000618, 8800000000000000991, 'VIDEO', 90, 1);
