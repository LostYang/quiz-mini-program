// 学员端视频播放接口（FR-V06/V07/V15）
import { get, post } from '@/utils/request'

/**
 * 播放鉴权：返回签名播放地址与断点位置（游客仅试看课时可用）
 * @param {string|number} videoId 课时 id
 * @returns {Promise<Object>} PlayAuthVo
 */
export function apiPlayAuth(videoId) {
  return post(`/api/videos/${videoId}/play-auth`, null, false)
}

/**
 * 进度上报（需登录）
 * @param {string|number} videoId 课时 id
 * @param {Object} data { positionSeconds, watchedDeltaSeconds }
 */
export function apiReportProgress(videoId, data) {
  return post(`/api/videos/${videoId}/progress`, data, true)
}

/**
 * 断点续看位置查询（需登录）
 * @param {string|number} videoId 课时 id
 */
export function apiVideoProgress(videoId) {
  return get(`/api/videos/${videoId}/progress`, null, true)
}
