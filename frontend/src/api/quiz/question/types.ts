// 题目管理类型定义

/** 选项结构（optionsJson 数组元素） */
export interface QuestionOption {
  key: string;
  content: string;
  isCorrect?: boolean;
  sort?: number;
  /** 选项图片 URL（设备图/安全标识图，FR-C08） */
  image?: string;
}

export interface QuestionVO extends BaseEntity {
  id: string | number;
  bankId: string | number;
  chapterId?: string | number;
  /** JUDGE 判断 / SINGLE 单选 / MULTI 多选 / CASE 案例 / SHORT_ANSWER 简答 */
  type: string;
  stem: string;
  /** 题干图片 URL 数组 JSON 字符串（FR-C08） */
  stemImages?: string;
  /** 选项数组 JSON 字符串 [{key,content,isCorrect,sort,image}] */
  optionsJson?: string;
  /** 答案数组 JSON 字符串：单选 ["A"]、多选 ["A","B"]、判断 ["R"]/["W"]、简答参考答案数组 */
  answerJson?: string;
  analysis?: string;
  /** 解析图片 URL 数组 JSON 字符串（FR-C08） */
  analysisImages?: string;
  /** EASY 简单 / MEDIUM 中等 / HARD 困难 */
  difficulty: string;
  source?: string;
  syllabusVersion?: string;
  /** DRAFT 草稿 / PUBLISHED 已发布 / OFF 已下架 */
  status: string;
  /** 题目版本号，已发布内容变更 +1 并留痕 */
  version: number;
  createdAt: string;
}

export interface QuestionQuery extends PageQuery {
  bankId?: string | number;
  chapterId?: string | number;
  type?: string;
  difficulty?: string;
  status?: string;
  stem?: string;
}

export interface QuestionForm {
  id?: string | number;
  bankId: string | number | undefined;
  chapterId?: string | number;
  type: string;
  stem: string;
  stemImages?: string;
  optionsJson?: string;
  answerJson?: string;
  analysis?: string;
  analysisImages?: string;
  difficulty?: string;
  source?: string;
  syllabusVersion?: string;
  status?: string;
}

/** 题型选项 */
export const QUESTION_TYPE_OPTIONS = [
  { value: 'JUDGE', label: '判断' },
  { value: 'SINGLE', label: '单选' },
  { value: 'MULTI', label: '多选' },
  { value: 'CASE', label: '案例' },
  { value: 'SHORT_ANSWER', label: '简答' }
] as const;

/** 难度选项 */
export const QUESTION_DIFFICULTY_OPTIONS = [
  { value: 'EASY', label: '简单' },
  { value: 'MEDIUM', label: '中等' },
  { value: 'HARD', label: '困难' }
] as const;

/** 题型显示名 */
export const questionTypeLabel = (type: string) => QUESTION_TYPE_OPTIONS.find((t) => t.value === type)?.label || type;

/** 难度显示名 */
export const questionDifficultyLabel = (d: string) => QUESTION_DIFFICULTY_OPTIONS.find((x) => x.value === d)?.label || d;
