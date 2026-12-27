// 题目纠错接口（FR-C11/FR-F12）：提交纠错 + 我的纠错列表
import { get, post } from '@/utils/request'

/**
 * 提交题目纠错（题目底部入口）
 * @param {Object} data { questionId, type, content }
 * type：ANSWER 答案错误 / ANALYSIS 解析错误 / TYPO 错别字 / IMAGE 图片问题 / OTHER 其他
 */
export function apiFeedbackSubmit(data) {
  return post('/api/feedback', data, true)
}

/**
 * 我的纠错列表（含处理状态与回复）
 * @param {Object} params { pageNum, pageSize }
 * @returns {Promise<Array>} QuestionFeedbackVo 列表
 */
export function apiFeedbackMine(params) {
  return get('/api/feedback/mine', params, true)
}
