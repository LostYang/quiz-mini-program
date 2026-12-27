// 纠错工单类型定义（FR-AQ10）
export interface QuestionFeedbackVO extends BaseEntity {
  id: string | number;
  /** 题目 id */
  questionId: string | number;
  /** 题干预览（截断展示） */
  questionStem?: string;
  /** 题库 id */
  bankId: string | number;
  /** 题库名称（关联填充） */
  bankName?: string;
  /** 提交学员 id */
  userId: string | number;
  /** 学员昵称（关联填充） */
  userNickname?: string;
  /** 纠错类型：ANSWER/ANALYSIS/TYPO/IMAGE/OTHER */
  type: string;
  /** 问题描述 */
  content: string;
  /** 状态：PENDING/ACCEPTED/REJECTED/CLOSED */
  status: string;
  /** 处理回复 */
  reply?: string;
  handledAt?: string;
  createdAt: string;
}

export interface QuestionFeedbackQuery extends PageQuery {
  status?: string;
  type?: string;
  bankId?: string | number;
  userId?: string | number;
}

/** 处理工单表单 */
export interface QuestionFeedbackHandleForm {
  id: string | number;
  /** 处理结果：ACCEPTED/REJECTED/CLOSED */
  status: string;
  /** 回复学员（≤1000 字，学员端可见） */
  reply?: string;
}

/** 纠错类型选项 */
export const FEEDBACK_TYPE_OPTIONS: { label: string; value: string }[] = [
  { label: '答案错误', value: 'ANSWER' },
  { label: '解析错误', value: 'ANALYSIS' },
  { label: '错别字', value: 'TYPO' },
  { label: '图片问题', value: 'IMAGE' },
  { label: '其他', value: 'OTHER' }
];

/** 处理结果选项（PENDING 不可由前端直接设置） */
export const FEEDBACK_HANDLE_OPTIONS: { label: string; value: string }[] = [
  { label: '已采纳', value: 'ACCEPTED' },
  { label: '未采纳', value: 'REJECTED' },
  { label: '已关闭', value: 'CLOSED' }
];

/** 状态中文标签 */
export function feedbackStatusLabel(status?: string): string {
  const map: Record<string, string> = {
    PENDING: '处理中',
    ACCEPTED: '已采纳',
    REJECTED: '未采纳',
    CLOSED: '已关闭'
  };
  return map[status || ''] || status || '—';
}

/** 状态标签颜色 */
export function feedbackStatusTagType(status?: string): 'success' | 'warning' | 'info' | 'primary' {
  switch (status) {
    case 'ACCEPTED':
      return 'success';
    case 'PENDING':
      return 'warning';
    case 'REJECTED':
      return 'info';
    case 'CLOSED':
      return 'primary';
    default:
      return 'info';
  }
}

/** 纠错类型中文标签 */
export function feedbackTypeLabel(type?: string): string {
  return FEEDBACK_TYPE_OPTIONS.find((t) => t.value === type)?.label || type || '—';
}
