import type { PageResult } from '@/api/types';
import type { AxiosPromise } from '@/utils/api-types';
import request, { download as requestDownload } from '@/utils/request';
import type { ExamAnswerVO, ExamAttemptVO, ExamRecordQuery } from './types';

// 查询考试记录分页列表（按开始时间倒序）
export function listExamRecord(query: ExamRecordQuery): AxiosPromise<PageResult<ExamAttemptVO>> {
  return request({
    url: '/quiz/exam/attempt/list',
    method: 'get',
    params: query
  });
}

// 考试记录详情
export function getExamRecord(id: string | number): AxiosPromise<ExamAttemptVO> {
  return request({
    url: '/quiz/exam/attempt/' + id,
    method: 'get'
  });
}

// 查询考试作答明细
export function listExamAnswers(id: string | number): AxiosPromise<ExamAnswerVO[]> {
  return request({
    url: `/quiz/exam/attempt/${id}/answers`,
    method: 'get'
  });
}

// 按条件导出考试记录 Excel
export function exportExamRecord(params: ExamRecordQuery) {
  requestDownload('quiz/exam/attempt/export', params, `考试记录_${new Date().getTime()}.xlsx`);
}
