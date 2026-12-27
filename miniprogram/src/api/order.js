// 学员端订单与支付接口（FR-I04~I10，均需登录，401 自动引导）
import { get, post } from '@/utils/request'

/**
 * 下单（FR-I04）：同课程存在待支付订单时返回复用订单（reused=true）
 * @param {string|number} courseId 课程 id
 * @returns {Promise<Object>} AppOrderVo
 */
export function apiCreateOrder(courseId) {
  return post('/api/order', { courseId }, true)
}

/**
 * 支付（FR-I06 联调模式）：后端 mock-enabled=true 时直接支付成功并发放授权；
 * 生产环境客户端应改调 wx.requestVirtualPayment，由服务端回调驱动订单状态。
 * @param {string|number} orderId 订单 id
 * @returns {Promise<Object>} AppOrderVo（status=PAID）
 */
export function apiPayOrder(orderId) {
  return post(`/api/order/${orderId}/pay`, null, true)
}

/**
 * 我的订单分页（FR-I09）
 * @param {Object} params { pageNum, pageSize }
 * @returns {Promise<Object>} { rows, total }
 */
export function apiOrderList(params) {
  return get('/api/order/list', params, true)
}

/**
 * 订单详情（FR-I10）：订单 + 支付记录 + 课程授权状态
 * @param {string|number} orderId 订单 id
 * @returns {Promise<Object>} AppOrderDetailVo
 */
export function apiOrderDetail(orderId) {
  return get(`/api/order/${orderId}`, null, true)
}
