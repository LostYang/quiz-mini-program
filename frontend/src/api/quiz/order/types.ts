// 订单管理类型定义
export interface OrderVO extends BaseEntity {
  id: string | number;
  /** 订单号 */
  orderNo: string;
  /** 学员 id */
  userId: string | number;
  /** 学员昵称 */
  userNickname?: string;
  /** 课程 id */
  courseId: string | number;
  /** 课程名称 */
  courseName?: string;
  /** 实付金额（单位：分） */
  amount: number;
  /** CREATED 待创建 / PENDING 待支付 / PAID 已支付 / CLOSED 已关闭 / FAILED 支付失败 */
  status: string;
  /** WXPAY 微信支付 / REDEEM 兑换码 / OFFLINE 线下收费 / FREE 免费开通 / MANUAL 人工调整 */
  channel: string;
  remark?: string;
  paidAt?: string;
  createdAt: string;
}

/** 支付流水记录 */
export interface PaymentRecordVO {
  id: string | number;
  orderId: string | number;
  /** 第三方交易单号 */
  transactionId?: string;
  /** 金额（单位：分） */
  amount: number;
  channel: string;
  /** SUCCESS 支付成功 / REFUNDED 已退款 */
  status: string;
  /** 原始回调报文 */
  rawJson?: string;
  createdAt: string;
}

/** 订单详情（订单 + 支付记录） */
export interface OrderDetailVO {
  order: OrderVO;
  payments: PaymentRecordVO[];
}

export interface OrderQuery extends PageQuery {
  orderNo?: string;
  userId?: string | number;
  courseId?: string | number;
  status?: string;
  channel?: string;
}

/** 线下收款登记表单 */
export interface OrderOfflineForm {
  remark?: string;
}

/** 订单状态选项 */
export const ORDER_STATUS_OPTIONS: { label: string; value: string }[] = [
  { label: '待创建', value: 'CREATED' },
  { label: '待支付', value: 'PENDING' },
  { label: '已支付', value: 'PAID' },
  { label: '已关闭', value: 'CLOSED' },
  { label: '支付失败', value: 'FAILED' }
];

/** 支付渠道选项 */
export const ORDER_CHANNEL_OPTIONS: { label: string; value: string }[] = [
  { label: '微信支付', value: 'WXPAY' },
  { label: '兑换码', value: 'REDEEM' },
  { label: '线下收费', value: 'OFFLINE' },
  { label: '免费开通', value: 'FREE' },
  { label: '人工调整', value: 'MANUAL' }
];

/** 订单状态中文标签 */
export function orderStatusLabel(status?: string): string {
  return ORDER_STATUS_OPTIONS.find((s) => s.value === status)?.label || status || '—';
}

/** 支付渠道中文标签 */
export function orderChannelLabel(channel?: string): string {
  return ORDER_CHANNEL_OPTIONS.find((c) => c.value === channel)?.label || channel || '—';
}

/** 订单状态标签颜色 */
export function orderStatusTagType(status?: string): 'success' | 'warning' | 'info' | 'danger' {
  switch (status) {
    case 'PAID':
      return 'success';
    case 'PENDING':
    case 'CREATED':
      return 'warning';
    case 'FAILED':
      return 'danger';
    default:
      return 'info';
  }
}

/** 金额分转元展示（保留两位小数） */
export function formatAmount(amount?: number): string {
  if (amount === null || amount === undefined) {
    return '—';
  }
  return (amount / 100).toFixed(2);
}
