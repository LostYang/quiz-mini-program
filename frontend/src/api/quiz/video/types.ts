// 视频章节/课时类型（对应 /quiz/video/**）
export interface ChapterVO {
  id: string;
  courseId: string;
  name: string;
  sort: number;
  status: string;
}

export interface ChapterForm {
  id?: string;
  courseId: string | number;
  name: string;
  sort?: number;
}

export interface VideoVO {
  id: string;
  courseId: string;
  chapterId: string;
  title: string;
  duration: number;
  fileUrl: string;
  freeTrial: number;
  /** PENDING 待转码 / PROCESSING 转码中 / SUCCESS 成功 / FAILED 失败（FR-AV02） */
  transcodeStatus: string;
  /** 最近一次转码失败原因（FR-AV13） */
  transcodeError?: string;
  /** 转码尝试次数（含重试累计） */
  transcodeAttempts?: number;
  sort: number;
  status: string;
  createdAt: string;
}

export interface VideoQuery {
  courseId?: string | number;
  chapterId?: string | number;
  title?: string;
  transcodeStatus?: string;
  pageNum?: number;
  pageSize?: number;
}

export interface VideoForm {
  id?: string;
  courseId: string | number;
  chapterId: string | number;
  title: string;
  duration: number;
  fileUrl?: string;
  freeTrial?: number;
  sort?: number;
  status?: string;
}

// ---------- 章节任务点（FR-V10/V11） ----------

export interface TaskVO {
  id: string;
  chapterId: string;
  /** VIDEO 视频观看 / PRACTICE 章节练习 / EXAM 模拟考试 */
  type: string;
  targetValue: number;
  sort: number;
}

export interface TaskForm {
  /** VIDEO 视频观看 / PRACTICE 章节练习 / EXAM 模拟考试 */
  type: string;
  targetValue: number;
}
