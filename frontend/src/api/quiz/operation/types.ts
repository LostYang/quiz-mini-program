// 运营内容管理类型定义（Banner/公告/每日一练）

/** ==================== Banner ==================== */
export interface BannerVO extends BaseEntity {
  id: string | number;
  /** 图片 URL */
  image: string;
  /** 跳转类型：COURSE 课程 / ANNOUNCEMENT 公告 / NONE 无跳转 */
  linkType: string;
  /** 跳转目标（课程 id 或公告 id） */
  linkValue?: string;
  title?: string;
  sort: number;
  /** ON 上线 / OFF 下线 */
  status: string;
  createdAt: string;
}

export interface BannerForm {
  id?: string | number;
  image: string;
  linkType?: string;
  linkValue?: string;
  title?: string;
  sort?: number;
  status?: string;
}

export const BANNER_LINK_TYPE_OPTIONS: { label: string; value: string }[] = [
  { label: '课程', value: 'COURSE' },
  { label: '公告', value: 'ANNOUNCEMENT' },
  { label: '无跳转', value: 'NONE' }
];

export function bannerLinkTypeLabel(linkType?: string): string {
  return BANNER_LINK_TYPE_OPTIONS.find((t) => t.value === linkType)?.label || linkType || '—';
}

/** ==================== 公告 ==================== */
export interface AnnouncementVO extends BaseEntity {
  id: string | number;
  title: string;
  /** 内容（富文本） */
  content: string;
  /** 开始展示时间 */
  startAt?: string;
  /** 结束展示时间 */
  endAt?: string;
  /** ON 上线 / OFF 下线 */
  status: string;
  createdAt: string;
}

export interface AnnouncementQuery extends PageQuery {
  title?: string;
  status?: string;
}

export interface AnnouncementForm {
  id?: string | number;
  title: string;
  content: string;
  startAt?: string;
  endAt?: string;
  status?: string;
}

/** ==================== 每日一练 ==================== */
export interface DailyChallengeVO extends BaseEntity {
  id: string | number;
  /** 练习日期（yyyy-MM-dd） */
  challengeDate: string;
  courseId: string | number;
  /** 课程名称（关联查询填充） */
  courseName?: string;
  /** 题目 id 数组（JSON 数组字符串） */
  questionIds: string;
  createdAt: string;
}

export interface DailyChallengeQuery extends PageQuery {
  courseId?: string | number;
  beginTime?: string;
  endTime?: string;
}

export interface DailyChallengeForm {
  challengeDate?: string;
  courseId: string | number | undefined;
  /** 题目 id 数组（提交时序列化为 JSON 数组字符串） */
  questionIds?: (string | number)[];
}

/** 题目 id 数组字符串解析（失败返回空数组） */
export function parseQuestionIds(questionIds?: string): (string | number)[] {
  if (!questionIds) {
    return [];
  }
  try {
    const parsed = JSON.parse(questionIds);
    return Array.isArray(parsed) ? parsed : [];
  } catch {
    return [];
  }
}

/** ==================== 协议（FR-AC06） ==================== */
export interface AgreementVO extends BaseEntity {
  id: string | number;
  /** 类型：USER / PRIVACY / COURSE / PURCHASE / AFTER_SALES */
  type: string;
  title: string;
  /** 内容（富文本） */
  content: string;
  /** ON 上线 / OFF 下线 */
  status: string;
  createdAt: string;
  updatedAt: string;
}

export interface AgreementForm {
  id?: string | number;
  type?: string;
  title: string;
  content: string;
  status?: string;
}

export const AGREEMENT_TYPE_OPTIONS: { label: string; value: string }[] = [
  { label: '用户协议', value: 'USER' },
  { label: '隐私政策', value: 'PRIVACY' },
  { label: '课程服务协议', value: 'COURSE' },
  { label: '购买协议', value: 'PURCHASE' },
  { label: '售后规则', value: 'AFTER_SALES' }
];

export function agreementTypeLabel(type?: string): string {
  return AGREEMENT_TYPE_OPTIONS.find((t) => t.value === type)?.label || type || '—';
}

/** ==================== 客服信息（FR-AC05） ==================== */
export interface CustomerServiceVO extends BaseEntity {
  id: string | number;
  /** 客服电话 */
  phone?: string;
  /** 客服微信号 */
  wechatId?: string;
  /** 服务时间说明 */
  workTime?: string;
  /** 客服二维码图片 URL */
  qrCode?: string;
  /** ON 展示 / OFF 隐藏 */
  status: string;
  updatedAt: string;
}

export interface CustomerServiceForm {
  phone?: string;
  wechatId?: string;
  workTime?: string;
  qrCode?: string;
  status?: string;
}
