// 题目笔记接口（FR-G08/G09/J06）：保存/删除 + 批量回显 + 我的笔记列表
import { get, post, request } from '@/utils/request'

/**
 * 保存笔记（每题一条，重复保存覆盖更新）
 * @param {Object} data { questionId, content }
 */
export function apiNoteSave(data) {
  return post('/api/note/save', data, true)
}

/**
 * 批量查询题目笔记（练习页回显已有内容）
 * @param {Array<number>} questionIds 题目 id 集合
 * @returns {Promise<Array>} [{ questionId, content, updatedAt }]
 */
export function apiNoteStatus(questionIds) {
  return post('/api/note/status', { questionIds }, true)
}

/**
 * 我的笔记分页列表
 * @param {Object} params { pageNum, pageSize, courseId? }
 * @returns {Promise<Object>} PageResult<AppNoteVo>
 */
export function apiNoteList(params) {
  return get('/api/note/list', params, true)
}

/**
 * 删除笔记（逻辑删除）
 * @param {number} questionId 题目 id
 */
export function apiNoteRemove(questionId) {
  return request({ url: `/api/note/${questionId}`, method: 'DELETE', needLogin: true })
}
