// 学员端接口
import { get } from '@/utils/request'

/**
 * 我的课程（已授权 ACTIVE，需登录）
 * @param {Object} params { pageNum, pageSize }
 * @returns {Promise<{rows:Array,total:number}>}
 */
export function apiMyCourses(params) {
  return get('/api/user/courses', params, true)
}
