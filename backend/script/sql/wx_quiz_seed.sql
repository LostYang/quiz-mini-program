-- ----------------------------------------------------------------------------
-- 微信刷题小程序 演示种子数据（在 wx_quiz.sql 建表后执行）
-- 用途：本地/联调环境的课程目录、题库题目、考试蓝图、视频课时样例；
--      幂等（insert ignore），可重复执行。
-- ----------------------------------------------------------------------------

-- ----------------------------
-- 目录：培训项目 → 工种 → 科目 → 题库 → 章节
-- ----------------------------
insert ignore into training_project (id, name, code, description, sort, status)
values (8800000000000010001, '特种作业', 'CZYY', '特种作业操作证培训（应急管理厅）', 1, 'ENABLED');

insert ignore into work_type (id, project_id, name, code, description, sort, status)
values (8800000000000020001, 8800000000000010001, '低压电工', 'DYDG', '低压电工作业理论与实操', 1, 'ENABLED');

insert ignore into subject (id, work_type_id, name, code, sort, status)
values (8800000000000030001, 8800000000000020001, '安全生产理论知识', 'LTAQ', 1, 'ENABLED');

insert ignore into question_bank (id, subject_id, name, description, question_count, status)
values (8800000000000000001, 8800000000000030001, '低压电工理论题库', '安全生产理论知识（判断/单选/多选）', 20, 'ON');

insert ignore into chapter (id, bank_id, parent_id, name, sort)
values (8800000000000000101, 8800000000000000001, 0, '安全用电基础知识', 1),
       (8800000000000000102, 8800000000000000001, 0, '法律法规与安全管理', 2);

-- ----------------------------
-- 题目：JUDGE×6 / SINGLE×8 / MULTI×6（章节一 8 题、章节二 12 题）
-- ----------------------------
insert ignore into question (id, bank_id, chapter_id, type, stem, options_json, answer_json, analysis, difficulty, source, status, version)
values
-- 判断题（章节一）
(8800000000000001001, 8800000000000000001, 8800000000000000101, 'JUDGE',
 '发现有人触电时，可以直接用手把触电者拉开使其脱离电源。',
 '[{"key":"R","content":"正确","isCorrect":false,"sort":1},{"key":"W","content":"错误","isCorrect":true,"sort":2}]',
 '["W"]', '严禁徒手接触触电者，应先切断电源，或用干燥的绝缘物挑开电线，防止施救人员触电。', 'EASY', '示范题库', 'PUBLISHED', 1),
(8800000000000001002, 8800000000000000001, 8800000000000000101, 'JUDGE',
 '使用绝缘电阻表测量绝缘电阻前，应将被测设备停电并验电确认无电压。',
 '[{"key":"R","content":"正确","isCorrect":true,"sort":1},{"key":"W","content":"错误","isCorrect":false,"sort":2}]',
 '["R"]', '绝缘电阻表输出直流高压，带电测量会损坏仪表并危及人身安全，必须先停电、验电、放电。', 'EASY', '示范题库', 'PUBLISHED', 1),
(8800000000000001003, 8800000000000000001, 8800000000000000101, 'JUDGE',
 '电气设备着火时，可以用水直接扑灭。',
 '[{"key":"R","content":"正确","isCorrect":false,"sort":1},{"key":"W","content":"错误","isCorrect":true,"sort":2}]',
 '["W"]', '水导电，用水扑灭带电火灾会造成触电，应先断电，选用干粉、二氧化碳等不导电灭火器材。', 'EASY', '示范题库', 'PUBLISHED', 1),
-- 判断题（章节二）
(8800000000000001004, 8800000000000000001, 8800000000000000102, 'JUDGE',
 '生产经营单位可以将生产经营项目、场所、设备发包或者出租给不具备安全生产条件的单位或个人。',
 '[{"key":"R","content":"正确","isCorrect":false,"sort":1},{"key":"W","content":"错误","isCorrect":true,"sort":2}]',
 '["W"]', '《安全生产法》第四十九条：禁止将生产经营项目、场所、设备发包或出租给不具备安全生产条件或者相应资质的单位或个人。', 'EASY', '示范题库', 'PUBLISHED', 1),
