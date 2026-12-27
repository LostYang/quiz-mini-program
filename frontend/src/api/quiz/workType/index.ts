import type { PageResult } from '@/api/types';
import type { AxiosPromise } from '@/utils/api-types';
import request from '@/utils/request';
import type { WorkTypeForm, WorkTypeQuery, WorkTypeVO } from './types';

// 查询工种分页列表
export function listWorkType(query: WorkTypeQuery): AxiosPromise<PageResult<WorkTypeVO>> {
  return request({
    url: '/quiz/workType/list',
    method: 'get',
    params: query
  });
}

// 工种详情
export function getWorkType(id: string | number): AxiosPromise<WorkTypeVO> {
  return request({
    url: '/quiz/workType/' + id,
    method: 'get'
  });
}

// 新增工种
export function addWorkType(data: WorkTypeForm) {
  return request({
    url: '/quiz/workType',
    method: 'post',
    data: data
  });
}

// 修改工种
export function updateWorkType(data: WorkTypeForm) {
  return request({
    url: '/quiz/workType',
    method: 'put',
    data: data
  });
}

// 工种启用/停用（status: ENABLED 启用 / DISABLED 停用）
export function changeWorkTypeStatus(id: string | number, status: 'ENABLED' | 'DISABLED') {
  return request({
    url: `/quiz/workType/${id}/status/${status}`,
    method: 'put'
  });
}

// 删除工种（批量，工种下存在科目或课程则拒绝）
export function delWorkType(ids: (string | number)[] | string) {
  return request({
    url: '/quiz/workType/remove/' + ids,
    method: 'delete'
  });
}
