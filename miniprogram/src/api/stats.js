// 学习统计接口：今日概览 / 累计统计 / 课程进度（均需登录，401 自动引导）
import { get } from '@/utils/request'

/**
 * 今日学习概览（FR-H01）
 * @returns {Promise<Object>} AppStatsTodayVo { answered, correct, accuracy, studySeconds, streakDays }
 */
export function apiStatsToday() {
  return get('/api/stats/today', null, true)
}

/**
 * 累计学习统计（FR-H03）
 * @returns {Promise<Object>} AppStatsSummaryVo { totalAnswered, totalCorrect, accuracy, wrongCount, favoriteCount, examCount, examPassedCount }
 */
export function apiStatsSummary() {
  return get('/api/stats/summary', null, true)
}

/**
 * 我的课程学习进度（FR-H02）
 * @returns {Promise<Array>} AppStatsCourseVo 列表
 */
export function apiStatsCourses() {
  return get('/api/stats/courses', null, true)
}

/**
 * 继续学习（FR-B03/D09）：最近学习课程 + 视频断点 + 题库进度 + 上次时间 + 一键继续落点
 * @returns {Promise<Object|null>} AppContinueVo；无学习记录时 data 为 null
 */
export function apiStatsContinue() {
  return get('/api/stats/continue', null, true)
}
