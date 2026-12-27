import type { PageResult } from '@/api/types';
import type { AxiosPromise } from '@/utils/api-types';
import request from '@/utils/request';
import type { BatchGrantResultVO, EnrollmentForm, EnrollmentQuery, EnrollmentVO } from './types';

// 查询课程授权分页列表
export function listEnrollment(query: EnrollmentQuery): AxiosPromise<PageResult<EnrollmentVO>> {
  return request({
    url: '/quiz/enrollment/list',
    method: 'get',
    params: query
  });
}

// 手动开通课程授权（幂等：已拥有不重复开通）
export function grantEnrollment(data: EnrollmentForm) {
  return request({
    url: '/quiz/enrollment',
    method: 'post',
    data: data
  });
}

// 回收课程授权（原因必填，不退款）
export function revokeEnrollment(data: EnrollmentForm) {
  return request({
    url: '/quiz/enrollment/revoke',
    method: 'put',
    data: data
  });
}

// 批量开通（粘贴手机号名单，FR-AU05）
export function batchGrantEnrollment(data: { courseId: string | number; source: string; phones: string[] }): AxiosPromise<BatchGrantResultVO> {
  return request({
    url: '/quiz/enrollment/batch',
    method: 'post',
    data: data
  });
}

// 批量开通 Excel 导入（FormData：file + courseId + source）
export function batchImportEnrollment(data: FormData): AxiosPromise<BatchGrantResultVO> {
  return request({
    url: '/quiz/enrollment/batch/import',
    method: 'post',
    data: data
  });
}
