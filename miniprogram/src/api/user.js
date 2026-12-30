// 学员端接口
import { get, post, put, upload } from '@/utils/request'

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

/**
 * 查询我的资料（FR-J01，需登录）
 * @returns {Promise<Object>} AppProfileVo { nickname, avatar, phone }
 */
export function apiUserProfile() {
  return get('/api/user/profile', null, true)
}

/**
 * 编辑资料（FR-J01，需登录）
 * @param {Object} data { nickname(必填 1-30 字), avatar(可空，空则保持不变) }
 */
export function apiUpdateProfile(data) {
  return put('/api/user/profile', data, true)
}

/**
 * 上传头像（需登录）：返回公开访问 URL
 * @param {string} filePath 本地临时文件路径
 * @returns {Promise<string>} 头像 URL
 */
export function apiUploadAvatar(filePath) {
  return upload('/api/user/avatar', filePath, 'file')
}

/**
 * 绑定手机号（FR-A02，需登录）：微信手机号授权 code
 * @param {string} code getPhoneNumber 事件返回的 code
 * @returns {Promise<string>} 绑定后的手机号
 */
export function apiBindPhone(code) {
  return post('/api/user/phone', { code }, true)
}

/**
 * 绑定身份证号（FR-A10，需登录）：18 位含校验位，后端校验
 * @param {Object} data { idCard }
 * @returns {Promise<string>} 绑定后的身份证号
 */
export function apiBindIdCard(data) {
  return post('/api/user/idcard', data, true)
}
