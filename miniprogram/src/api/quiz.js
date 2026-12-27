// 做题域接口：练习 / 考试 / 错题本（均需登录，401 自动引导）
import { get, post } from '@/utils/request'

/**
 * 课程绑定题库的章节目录（含各章在架题数）
 * @param {number} courseId 课程 id
 * @returns {Promise<Array>} AppChapterVo {id,bankId,name,sort,questionCount}
 */
export function apiPracticeChapters(courseId) {
  return get('/api/practice/chapters', { courseId }, true)
}

/**
 * 开始练习（未开通按课程试做额度截断题数）
 * @param {Object} data { courseId, mode, chapterId?, count?, bankId? }
 * mode：SEQUENCE 顺序 / CHAPTER 章节 / RANDOM 随机 / WRONG 错题重练 / FAVORITE 收藏
 * @returns {Promise<Object>} AppPracticeSessionVo
 */
export function apiPracticeStart(data) {
  return post('/api/practice/start', data, true)
}

/**
 * 练习会话详情（断点续答：题目 + 已答回显）
 * @param {number} sessionId
 */
export function apiPracticeDetail(sessionId) {
  return get(`/api/practice/${sessionId}`, null, true)
}

/**
 * 最近一次进行中的练习会话（无则返回 null）
 * @param {number} courseId
 */
export function apiPracticeLast(courseId) {
  return get('/api/practice/last', { courseId }, true)
}

/**
 * 提交单题答案（即时判分，返回 correctAnswer/analysis）
 * @param {number} sessionId
 * @param {Object} data { questionId, userAnswer, durationMs }
 */
export function apiPracticeAnswer(sessionId, data) {
  return post(`/api/practice/${sessionId}/answer`, data, true)
}

/**
 * 结束练习（返回汇总：正确率/答对数/错题数/用时）
 * @param {number} sessionId
 */
export function apiPracticeFinish(sessionId) {
  return post(`/api/practice/${sessionId}/finish`, null, true)
}

/**
 * 课程考试蓝图列表（含考试次数/最好/最近成绩）
 * @param {number} courseId
 */
export function apiExamBlueprints(courseId) {
  return get('/api/exam/blueprints', { courseId }, true)
}

/**
 * 开考（按蓝图随机组卷；进行中重复调用幂等恢复同一 attempt）
 * @param {number} blueprintId
 */
export function apiExamStart(blueprintId) {
  return post(`/api/exam/start?blueprintId=${blueprintId}`, null, true)
}

/**
 * 考试会话详情（进行中返回题目与已答；超时自动交卷）
 * @param {number} attemptId
 */
export function apiExamAttempt(attemptId) {
  return get(`/api/exam/attempts/${attemptId}`, null, true)
}

/**
 * 保存考试答案（静默保存，未判分）
 * @param {number} attemptId
 * @param {Object} data { questionId, userAnswer }
 */
export function apiExamAnswer(attemptId, data) {
  return post(`/api/exam/attempts/${attemptId}/answer`, data, true)
}

/**
 * 交卷（判分并返回成绩报告）
 * @param {number} attemptId
 */
export function apiExamSubmit(attemptId) {
  return post(`/api/exam/attempts/${attemptId}/submit`, null, true)
}

/**
 * 切屏上报（FR-E16 防作弊：仅提示与记录），返回累计次数
 * @param {number} attemptId
 */
export function apiExamSwitch(attemptId) {
  return post(`/api/exam/attempts/${attemptId}/switch`, null, true)
}

/**
 * 成绩报告（逐题解析：我的答案/正确答案/解析）
 * @param {number} attemptId
 */
export function apiExamReport(attemptId) {
  return get(`/api/exam/attempts/${attemptId}/report`, null, true)
}

/**
 * 课程考试记录列表
 * @param {number} courseId
 */
export function apiExamAttempts(courseId) {
  return get('/api/exam/attempts', courseId ? { courseId } : null, true)
}

/**
 * 错题本分页
 * @param {Object} params { courseId?, onlyUnmastered?, pageNum, pageSize }
 */
export function apiWrongBook(params) {
  return get('/api/wrong-book', params, true)
}

/**
 * 标记错题为已掌握
 * @param {number} questionId
 */
export function apiWrongMarkMastered(questionId) {
  return post(`/api/wrong-book/${questionId}/mastered`, null, true)
}

/**
 * 收藏/取消收藏题目（幂等 toggle）
 * @param {number} questionId
 * @returns {Promise<boolean>} true=已收藏 false=已取消
 */
export function apiFavoriteToggle(questionId) {
  return post('/api/favorite/toggle', { questionId }, true)
}

/**
 * 批量查询收藏状态（练习页初始化星标；单次最多 100 题）
 * @param {Array<number>} questionIds
 * @returns {Promise<Array<number>>} 已收藏的题目 id 列表
 */
export function apiFavoriteStatus(questionIds) {
  return post('/api/favorite/status', { questionIds }, true)
}

/**
 * 收藏夹分页（可按课程筛选，收藏时间倒序）
 * @param {Object} params { courseId?, pageNum, pageSize }
 * @returns {Promise<Object>} PageResult<AppFavoriteVo> { rows, total }
 */
export function apiFavoriteList(params) {
  return get('/api/favorite/list', params, true)
}
