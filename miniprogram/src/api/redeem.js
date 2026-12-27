// 兑换码核销接口
import { get, post } from '@/utils/request'

/**
 * 图形验证码（免登录获取，兑换提交时携带；5 分钟内一次性有效）
 * @returns {Promise<{captchaId:string,image:string}>} image 为 data URL 可直接展示
 */
export function apiRedeemCaptcha() {
  return get('/api/redeem/captcha')
}

/**
 * 兑换开课（需登录；核销成功即开通对应课程授权）
 * @param {Object} data { code, captchaId, captchaCode }
 * @returns {Promise<{courseId:number,courseName:string,enrollmentId:number,orderId:number}>}
 */
export function apiRedeem(data) {
  return post('/api/redeem', data, true)
}
