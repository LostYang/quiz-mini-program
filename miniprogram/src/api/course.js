// 课程目录相关接口
import { get } from '@/utils/request'

/**
 * 工种目录（含培训项目名，首页导航用，免登录）
 * @returns {Promise<Array>} WorkTypeVo 列表
 */
export function apiWorkTypes() {
  return get('/api/course/work-types')
}

/**
 * 上架课程分页（免登录；携带 token 时填充 authorized 已购标识）
 * @param {Object} params { workTypeId, keyword, pageNum, pageSize }
 * @returns {Promise<{rows:Array,total:number}>}
 */
export function apiCourseList(params) {
  return get('/api/course/list', params)
}

/**
 * 课程详情（含授权状态、试看配置、绑定题库数，免登录）
 * @param {number|string} id 课程 id
 * @returns {Promise<Object>} CourseVo
 */
export function apiCourseDetail(id) {
  return get(`/api/course/${id}`)
}

/**
 * 课程章节目录（未获授权仅试看课时下发播放地址，免登录）
 * @param {number|string} id 课程 id
 * @returns {Promise<Array>} CourseChapterVo 列表
 */
export function apiCourseChapters(id) {
  return get(`/api/course/${id}/chapters`)
}
