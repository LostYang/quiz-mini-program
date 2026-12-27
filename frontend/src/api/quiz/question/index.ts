import type { PageResult } from '@/api/types';
import type { AxiosPromise } from '@/utils/api-types';
import request from '@/utils/request';
import type { QuestionForm, QuestionQuery, QuestionVO } from './types';

// 查询题目分页列表（含草稿/下架）
export function listQuestion(query: QuestionQuery): AxiosPromise<PageResult<QuestionVO>> {
  return request({
    url: '/quiz/question/list',
    method: 'get',
    params: query
  });
}

// 题目详情
export function getQuestion(id: string | number): AxiosPromise<QuestionVO> {
  return request({
    url: '/quiz/question/' + id,
    method: 'get'
  });
}

// 新增题目（默认 DRAFT，version 1 起，维护题库冗余题目数）
export function addQuestion(data: QuestionForm) {
  return request({
    url: '/quiz/question',
    method: 'post',
    data: data
  });
}

// 修改题目（已发布且内容变更时版本 +1 留痕；题库变更同步冗余题目数）
export function updateQuestion(data: QuestionForm) {
  return request({
    url: '/quiz/question',
    method: 'put',
    data: data
  });
}

// 变更题目状态（status: DRAFT 草稿 / PUBLISHED 已发布 / OFF 已下架）
export function changeQuestionStatus(id: string | number, status: 'DRAFT' | 'PUBLISHED' | 'OFF') {
  return request({
    url: `/quiz/question/${id}/status/${status}`,
    method: 'put'
  });
}

// 删除题目（批量，按题库分组扣减冗余题目数）
export function delQuestion(ids: (string | number)[] | string) {
  return request({
    url: '/quiz/question/remove/' + ids,
    method: 'delete'
  });
}
