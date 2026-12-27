import type { PageResult } from '@/api/types';
import type { AxiosPromise } from '@/utils/api-types';
import request from '@/utils/request';
import type { AppUserVO, EnrollmentVO, StudentProfileForm, StudentQuery } from './types';

// 查询学员分页列表（昵称/手机号模糊，状态精确）
export function listStudent(query: StudentQuery): AxiosPromise<PageResult<AppUserVO>> {
  return request({
    url: '/quiz/student/list',
    method: 'get',
    params: query
  });
}

// 学员详情（含 user_profile 扩展资料）
export function getStudent(id: string | number): AxiosPromise<AppUserVO> {
  return request({
    url: '/quiz/student/' + id,
    method: 'get'
  });
}

// 查询学员的课程授权列表
export function listStudentEnrollments(id: string | number): AxiosPromise<EnrollmentVO[]> {
  return request({
    url: `/quiz/student/${id}/enrollments`,
    method: 'get'
  });
}

// 学员启用/禁用（status: NORMAL 正常 / BANNED 禁用，禁用后学员端登录失效）
export function changeStudentStatus(id: string | number, status: 'NORMAL' | 'BANNED') {
  return request({
    url: `/quiz/student/${id}/status/${status}`,
    method: 'put'
  });
}

// 更新学员扩展资料（realName/company/className/targetWorkType，按学员 upsert）
export function updateStudentProfile(id: string | number, data: StudentProfileForm) {
  return request({
    url: `/quiz/student/${id}/profile`,
    method: 'put',
    data: data
  });
}
