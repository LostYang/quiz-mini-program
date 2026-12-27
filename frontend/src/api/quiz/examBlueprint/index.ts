import type { PageResult } from '@/api/types';
import type { AxiosPromise } from '@/utils/api-types';
import request from '@/utils/request';
import type { ExamBlueprintForm, ExamBlueprintQuery, ExamBlueprintVO, QuestionBriefVO } from './types';

// 查询考试蓝图分页列表
export function listExamBlueprint(query: ExamBlueprintQuery): AxiosPromise<PageResult<ExamBlueprintVO>> {
  return request({
    url: '/quiz/examBlueprint/list',
    method: 'get',
    params: query
  });
}

// 蓝图详情
export function getExamBlueprint(id: string | number): AxiosPromise<ExamBlueprintVO> {
  return request({
    url: '/quiz/examBlueprint/' + id,
    method: 'get'
  });
}

// 新增蓝图（version 默认 1、status 默认 ON，题量×分值合计须等于总分）
export function addExamBlueprint(data: ExamBlueprintForm) {
  return request({
    url: '/quiz/examBlueprint',
    method: 'post',
    data: data
  });
}

// 修改蓝图（后端自动 version + 1 留痕）
export function updateExamBlueprint(data: ExamBlueprintForm) {
  return request({
    url: '/quiz/examBlueprint',
    method: 'put',
    data: data
  });
}

// 蓝图启用/停用（status: ON 启用 / OFF 停用）
export function changeExamBlueprintStatus(id: string | number, status: 'ON' | 'OFF') {
  return request({
    url: `/quiz/examBlueprint/${id}/status/${status}`,
    method: 'put'
  });
}

// 删除蓝图（已产生考试记录的蓝图拒绝删除）
export function delExamBlueprint(ids: (string | number)[] | string) {
  return request({
    url: '/quiz/examBlueprint/remove/' + ids,
    method: 'delete'
  });
}

// 组卷预览：按蓝图规则从课程绑定题库的已发布题目中随机抽题
export function previewExamBlueprint(id: string | number): AxiosPromise<QuestionBriefVO[]> {
  return request({
    url: `/quiz/examBlueprint/${id}/preview`,
    method: 'post'
  });
}
