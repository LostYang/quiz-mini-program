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
  transcodeStatus: string;
  sort: number;
  status: string;
  createdAt: string;
}

export interface VideoQuery {
  courseId?: string | number;
  chapterId?: string | number;
  title?: string;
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