(8800000000000001005, 8800000000000000001, 8800000000000000102, 'JUDGE',
 '特种作业人员必须经专门的安全技术培训并考核合格，取得特种作业操作证后方可上岗作业。',
 '[{"key":"R","content":"正确","isCorrect":true,"sort":1},{"key":"W","content":"错误","isCorrect":false,"sort":2}]',
 '["R"]', '《安全生产法》第三十条：特种作业人员必须持证上岗，做到培训、考核、发证相统一。', 'EASY', '示范题库', 'PUBLISHED', 1),
(8800000000000001006, 8800000000000000001, 8800000000000000102, 'JUDGE',
 '使用梯子进行登高作业时，梯子与地面的夹角以 60 度左右为宜。',
 '[{"key":"R","content":"正确","isCorrect":true,"sort":1},{"key":"W","content":"错误","isCorrect":false,"sort":2}]',
 '["R"]', '梯子与地面夹角约 60°（ roughly 1:2 的水平/垂直比），并设专人扶梯监护，防止滑倒。', 'MEDIUM', '示范题库', 'PUBLISHED', 1),
-- 单选题（章节一）
(8800000000000001011, 8800000000000000001, 8800000000000000101, 'SINGLE',
 '我国规定的安全电压等级中，不包括（　）。',
 '[{"key":"A","content":"12V","isCorrect":false,"sort":1},{"key":"B","content":"24V","isCorrect":false,"sort":2},{"key":"C","content":"36V","isCorrect":false,"sort":3},{"key":"D","content":"65V","isCorrect":true,"sort":4}]',
 '["D"]', '安全电压等级为 42V、36V、24V、12V、6V，65V 不在其中。', 'EASY', '示范题库', 'PUBLISHED', 1),
(8800000000000001012, 8800000000000000001, 8800000000000000101, 'SINGLE',
 '电流对人体伤害最危险的途径是（　）。',
 '[{"key":"A","content":"左手到双脚","isCorrect":true,"sort":1},{"key":"B","content":"右手到双脚","isCorrect":false,"sort":2},{"key":"C","content":"左手到右手","isCorrect":false,"sort":3},{"key":"D","content":"左脚到右脚","isCorrect":false,"sort":4}]',
 '["A"]', '左手到双脚的电流途径经过心脏区域，电流对心脏的影响最大，危险性最高。', 'MEDIUM', '示范题库', 'PUBLISHED', 1),
(8800000000000001013, 8800000000000000001, 8800000000000000101, 'SINGLE',
 '一般场合下，电气设备保护接地的接地电阻要求不大于（　）Ω。',
 '[{"key":"A","content":"3","isCorrect":false,"sort":1},{"key":"B","content":"4","isCorrect":true,"sort":2},{"key":"C","content":"10","isCorrect":false,"sort":3},{"key":"D","content":"30","isCorrect":false,"sort":4}]',
 '["B"]', 'TN/TT 系统中一般保护接地电阻不大于 4Ω；独立避雷针等特殊场合另有规定。', 'MEDIUM', '示范题库', 'PUBLISHED', 1),
-- 单选题（章节二）
(8800000000000001021, 8800000000000000001, 8800000000000000102, 'SINGLE',
 '《安全生产法》规定，生产经营单位的（　）对本单位的安全生产工作全面负责。',
 '[{"key":"A","content":"主要负责人","isCorrect":true,"sort":1},{"key":"B","content":"安全总监","isCorrect":false,"sort":2},{"key":"C","content":"分管负责人","isCorrect":false,"sort":3},{"key":"D","content":"工会主席","isCorrect":false,"sort":4}]',
 '["A"]', '《安全生产法》第五条：主要负责人对本单位安全生产工作全面负责，是安全生产第一责任人。', 'EASY', '示范题库', 'PUBLISHED', 1),
(8800000000000001022, 8800000000000000001, 8800000000000000102, 'SINGLE',
 '特种作业操作证有效期为 6 年，每（　）年复审一次。',
 '[{"key":"A","content":"6","isCorrect":false,"sort":1},{"key":"B","content":"2","isCorrect":false,"sort":2},{"key":"C","content":"1","isCorrect":false,"sort":3},{"key":"D","content":"3","isCorrect":true,"sort":4}]',
 '["D"]', '特种作业操作证有效期 6 年，每 3 年复审 1 次；离开特种作业岗位 6 个月以上需重新考核。', 'EASY', '示范题库', 'PUBLISHED', 1),
