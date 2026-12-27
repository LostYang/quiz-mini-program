import type { PageResult } from '@/api/types';
import type { AxiosPromise } from '@/utils/api-types';
import request from '@/utils/request';
import type { SubjectForm, SubjectQuery, SubjectVO } from './types';

// 查询科目分页列表
export function listSubject(query: SubjectQuery): AxiosPromise<PageResult<SubjectVO>> {
  return request({
    url: '/quiz/subject/list',
    method: 'get',
    params: query
  });
}

// 科目详情
export function getSubject(id: string | number): AxiosPromise<SubjectVO> {
  return request({
    url: '/quiz/subject/' + id,
    method: 'get'
  });
}

// 新增科目
export function addSubject(data: SubjectForm) {
  return request({
    url: '/quiz/subject',
    method: 'post',
    data: data
  });
}

// 修改科目
export function updateSubject(data: SubjectForm) {
  return request({
    url: '/quiz/subject',
    method: 'put',
    data: data
  });
}

// 科目启用/停用（status: ENABLED 启用 / DISABLED 停用）
export function changeSubjectStatus(id: string | number, status: 'ENABLED' | 'DISABLED') {
  return request({
    url: `/quiz/subject/${id}/status/${status}`,
    method: 'put'
  });
}

// 删除科目（批量，科目下存在题库则拒绝）
export function delSubject(ids: (string | number)[] | string) {
  return request({
    url: '/quiz/subject/remove/' + ids,
    method: 'delete'
  });
}
