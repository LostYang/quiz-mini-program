// 兑换码核销接口
import { post } from '@/utils/request'

/**
 * 兑换开课（需登录；核销成功即开通对应课程授权）
 * @param {string} code 兑换码明文（12 位大写字母数字）
 * @returns {Promise<{courseId:number,courseName:string,enrollmentId:number,orderId:number}>}
 */
export function apiRedeem(code) {
  return post('/api/redeem', { code }, true)
}
