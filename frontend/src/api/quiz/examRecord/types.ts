// 考试记录类型定义
export interface ExamAttemptVO extends BaseEntity {
  id: string | number;
  /** 试卷 id */
  paperId: string | number;
  /** 考试蓝图 id */
  blueprintId: string | number;
  courseId: string | number;
  userId: string | number;
  /** IN_PROGRESS 进行中 / SUBMITTED 已交卷 / AUTO_SUBMITTED 超时自动交卷 */
  status: string;
  /** 卷面总分（快照） */
  totalScore: number;
  /** 得分 */
  score?: number;
  /** 是否及格：0 否 / 1 是 / null 未交卷未判 */
  passed?: number | null;
  startedAt: string;
  deadlineAt?: string;
  submittedAt?: string;
  /** 课程名称（关联填充） */
  courseName?: string;
  /** 蓝图名称（关联填充） */
  blueprintName?: string;
  /** 学员昵称（关联填充） */
  nickname?: string;
  createdAt: string;
}

/** 考试作答明细 */
export interface ExamAnswerVO {
  id: string | number;
  attemptId: string | number;
  questionId: string | number;
  /** 学员答案 */
  userAnswer?: string;
  /** 判分时的正确答案快照 */
  answerSnapshot?: string;
  /** 得分 */
  score?: number;
  /** 是否答对：0 答错 / 1 答对 / 2 主观题未判分 */
  isCorrect: number;
  answeredAt?: string;
  /** 题干摘要（前 50 字） */
  stemBrief?: string;
  /** 题型（关联填充） */
  type?: string;
  createdAt?: string;
}

export interface ExamRecordQuery extends PageQuery {
  courseId?: string | number;
  userId?: string | number;
  status?: string;
  passed?: string;
}

/** 考试状态选项 */
export const EXAM_STATUS_OPTIONS: { label: string; value: string }[] = [
  { label: '进行中', value: 'IN_PROGRESS' },
  { label: '已交卷', value: 'SUBMITTED' },
  { label: '超时自动交卷', value: 'AUTO_SUBMITTED' }
];

/** 考试状态中文标签 */
export function examStatusLabel(status?: string): string {
  return EXAM_STATUS_OPTIONS.find((s) => s.value === status)?.label || status || '—';
}

/** 考试状态标签颜色 */
export function examStatusTagType(status?: string): 'success' | 'warning' | 'info' | 'danger' {
  switch (status) {
    case 'SUBMITTED':
      return 'success';
    case 'AUTO_SUBMITTED':
      return 'warning';
    case 'IN_PROGRESS':
      return 'danger';
    default:
      return 'info';
  }
}

/** 题型中文标签 */
export function examQuestionTypeLabel(type?: string): string {
  const map: Record<string, string> = {
    JUDGE: '判断',
    SINGLE: '单选',
    MULTI: '多选',
    CASE: '案例',
    SHORT_ANSWER: '简答'
  };
  return map[type || ''] || type || '—';
}

/** 作答判定中文标签：0 答错 / 1 答对 / 2 主观未判分 */
export function examAnswerJudgeLabel(isCorrect?: number): string {
  switch (isCorrect) {
    case 1:
      return '答对';
    case 0:
      return '答错';
    case 2:
      return '未判分';
    default:
      return '—';
  }
}

/** 作答判定标签颜色 */
export function examAnswerJudgeTagType(isCorrect?: number): 'success' | 'danger' | 'info' {
  switch (isCorrect) {
    case 1:
      return 'success';
    case 0:
      return 'danger';
    case 2:
      return 'info';
    default:
      return 'info';
  }
}
