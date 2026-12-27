// 订阅消息接口（FR-K03）：可订阅场景列表 + 授权结果上报
import { get, post } from '@/utils/request'

/**
 * 可订阅场景列表（设置页「消息订阅」）
 * @returns {Promise<Array>} AppSubscribeVo 列表 [{ scene, name, templateId, times }]
 */
export function apiSubscribeTemplates() {
  return get('/api/subscribe/templates', {}, true)
}

/**
 * 上报订阅授权结果（uni.requestSubscribeMessage 回调后调用，accept 时额度 +1）
 * @param {Object} data { scene, accept }
 */
export function apiSubscribeReport(data) {
  return post('/api/subscribe/report', data, true)
}
