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

/**
 * 按类型查询协议详情（登录页/购买页/售后页共用，免登录）
 * @param {string} type USER 用户协议 / PRIVACY 隐私政策 / COURSE 课程服务协议 / PURCHASE 购买协议 / AFTER_SALES 售后规则
 * @returns {Promise<Object>} AgreementVo {id,type,title,content,updatedAt}
 */
export function apiAgreementByType(type) {
  return get(`/api/operation/agreements/${type}`)
}

/**
 * 客服信息（后台 ON 时下发；OFF 或未配置返回空）
 * @returns {Promise<Object|null>} CustomerServiceVo {phone,wechatId,workTime,qrCode}
 */
export function apiCustomerService() {
  return get('/api/operation/customer-service')
}
