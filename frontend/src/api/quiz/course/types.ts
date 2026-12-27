// 课程管理类型定义
export interface CourseVO extends BaseEntity {
  id: string | number;
  workTypeId: string | number;
  workTypeName: string;
  primarySubjectId: string | number | undefined;
  name: string;
  cover: string;
  summary: string;
  /** FREE 免费 / PAID 收费 */
  chargeType: string;
  /** 价格（分） */
  price: string | number;
  originalPrice: string | number;
  videoCount: number;
  /** 总时长（秒） */
  totalDuration: number;
  trialVideoCount: number;
  trialMinutes: number;
  trialQuestionCount: number;
  /** ON 上架 / OFF 下架 */
  status: string;
  sort: number;
  /** FREE 自由学习 / SEQUENTIAL 顺序解锁 */
  learnMode: string;
  createdAt: string;
}

export interface CourseQuery extends PageQuery {
  workTypeId: string | number | undefined;
  name: string;
  chargeType: string;
  status: string;
}

export interface CourseForm {
  id: string | number | undefined;
  workTypeId: string | number | undefined;
  primarySubjectId: string | number | undefined;
  name: string;
  cover: string;
  summary: string;
  chargeType: string;
  price: string | number | undefined;
  originalPrice: string | number | undefined;
  trialVideoCount: number | undefined;
  trialMinutes: number | undefined;
  trialQuestionCount: number | undefined;
  sort: number | undefined;
  status: string;
  /** FREE 自由学习 / SEQUENTIAL 顺序解锁 */
  learnMode: string;
}

/** 工种下拉选项（小程序端 /api/course/work-types 同源数据，管理端经字典或独立接口维护） */
export interface WorkTypeOptionVO {
  id: string | number;
  projectId: string | number;
  projectName: string;
  name: string;
  sort: number;
}

/** 课程-题库绑定（FR-CC06：一课程可绑多题库，至多一个主题库） */
export interface CourseBankVO {
  id: string | number;
  courseId: string | number;
  bankId: string | number;
  bankName: string;
  /** 0 否 / 1 是 */
  isPrimary: number;
  sort: number;
}

/** 绑定提交项（整体覆盖保存） */
export interface CourseBankForm {
  bankId: string | number;
  isPrimary: number;
  sort: number | undefined;
}
