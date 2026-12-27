// 课程授权类型定义
export interface EnrollmentVO extends BaseEntity {
  id: string | number;
  userId: string | number;
  userNickname: string;
  courseId: string | number;
  courseName: string;
  orderId: string | number | undefined;
  redeemCodeId: string | number | undefined;
  /** 来源：PURCHASE 在线购买 / REDEEM 兑换码 / FREE 免费 / MANUAL 手动 / OFFLINE 线下 */
  source: string;
  startAt: string;
  /** ACTIVE 生效 / REVOKED 已回收 */
  status: string;
  revokedReason: string;
  createdAt: string;
}

export interface EnrollmentQuery extends PageQuery {
  userId: string | number | undefined;
  userNickname: string;
  courseId: string | number | undefined;
  source: string;
  status: string;
}

export interface EnrollmentForm {
  userId: string | number | undefined;
  courseId: string | number | undefined;
  source: string | undefined;
  /** 回收原因（回收时必填） */
  revokedReason: string | undefined;
}

/** 批量开通结果条目（FR-AU05） */
export interface BatchGrantItemVO {
  phone: string;
  userId: string | number | undefined;
  /** GRANTED 已开通 / ALREADY 已拥有 / NOT_FOUND 未找到学员 / DUPLICATE 手机号对应多人 / ERROR 失败 */
  status: string;
  reason: string;
}

/** 批量开通结果汇总（FR-AU05） */
export interface BatchGrantResultVO {
  total: number;
  granted: number;
  skipped: number;
  failed: number;
  items: BatchGrantItemVO[];
}
