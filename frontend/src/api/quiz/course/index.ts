import type { PageResult } from '@/api/types';
import type { AxiosPromise } from '@/utils/api-types';
import request from '@/utils/request';
import type { CourseForm, CourseQuery, CourseVO } from './types';

// 查询课程分页列表
export function listCourse(query: CourseQuery): AxiosPromise<PageResult<CourseVO>> {
  return request({
    url: '/quiz/course/list',
    method: 'get',
    params: query
  });
}

// 查询课程详情
export function getCourse(id: string | number): AxiosPromise<CourseVO> {
  return request({
    url: '/quiz/course/' + id,
    method: 'get'
  });
}

// 新增课程
export function addCourse(data: CourseForm) {
  return request({
    url: '/quiz/course',
    method: 'post',
    data: data
  });
}

// 修改课程
export function updateCourse(data: CourseForm) {
  return request({
    url: '/quiz/course',
    method: 'put',
    data: data
  });
}

// 课程上架/下架（status: ON 上架 / OFF 下架）
export function changeCourseStatus(id: string | number, status: 'ON' | 'OFF') {
  return request({
    url: `/quiz/course/${id}/status/${status}`,
    method: 'put'
  });
}
