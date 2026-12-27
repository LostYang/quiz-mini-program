// 考试蓝图类型定义
export interface ExamBlueprintVO extends BaseEntity {
  id: string | number;
  courseId: string | number;
  /** 课程名称（关联查询填充） */
  courseName?: string;
  workTypeId?: string | number;
  name: string;
  /** 考试时长（分钟） */
  duration: number;
  /** 总分 */
  totalScore: number;
  /** 及格线 */
  passScore: number;
  /** 组卷规则 JSON 数组字符串 [{type,questionCount,scorePerQuestion}] */
  rulesJson: string;
  /** 蓝图版本，每次修改 +1 */
  version: number;
  /** ON 启用 / OFF 停用 */
  status: string;
  createdAt: string;
}

/** 组卷规则行 */
export interface BlueprintRule {
  /** 题型：JUDGE/SINGLE/MULTI/CASE/SHORT_ANSWER */
  type: string;
  /** 题量 */
  questionCount: number;
  /** 每题分值 */
  scorePerQuestion: number;
}

export interface ExamBlueprintQuery extends PageQuery {
  courseId?: string | number;
  name?: string;
  status?: string;
}

export interface ExamBlueprintForm {
  id?: string | number;
  courseId: string | number | undefined;
  workTypeId?: string | number;
  name: string;
  duration?: number;
  totalScore?: number;
  passScore?: number;
  rulesJson?: string;
  status?: string;
}

/** 组卷预览题目摘要 */
export interface QuestionBriefVO {
  questionId: string | number;
  type: string;
  stemBrief?: string;
  difficulty?: string;
  score: number;
}

/** 蓝图可配题型选项 */
export const BLUEPRINT_QUESTION_TYPE_OPTIONS: { label: string; value: string }[] = [
  { label: '判断', value: 'JUDGE' },
  { label: '单选', value: 'SINGLE' },
  { label: '多选', value: 'MULTI' },
  { label: '案例', value: 'CASE' },
  { label: '简答', value: 'SHORT_ANSWER' }
];

/** 题型中文标签 */
export function blueprintTypeLabel(type?: string): string {
  return BLUEPRINT_QUESTION_TYPE_OPTIONS.find((t) => t.value === type)?.label || type || '—';
}

/** 题型标签颜色 */
export function blueprintTypeTagType(type?: string): 'primary' | 'success' | 'warning' | 'danger' | 'info' {
  switch (type) {
    case 'JUDGE':
      return 'info';
    case 'SINGLE':
      return 'primary';
    case 'MULTI':
      return 'success';
    case 'CASE':
      return 'warning';
    case 'SHORT_ANSWER':
      return 'danger';
    default:
      return 'info';
  }
}

/** 组卷规则摘要（如：判断×10题×1分；单选×20题×2分） */
export function blueprintRulesSummary(rulesJson?: string): string {
  if (!rulesJson) {
    return '—';
  }
  try {
    const rules = JSON.parse(rulesJson) as BlueprintRule[];
    if (!Array.isArray(rules) || rules.length === 0) {
      return '—';
    }
    return rules.map((r) => `${blueprintTypeLabel(r.type)}×${r.questionCount}题×${r.scorePerQuestion}分`).join('；');
  } catch {
    return '规则格式错误';
  }
}
