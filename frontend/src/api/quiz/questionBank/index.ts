import type { PageResult } from '@/api/types';
import type { AxiosPromise } from '@/utils/api-types';
import request from '@/utils/request';
import type { ChapterForm, ChapterVO, QuestionBankForm, QuestionBankQuery, QuestionBankVO } from './types';

// 查询题库分页列表（含下架）
export function listQuestionBank(query: QuestionBankQuery): AxiosPromise<PageResult<QuestionBankVO>> {
  return request({
    url: '/quiz/questionBank/list',
    method: 'get',
    params: query
  });
}

// 题库详情
export function getQuestionBank(id: string | number): AxiosPromise<QuestionBankVO> {
  return request({
    url: '/quiz/questionBank/' + id,
    method: 'get'
  });
}

// 新增题库
export function addQuestionBank(data: QuestionBankForm) {
  return request({
    url: '/quiz/questionBank',
    method: 'post',
    data: data
  });
}

// 修改题库
export function updateQuestionBank(data: QuestionBankForm) {
  return request({
    url: '/quiz/questionBank',
    method: 'put',
    data: data
  });
}

// 题库上架/下架（status: ON 上架 / OFF 下架）
export function changeQuestionBankStatus(id: string | number, status: 'ON' | 'OFF') {
  return request({
    url: `/quiz/questionBank/${id}/status/${status}`,
    method: 'put'
  });
}

// 删除题库（批量，题库下存在题目则拒绝）
export function delQuestionBank(ids: (string | number)[] | string) {
  return request({
    url: '/quiz/questionBank/remove/' + ids,
    method: 'delete'
  });
}

// 查询题库章节树（parent_id 为 0 即根章节）
export function listChapters(bankId: string | number): AxiosPromise<ChapterVO[]> {
  return request({
    url: `/quiz/questionBank/${bankId}/chapters`,
    method: 'get'
  });
}

// 新增章节（parent_id 缺省为根章节）
export function addChapter(data: ChapterForm) {
  return request({
    url: '/quiz/questionBank/chapter',
    method: 'post',
    data: data
  });
}

// 修改章节
export function updateChapter(data: ChapterForm) {
  return request({
    url: '/quiz/questionBank/chapter',
    method: 'put',
    data: data
  });
}

// 删除章节（存在子章节或题目引用则拒绝）
export function delChapter(id: string | number) {
  return request({
    url: `/quiz/questionBank/chapter/${id}`,
    method: 'delete'
  });
}
