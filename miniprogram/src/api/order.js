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
 * 生产环境（微信小程序端）走 apiPayParams + wx.requestVirtualPayment + apiConfirmPay。
 * @param {string|number} orderId 订单 id
 * @returns {Promise<Object>} AppOrderVo（status=PAID）
 */
export function apiPayOrder(orderId) {
  return post(`/api/order/${orderId}/pay`, null, true)
}

/**
 * 支付参数（FR-I05/FR-I06 生产模式）：服务端拼装 signData 并计算 paySig/signature，
 * 原样传给 wx.requestVirtualPayment；后端 mock 开启时返回 { mock: true } 走联调支付。
 * @param {string|number} orderId 订单 id
 * @returns {Promise<Object>} AppPayParamsVo { mock, mode, signData, paySig, signature, orderNo }
 */
export function apiPayParams(orderId) {
  return post(`/api/order/${orderId}/pay/params`, null, true)
}

/**
 * 支付结果确认（FR-I07）：wx.requestVirtualPayment 成功回调后调用，
 * 服务端查单校验金额后置 PAID 并授权（幂等）；未支付返回订单当前状态。
 * @param {string|number} orderId 订单 id
 * @returns {Promise<Object>} AppOrderVo
 */
export function apiConfirmPay(orderId) {
  return post(`/api/order/${orderId}/pay/confirm`, null, true)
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
