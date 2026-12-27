// 售后工单类型定义
export interface AfterSalesVO extends BaseEntity {
  id: string | number;
  ticketNo: string;
  userId: string | number;
  nickname?: string;
  orderId: string | number | undefined;
  courseId: string | number | undefined;
  courseName?: string;
  /** 类型：VIDEO 视频无法播放 / ACCOUNT 账号换绑 / UNLOCKED 课程未解锁 / CONTENT 内容错误 / OTHER 其他 */
  type: string;
  content: string;
  reply?: string;
  /** OPEN 待处理 / PROCESSING 处理中 / RESOLVED 已解决 / CLOSED 已关闭 */
  status: string;
  operatorId: string | number | undefined;
  createdAt: string;
  updatedAt?: string;
}

export interface AfterSalesQuery extends PageQuery {
  ticketNo?: string;
  type?: string;
  status?: string;
}

export interface AfterSalesProcessForm {
  /** 处理动作：PROCESSING 处理中 / RESOLVED 已解决 / CLOSED 已关闭 */
  action: string;
  /** 处理回复（必填，学员端可见） */
  reply: string;
}
