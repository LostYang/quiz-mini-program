// 兑换码（批次 + 码明细）类型定义
export interface RedeemCodeBatchVO extends BaseEntity {
  id: string | number;
  batchNo: string;
  name: string;
  courseId: string | number;
  courseName: string;
  /** SINGLE 一码一用（MVP） */
  codeType: string;
  totalCount: number;
  redeemedCount: number;
  prefix: string;
  validFrom: string;
  validUntil: string;
  channel: string;
  /** ACTIVE 进行中 / DISABLED 已停用 */
  status: string;
  createdBy: string | number;
  createdAt: string;
}

export interface RedeemCodeBatchQuery extends PageQuery {
  name: string;
  courseId: string | number | undefined;
  status: string;
}

export interface RedeemCodeBatchForm {
  id: string | number | undefined;
  name: string;
  courseId: string | number | undefined;
  codeType: string;
  /** 生成数量（1-5000） */
  totalCount: number | undefined;
  prefix: string;
  validFrom: string;
  validUntil: string;
  channel: string;
}

/** 明文码（仅批次创建时一次性返回，不可补查） */
export interface RedeemCodePlainVO {
  batchNo: string;
  code: string;
}

export interface RedeemCodeVO extends BaseEntity {
  id: string | number;
  batchId: string | number;
  batchNo: string;
  /** 尾号（明文不可查） */
  codeSuffix: string;
  courseId: string | number;
  courseName: string;
  /** UNUSED 未使用 / LOCKED 兑换中 / REDEEMED 已兑换 / DISABLED 已作废 / EXPIRED 已过期 */
  status: string;
  assignedUserId: string | number | undefined;
  redeemedBy: string | number | undefined;
  redeemedNickname: string;
  redeemedAt: string;
  failCount: number;
  disabledReason: string;
  createdAt: string;
}

export interface RedeemCodeQuery extends PageQuery {
  batchId: string | number | undefined;
  courseId: string | number | undefined;
  status: string;
  codeSuffix: string;
  redeemedBy: string | number | undefined;
}
