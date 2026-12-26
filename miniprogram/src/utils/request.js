// 统一请求封装：baseURL、学员 token 头、业务码与 401 处理
import { getToken, clearLogin } from './auth'

// #ifdef H5
// H5 端走同源相对路径（开发经 vite.config.js 的 /api 代理转发到后端，部署时与后端同源放置）
const BASE_URL = ''
// #endif
// #ifndef H5
// 小程序端直连后端（开发者工具调试需勾选「不校验合法域名」）
const BASE_URL = import.meta.env.VITE_BASE_URL || 'http://127.0.0.1:8080'
// #endif

/**
 * 发起请求
 * @param {Object} options
 * @param {string} options.url 接口路径（如 /api/course/list）
 * @param {string} [options.method] 请求方法，默认 GET
 * @param {Object} [options.data] 请求参数
 * @param {boolean} [options.needLogin] 是否必须登录（无 token 时直接引导登录）
 * @returns {Promise<any>} 成功 resolve 业务 data（后端 R.data）
 */
export function request(options) {
  const { url, method = 'GET', data = {}, needLogin = false } = options
  return new Promise((resolve, reject) => {
    const token = getToken()
    if (needLogin && !token) {
      toLogin()
      reject(new Error('请先登录'))
      return
    }
    uni.request({
      url: BASE_URL + url,
      method,
      data,
      timeout: 15000,
      header: Object.assign(
        { 'Content-Type': 'application/json' },
        token ? { Authorization: 'Bearer ' + token } : {}
      ),
      success(res) {
        const body = res.data && typeof res.data === 'object' ? res.data : {}
        if (res.statusCode === 200 && body.code === 200) {
          resolve(body.data)
          return
        }
        // 401：学员未登录/会话过期，清理本地登录态并引导重新登录
        if (body.code === 401) {
          clearLogin()
          uni.showToast({ title: body.msg || '登录已过期', icon: 'none' })
          toLogin()
        } else {
          uni.showToast({ title: body.msg || '请求失败', icon: 'none' })
        }
        reject(new Error(body.msg || '请求失败'))
      },
      fail() {
        uni.showToast({ title: '网络异常，请稍后重试', icon: 'none' })
        reject(new Error('网络异常'))
      }
    })
  })
}

// 跳转登录页（避免在登录页内重复跳转）
function toLogin() {
  const pages = getCurrentPages()
  const current = pages[pages.length - 1]
  if (!current || current.route !== 'pages/login/login') {
    uni.navigateTo({ url: '/pages/login/login' })
  }
}

export const get = (url, data, needLogin) => request({ url, method: 'GET', data, needLogin })
export const post = (url, data, needLogin) => request({ url, method: 'POST', data, needLogin })