(8800000000000001023, 8800000000000000001, 8800000000000000102, 'SINGLE',
 '安全生产中的“三违”是指违章指挥、违章作业和（　）。',
 '[{"key":"A","content":"违反纪律","isCorrect":false,"sort":1},{"key":"B","content":"违反操作规程","isCorrect":false,"sort":2},{"key":"C","content":"违反劳动纪律","isCorrect":true,"sort":3},{"key":"D","content":"违反法律法规","isCorrect":false,"sort":4}]',
 '["C"]', '“三违”＝违章指挥、违章作业、违反劳动纪律。', 'EASY', '示范题库', 'PUBLISHED', 1),
(8800000000000001024, 8800000000000000001, 8800000000000000102, 'SINGLE',
 '发生生产安全事故后，单位负责人接到报告后应当于（　）小时内向县级以上应急管理部门报告。',
 '[{"key":"A","content":"24","isCorrect":false,"sort":1},{"key":"B","content":"1","isCorrect":true,"sort":2},{"key":"C","content":"12","isCorrect":false,"sort":3},{"key":"D","content":"2","isCorrect":false,"sort":4}]',
 '["B"]', '《生产安全事故报告和调查处理条例》：事故发生后单位负责人 1 小时内报告，不得迟报、漏报、谎报。', 'EASY', '示范题库', 'PUBLISHED', 1),
(8800000000000001025, 8800000000000000001, 8800000000000000102, 'SINGLE',
 '低压验电笔一般适用于检验（　）V 以下的导体是否带电。',
 '[{"key":"A","content":"500","isCorrect":true,"sort":1},{"key":"B","content":"1000","isCorrect":false,"sort":2},{"key":"C","content":"250","isCorrect":false,"sort":3},{"key":"D","content":"10000","isCorrect":false,"sort":4}]',
 '["A"]', '低压验电笔适用于 500V 以下电压等级，超范围应使用高压验电器并保持安全距离。', 'EASY', '示范题库', 'PUBLISHED', 1),
-- 多选题（章节一）
(8800000000000001031, 8800000000000000001, 8800000000000000101, 'MULTI',
 '防止直接接触触电的防护措施有（　）。',
 '[{"key":"A","content":"绝缘","isCorrect":true,"sort":1},{"key":"B","content":"屏护","isCorrect":true,"sort":2},{"key":"C","content":"保持安全距离","isCorrect":true,"sort":3},{"key":"D","content":"湿手操作","isCorrect":false,"sort":4}]',
 '["A","B","C"]', '直接接触触电防护：绝缘、屏护、间距（安全距离）等基本措施；湿手操作是典型的违章行为。', 'EASY', '示范题库', 'PUBLISHED', 1),
(8800000000000001032, 8800000000000000001, 8800000000000000101, 'MULTI',
 '触电急救的基本原则包括（　）。',
 '[{"key":"A","content":"迅速脱离电源","isCorrect":true,"sort":1},{"key":"B","content":"就地抢救","isCorrect":true,"sort":2},{"key":"C","content":"准确对症处理","isCorrect":true,"sort":3},{"key":"D","content":"等救护车到达后再处理","isCorrect":false,"sort":4}]',
 '["A","B","C"]', '八字原则“迅速、就地、准确、坚持”；现场急救分秒必争，不能等待而贻误抢救时机。', 'EASY', '示范题库', 'PUBLISHED', 1),
-- 多选题（章节二）
(8800000000000001033, 8800000000000000001, 8800000000000000102, 'MULTI',
 '下列属于安全用电“禁止行为”的有（　）。',
 '[{"key":"A","content":"私拉乱接电线","isCorrect":true,"sort":1},{"key":"B","content":"用铜丝代替熔断器熔丝","isCorrect":true,"sort":2},{"key":"C","content":"使用经检验合格的电气设备","isCorrect":false,"sort":3},{"key":"D","content":"定期试验漏电保护器","isCorrect":false,"sort":4}]',
 '["A","B"]', '私拉乱接、铜丝代熔丝均为典型违章；使用合格设备与定期试验漏保属于正确做法。', 'EASY', '示范题库', 'PUBLISHED', 1),
(8800000000000001034, 8800000000000000001, 8800000000000000102, 'MULTI',
 '生产经营单位的从业人员有权对本单位安全生产工作中存在的问题提出（　）。',
 '[{"key":"A","content":"批评","isCorrect":true,"sort":1},{"key":"B","content":"检举","isCorrect":true,"sort":2},{"key":"C","content":"控告","isCorrect":true,"sort":3},{"key":"D","content":"处罚","isCorrect":false,"sort":4}]',
 '["A","B","C"]', '《安全生产法》第五十七条：从业人员有权对本单位安全生产问题提出批评、检举、控告。', 'EASY', '示范题库', 'PUBLISHED', 1),
