// 学员管理类型定义
export interface AppUserVO extends BaseEntity {
  id: string | number;
  /** 微信 openid */
  openid?: string;
  nickname?: string;
  /** 登录用户名（账密账号；微信登录账号为空） */
  username?: string;
  avatar?: string;
  /** 手机号 */
  phone?: string;
  /** 身份证号（脱敏展示） */
  idCard?: string;
  /** NORMAL 正常 / BANNED 禁用 */
  status: string;
  createdAt: string;
  /** 以下为 user_profile 关联填充字段 */
  realName?: string;
  company?: string;
  className?: string;
  targetWorkType?: string;
}

export interface StudentQuery extends PageQuery {
  nickname?: string;
  username?: string;
  phone?: string;
  status?: string;
}

/** 新建学员账密账号表单（FR-A13：五项必填，密码可留空自动生成） */
export interface StudentAccountCreateForm {
  username: string;
  password?: string;
  realName: string;
  idCard: string;
  phone: string;
}

/** 学员扩展资料表单（user_profile，按学员 upsert） */
export interface StudentProfileForm {
  realName?: string;
  company?: string;
  className?: string;
  targetWorkType?: string;
}

/** 课程授权记录 */
export interface EnrollmentVO {
  id: string | number;
  userId: string | number;
  userNickname?: string;
  courseId: string | number;
  courseName?: string;
  orderId?: string | number;
  redeemCodeId?: string | number;
  /** FREE 免费开通 / PURCHASE 在线支付 / REDEEM 兑换码 / OFFLINE 线下收费 / GIFT 赠课 / MANUAL 人工调整 */
  source: string;
  startAt?: string;
  /** ACTIVE 生效中 / REVOKED 已回收 */
  status: string;
  revokedReason?: string;
  createdAt: string;
}

/** 授权来源中文标签 */
export function enrollmentSourceLabel(source?: string): string {
  const map: Record<string, string> = {
    FREE: '免费开通',
    PURCHASE: '在线支付',
    REDEEM: '兑换码',
    OFFLINE: '线下收费',
    GIFT: '赠课',
    MANUAL: '人工调整'
  };
  return map[source || ''] || source || '—';
}
