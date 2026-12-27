// 培训项目管理类型定义
export interface TrainingProjectVO extends BaseEntity {
  id: string | number;
  name: string;
  code: string;
  description?: string;
  sort: number;
  /** ENABLED 启用 / DISABLED 停用 */
  status: string;
  createdAt: string;
}

export interface TrainingProjectQuery extends PageQuery {
  name?: string;
  status?: string;
}

export interface TrainingProjectForm {
  id?: string | number;
  name: string;
  code: string;
  description?: string;
  sort?: number;
  status?: string;
}