(8800000000000001035, 8800000000000000001, 8800000000000000102, 'MULTI',
 '电气火灾的特点有（　）。',
 '[{"key":"A","content":"燃烧猛烈","isCorrect":true,"sort":1},{"key":"B","content":"蔓延迅速","isCorrect":true,"sort":2},{"key":"C","content":"容易伴随触电危险","isCorrect":false,"sort":3},{"key":"D","content":"不会发生爆炸","isCorrect":false,"sort":4}]',
 '["A","B"]', '题库口径：燃烧猛烈、蔓延快；带电灭火存在触电风险，且电气火灾可引发爆炸，C/D 表述均不作为本口径。', 'MEDIUM', '示范题库', 'PUBLISHED', 1),
(8800000000000001036, 8800000000000000001, 8800000000000000102, 'MULTI',
 '下列属于特种作业的有（　）。',
 '[{"key":"A","content":"电工作业","isCorrect":true,"sort":1},{"key":"B","content":"焊接与热切割作业","isCorrect":true,"sort":2},{"key":"C","content":"高处作业","isCorrect":true,"sort":3},{"key":"D","content":"办公室文员作业","isCorrect":false,"sort":4}]',
 '["A","B","C"]', '特种作业目录含电工作业、焊接与热切割作业、高处作业等；普通文员不属于特种作业。', 'EASY', '示范题库', 'PUBLISHED', 1);

-- ----------------------------
-- 课程与题库绑定（三个课程共用示范题库）
-- ----------------------------
insert ignore into course (id, work_type_id, primary_subject_id, name, cover, summary, charge_type, price, original_price,
                           video_count, total_duration, trial_video_count, trial_minutes, trial_question_count, status, sort)
values
(2136864912828235778, 8800000000000020001, 8800000000000030001, '低压电工理论精讲课',
 'https://dummyimage.com/600x400/2f6bff/ffffff&text=DYDG-JC',
 '覆盖安全用电基础、触电急救、法律法规与安全管理，配 20 题题库与模拟考试，适合取证系统学习。',
 'PAID', 29900, 39900, 3, 540, 1, 0, 0, 'ON', 1),
(2136864724491403266, 8800000000000020001, 8800000000000030001, '低压电工考前冲刺课',
 'https://dummyimage.com/600x400/ff7d1a/ffffff&text=DYDG-CC',
 '考前高频考点串讲与刷题冲刺，未开通可试做 5 题。',
 'PAID', 19900, 25900, 0, 0, 0, 0, 5, 'ON', 2),
(8800000000000000901, 8800000000000020001, 8800000000000030001, '安全生产通识免费课',
 'https://dummyimage.com/600x400/31c48d/ffffff&text=AQTS-FREE',
 '面向全员的安全意识通识课，登录后免费开通，可试做 10 题。',
 'FREE', 0, null, 0, 0, 0, 0, 10, 'ON', 3);

insert ignore into course_bank (id, course_id, bank_id, is_primary, sort)
values (8800000000000000801, 2136864912828235778, 8800000000000000001, 1, 1),
       (8800000000000000802, 2136864724491403266, 8800000000000000001, 1, 1),
       (8800000000000000803, 8800000000000000901, 8800000000000000001, 1, 1);

-- ----------------------------
-- 考试蓝图：总分 100 = 判断 4×10 + 单选 4×10 + 多选 4×5，时长 20 分钟，及格 60
-- ----------------------------
insert ignore into exam_blueprint (id, course_id, work_type_id, name, duration, total_score, pass_score, rules_json, version, status)
values (8800000000000003001, 2136864912828235778, 8800000000000020001, '低压电工理论模拟考试',
        20, 100, 60,
        '[{"type":"JUDGE","questionCount":4,"scorePerQuestion":10},{"type":"SINGLE","questionCount":4,"scorePerQuestion":10},{"type":"MULTI","questionCount":4,"scorePerQuestion":5}]',
        1, 'ON');

