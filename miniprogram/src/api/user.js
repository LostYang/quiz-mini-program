// 学员端接口
import { get, post } from '@/utils/request'

/**
 * 我的课程（已授权 ACTIVE，需登录）
 * @param {Object} params { pageNum, pageSize }
 * @returns {Promise<{rows:Array,total:number}>}
 */
export function apiMyCourses(params) {
  return get('/api/user/courses', params, true)
}

/**
 * 账号注销（FR-A06/J12，需登录）：删除学习类数据并注销账号，后端同步销毁会话
 */
export function apiUserDeletion() {
  return post('/api/user/deletion', null, true)
}
