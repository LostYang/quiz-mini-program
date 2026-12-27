import type { PageResult } from '@/api/types';
import type { AxiosPromise } from '@/utils/api-types';
import request from '@/utils/request';
import type { CourseBankForm, CourseBankVO, CourseForm, CourseQuery, CourseVO } from './types';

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

// 删除课程（仅可删除从未开通/售出的课程，级联清理绑定/目录/试看数据）
export function delCourse(id: string | number) {
  return request({
    url: '/quiz/course/' + id,
    method: 'delete'
  });
}

// 课程-题库绑定列表
export function listCourseBanks(id: string | number): AxiosPromise<CourseBankVO[]> {
  return request({
    url: `/quiz/course/${id}/banks`,
    method: 'get'
  });
}

// 保存课程-题库绑定（整体覆盖）
export function saveCourseBanks(id: string | number, data: CourseBankForm[]) {
  return request({
    url: `/quiz/course/${id}/banks`,
    method: 'put',
    data: data
  });
}
