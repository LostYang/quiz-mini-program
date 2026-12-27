-- 协议管理与客服信息增量脚本（存量库执行；新库直接执行 wx_quiz.sql + wx_quiz_seed.sql）
-- 1) 协议表：用户/隐私/课程/购买/售后五种类型，管理端运营内容-协议管理维护（需求 FR-AC06）
create table agreement
(
    id         bigint       not null comment '主键',
    type       varchar(20)  not null comment '类型：USER 用户协议 / PRIVACY 隐私政策 / COURSE 课程服务协议 / PURCHASE 购买协议 / AFTER_SALES 售后规则',
    title      varchar(128) not null comment '标题',
    content    text         not null comment '内容（富文本）',
    status     varchar(20)  not null default 'ON' comment '状态：ON 上线 / OFF 下线',
    deleted    tinyint      not null default 0 comment '逻辑删除：0 否 / 1 是',
    created_at datetime     not null default current_timestamp comment '创建时间',
    updated_at datetime     not null default current_timestamp on update current_timestamp comment '更新时间',
    primary key (id),
    key idx_agreement_type (type)
) engine = innodb comment = '协议（用户/隐私/课程/购买/售后，需求 FR-AC06）';

-- 2) 客服信息表：单行配置，管理端运营内容-客服信息维护，小程序我的页展示（需求 FR-AC05）
create table customer_service
(
    id         bigint       not null comment '主键（固定 1，单行配置）',
    phone      varchar(32)  default null comment '客服电话',
    wechat_id  varchar(64)  default null comment '客服微信号',
    work_time  varchar(128) default null comment '服务时间说明',
    qr_code    varchar(500) default null comment '客服二维码图片 URL',
    status     varchar(20)  not null default 'ON' comment '状态：ON 展示 / OFF 隐藏',
    deleted    tinyint      not null default 0 comment '逻辑删除：0 否 / 1 是',
    created_at datetime     not null default current_timestamp comment '创建时间',
    updated_at datetime     not null default current_timestamp on update current_timestamp comment '更新时间',
    primary key (id)
) engine = innodb comment = '客服信息（需求 FR-AC05，小程序我的页展示）';

-- 3) 协议种子数据（示范文案，正式上线前需法务审核）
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

-- 4) 客服信息种子数据（示范联系方式，上线前替换为实际客服渠道）
insert ignore into customer_service (id, phone, wechat_id, work_time, qr_code, status)
values (1, '400-000-0000', 'anquan-service', '工作日 9:00-18:00', null, 'ON');
