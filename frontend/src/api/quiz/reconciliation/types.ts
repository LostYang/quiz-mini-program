// 电子对账单类型定义（需求 §8.12 FR-AO06/AO07）
/** 按日汇总行（口径：当日已支付订单；金额单位分） */
export interface ReconciliationDailyVO {
  /** 日期 yyyy-MM-dd（按支付时间归日） */
  date: string;
  /** 虚拟支付单数（WXPAY） */
  wxpayCount: number;
  /** 虚拟支付金额（分） */
  wxpayAmount: number;
  /** 线下收款单数（OFFLINE） */
  offlineCount: number;
  /** 线下收款金额（分） */
  offlineAmount: number;
  /** 兑换码开通单数（REDEEM，0 元） */
  redeemCount: number;
  /** 免费开通单数（FREE，0 元） */
  freeCount: number;
  /** 手动开通单数（MANUAL，0 元） */
  manualCount: number;
  /** 当日订单总数 */
  totalCount: number;
  /** 当日实付金额合计（分） */
  totalAmount: number;
}

/** 对账明细行（当日已支付订单 + 微信交易号） */
export interface ReconciliationDetailVO {
  id: string | number;
  orderNo: string;
  /** 微信虚拟支付交易号（非 WXPAY 渠道为空） */
  transactionId?: string;
  userId: string | number;
  userNickname?: string;
  courseName?: string;
  /** 实付金额（分） */
  amount: number;
  channel: string;
  remark?: string;
  paidAt?: string;
  createdAt?: string;
}

/** 对账单汇总/导出查询参数 */
export interface ReconciliationQuery {
  beginDate?: string;
  endDate?: string;
}
