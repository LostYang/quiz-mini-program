import type { PageResult } from '@/api/types';
import type { AxiosPromise } from '@/utils/api-types';
import request from '@/utils/request';
import type { QuestionFeedbackHandleForm, QuestionFeedbackQuery, QuestionFeedbackVO } from './types';

// 查询纠错工单分页列表（PENDING 优先，提交时间倒序）
export function listFeedback(query: QuestionFeedbackQuery): AxiosPromise<PageResult<QuestionFeedbackVO>> {
  return request({
    url: '/quiz/feedback/list',
    method: 'get',
    params: query
  });
}

// 处理工单（更新状态与回复，学员端「我的纠错」可见）
export function handleFeedback(data: QuestionFeedbackHandleForm): AxiosPromise<void> {
  return request({
    url: '/quiz/feedback/handle',
    method: 'put',
    data
  });
}
