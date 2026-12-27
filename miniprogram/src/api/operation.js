// 首页运营内容接口：Banner 轮播 / 公告 / 每日一练（均免登录）
import { get } from '@/utils/request'

/**
 * 上线 Banner 列表（按排序号升序）
 * @returns {Promise<Array>} BannerVo {id,image,linkType,linkValue,title}
 * linkType：COURSE 课程详情 / ANNOUNCEMENT 公告详情 / NONE 无跳转
 */
export function apiBanners() {
  return get('/api/operation/banners')
}

/**
 * 生效中公告列表（含富文本正文）
 * @returns {Promise<Array>} AnnouncementVo {id,title,content}
 */
export function apiAnnouncements() {
  return get('/api/operation/announcements')
}

/**
 * 公告详情（Banner 跳转公告场景）
 * @param {number|string} id 公告 id
 * @returns {Promise<Object>} AnnouncementVo
 */
export function apiAnnouncementDetail(id) {
  return get(`/api/operation/announcements/${id}`)
}

/**
 * 当日每日一练列表（含课程名与题数）
 * @returns {Promise<Array>} DailyChallengeVo {id,courseId,courseName,questionCount}
 */
export function apiDailyChallenges() {
  return get('/api/operation/daily')
}
