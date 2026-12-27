import type { PageResult } from '@/api/types';
import type { AxiosPromise } from '@/utils/api-types';
import request from '@/utils/request';
import type { TrainingProjectForm, TrainingProjectQuery, TrainingProjectVO } from './types';

// 查询培训项目分页列表
export function listTrainingProject(query: TrainingProjectQuery): AxiosPromise<PageResult<TrainingProjectVO>> {
  return request({
    url: '/quiz/trainingProject/list',
    method: 'get',
    params: query
  });
}

// 培训项目详情
export function getTrainingProject(id: string | number): AxiosPromise<TrainingProjectVO> {
  return request({
    url: '/quiz/trainingProject/' + id,
    method: 'get'
  });
}

// 新增培训项目
export function addTrainingProject(data: TrainingProjectForm) {
  return request({
    url: '/quiz/trainingProject',
    method: 'post',
    data: data
  });
}

// 修改培训项目
export function updateTrainingProject(data: TrainingProjectForm) {
  return request({
    url: '/quiz/trainingProject',
    method: 'put',
    data: data
  });
}

// 培训项目启用/停用（status: ENABLED 启用 / DISABLED 停用）
export function changeTrainingProjectStatus(id: string | number, status: 'ENABLED' | 'DISABLED') {
  return request({
    url: `/quiz/trainingProject/${id}/status/${status}`,
    method: 'put'
  });
}

// 删除培训项目（批量，项目下存在工种则拒绝）
export function delTrainingProject(ids: (string | number)[] | string) {
  return request({
    url: '/quiz/trainingProject/remove/' + ids,
    method: 'delete'
  });
}