-- ----------------------------
-- 视频课时（精讲课两章三课时，示范播放地址）
-- ----------------------------
insert ignore into course_video_chapter (id, course_id, name, sort, status)
values (8800000000000000201, 2136864912828235778, '第一章 安全用电基础', 1, 'ON'),
       (8800000000000000202, 2136864912828235778, '第二章 触电急救与防护', 2, 'ON');

insert ignore into course_video (id, course_id, chapter_id, title, duration, file_url, free_trial, transcode_status, version, sort, status)
values
(8800000000000000211, 2136864912828235778, 8800000000000000201, '安全用电基本概念（试看）', 180,
 'https://media.w3.org/2010/05/sintel/trailer.mp4', 1, 'SUCCESS', 1, 1, 'ON'),
(8800000000000000212, 2136864912828235778, 8800000000000000201, '电气事故与触电类型', 300,
 'https://media.w3.org/2010/05/bunny/movie.mp4', 0, 'SUCCESS', 1, 2, 'ON'),
(8800000000000000221, 2136864912828235778, 8800000000000000202, '触电急救实操要点', 60,
 'https://media.w3.org/2010/05/bunny/movie.mp4', 0, 'SUCCESS', 1, 1, 'ON');

-- ----------------------------
-- 协议（用户/隐私/课程/购买/售后，需求 FR-AC06；内容为示范文案，正式上线前需法务审核）
-- ----------------------------
insert ignore into agreement (id, type, title, content, status)
values (8800000000000000301, 'USER', '用户服务协议',
'<p>欢迎使用本小程序。注册登录即表示您已阅读并同意本协议。</p><p><b>一、账号</b></p><p>本服务以微信身份标识识别学员账号，仅用于课程学习记录与课程授权。请勿出借、转让账号。</p><p><b>二、使用规范</b></p><p>课程内容（视频、题库）仅供购买账号本人在线学习，禁止录制、下载、传播或用于商业用途。</p><p><b>三、服务变更</b></p><p>平台可能对课程内容与服务进行更新或调整；重大变更将提前公告。</p>', 'ON'),
       (8800000000000000302, 'PRIVACY', '隐私政策',
'<p>我们重视并依法保护您的个人信息。</p><p><b>一、收集的信息</b></p><p>微信 openid/unionid、头像与昵称（可选授权）、手机号（可选绑定）、学习记录、观看进度、答题记录、课程授权与支付订单信息。</p><p><b>二、用途</b></p><p>仅用于身份识别、课程学习记录同步、订单与售后处理、必要的运营统计。</p><p><b>三、保存期限</b></p><p>账号注销后个人信息按法律法规处理；交易记录按法定期限保留。</p>', 'ON'),
       (8800000000000000303, 'COURSE', '课程服务协议',
'<p><b>一、服务内容</b></p><p>课程包含视频课时、配套题库与模拟考试，开通后即可学习。</p><p><b>二、有效期</b></p><p>课程开通后长期有效，不设到期日，也不做续费。</p><p><b>三、课程更新</b></p><p>课程内容按机构策略持续更新；新增课程需另行开通，不属于已购课程范围。</p><p><b>四、使用限制</b></p><p>课程内容仅限购买账号本人在线学习，禁止录制与传播。</p>', 'ON'),
       (8800000000000000304, 'PURCHASE', '购买协议',
'<p><b>一、虚拟内容</b></p><p>本课程为虚拟内容服务（视频+题库），支付成功后即时开通。</p><p><b>二、长期有效</b></p><p>购买后长期有效，不设到期日。</p><p><b>三、不支持退款</b></p><p>虚拟内容开通后不支持退款；支付成功但课程未解锁等异常情况，可通过售后工单或客服处理。</p>', 'ON'),
       (8800000000000000305, 'AFTER_SALES', '售后规则',
'<p><b>一、售后范围</b></p><p>视频无法播放、账号换绑、课程未解锁、内容错误等。</p><p><b>二、处理方式</b></p><p>技术修复、补发课程授权、内容更正、客服回复。</p><p><b>三、退款说明</b></p><p>本产品不提供退款操作；因机构原因重复扣款等特殊情况，按支付渠道规则处理。</p>', 'ON');

-- ----------------------------
-- 客服信息（单行配置，需求 FR-AC05；小程序我的页展示）
-- ----------------------------
insert ignore into customer_service (id, phone, wechat_id, work_time, qr_code, status)
values (1, '400-000-0000', 'anquan-service', '工作日 9:00-18:00', null, 'ON');
