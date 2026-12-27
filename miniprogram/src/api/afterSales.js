// 学员端售后工单接口（FR-I13，均需登录）
// 仅技术修复/补发授权/内容更正类问题，不涉及退款
import { get, post } from '@/utils/request'

/**
 * 提交售后工单（FR-I13）
 * @param {Object} data { type, content, courseId?, orderId? }
 * @returns {Promise<Object>} AppAfterSalesVo
 */
export function apiAfterSalesCreate(data) {
  return post('/api/after-sales', data, true)
}

/**
 * 我的工单分页（含客服回复与状态）
 * @param {Object} params { pageNum, pageSize }
 * @returns {Promise<Object>} { rows, total }
 */
export function apiAfterSalesList(params) {
  return get('/api/after-sales/list', params, true)
}

/**
 * 工单详情（本人工单）
 * @param {string|number} id 工单 id
 * @returns {Promise<Object>} AppAfterSalesVo
 */
export function apiAfterSalesDetail(id) {
  return get(`/api/after-sales/${id}`, null, true)
}
