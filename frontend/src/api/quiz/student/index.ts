import type { PageResult } from '@/api/types';
import type { AxiosPromise } from '@/utils/api-types';
import request from '@/utils/request';
import type { AppUserVO, EnrollmentVO, StudentAccountCreateForm, StudentProfileForm, StudentQuery } from './types';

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

// 新建学员账密账号（FR-A13：五项录入，密码留空自动生成；返回明文初始密码一次性展示）
export function createStudentAccount(data: StudentAccountCreateForm): AxiosPromise<string> {
  return request({
    url: '/quiz/student',
    method: 'post',
    data: data
  });
}

// 重置学员登录密码（仅账密账号；返回明文新密码一次性展示）
export function resetStudentPassword(id: string | number): AxiosPromise<string> {
  return request({
    url: `/quiz/student/${id}/password`,
    method: 'put'
  });
}
