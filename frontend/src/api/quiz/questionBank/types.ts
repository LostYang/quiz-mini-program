// 题库管理类型定义
export interface QuestionBankVO extends BaseEntity {
  id: string | number;
  subjectId: string | number;
  name: string;
  cover?: string;
  description?: string;
  /** 题目数（冗余统计） */
  questionCount: number;
  /** ON 上架 / OFF 下架 */
  status: string;
  createdAt: string;
}

export interface QuestionBankQuery extends PageQuery {
  subjectId?: string | number;
  name?: string;
  status?: string;
}

export interface QuestionBankForm {
  id?: string | number;
  subjectId: string | number | undefined;
  name: string;
  cover?: string;
  description?: string;
  status?: string;
}

// 题库章节/知识点
export interface ChapterVO {
  id: string | number;
  bankId: string | number;
  parentId: string | number;
  name: string;
  sort: number;
  createdAt?: string;
  children?: ChapterVO[];
}

export interface ChapterForm {
  id?: string | number;
  bankId: string | number;
  /** 父章节 id，0 为根章节 */
  parentId: string | number;
  name: string;
  sort?: number;
}
