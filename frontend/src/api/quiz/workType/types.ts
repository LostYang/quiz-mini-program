// 工种管理类型定义
export interface WorkTypeVO extends BaseEntity {
  id: string | number;
  projectId: string | number;
  projectName?: string;
  name: string;
  code: string;
  description?: string;
  sort: number;
  /** ENABLED 启用 / DISABLED 停用 */
  status: string;
  createdAt: string;
}

export interface WorkTypeQuery extends PageQuery {
  projectId?: string | number;
  name?: string;
  status?: string;
}

export interface WorkTypeForm {
  id?: string | number;
  projectId: string | number | undefined;
  name: string;
  code: string;
  description?: string;
  sort?: number;
  status?: string;
}
