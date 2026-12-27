// 科目管理类型定义
export interface SubjectVO extends BaseEntity {
  id: string | number;
  workTypeId: string | number;
  name: string;
  code?: string;
  sort: number;
  /** ENABLED 启用 / DISABLED 停用 */
  status: string;
  createdAt: string;
}

export interface SubjectQuery extends PageQuery {
  workTypeId?: string | number;
  name?: string;
  status?: string;
}

export interface SubjectForm {
  id?: string | number;
  workTypeId: string | number | undefined;
  name: string;
  code?: string;
  sort?: number;
  status?: string;
}
