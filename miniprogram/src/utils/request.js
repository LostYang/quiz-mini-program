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
  return new Promise((resolve, reject) => {
    const token = getToken()
    if (options.needLogin && !token) {
      toLogin()
      reject(new Error('请先登录'))
      return
    }
    doRequest(options, false, resolve, reject)
  })
}

// 静默重登处理器：由 main.js 注入 store/user 的 loginByWechat（注入式解耦，避免与 store 层循环依赖）
let silentRelogin = null

export function setSilentRelogin(fn) {
  silentRelogin = fn
}

// 静默重登实例：并发 401 共享同一次续期，避免重复登录请求
let renewing = null

function renewSession() {
  if (!silentRelogin) {
    return Promise.reject(new Error('静默重登未注册'))
  }
  if (!renewing) {
    renewing = silentRelogin().finally(() => {
      renewing = null
    })
  }
  return renewing
}

/**
 * 底层请求（FR-A05 登录态续期：401 先静默重登换新会话并重放原请求）
 * @param {Object} options 请求参数
 * @param {boolean} retried 是否为续期后的重放（防止二次 401 死循环）
 */
function doRequest(options, retried, resolve, reject) {
  const { url, method = 'GET', data = {} } = options
  // GET 查询参数剔除 undefined/null：uni.request 会把它们序列化成字符串 "undefined"，
  // 导致后端 Long 等类型参数绑定失败（如错题本未选课程时 courseId=undefined）
  let payload = data
  if (method.toUpperCase() === 'GET' && payload && typeof payload === 'object' && !Array.isArray(payload)) {
    payload = Object.fromEntries(Object.entries(payload).filter(([, v]) => v !== undefined && v !== null))
  }
  uni.request({
    url: BASE_URL + url,
    method,
    data: payload,
    timeout: 15000,
    header: Object.assign(
      { 'Content-Type': 'application/json' },
      getToken() ? { Authorization: 'Bearer ' + getToken() } : {}
    ),
    success(res) {
      const body = res.data && typeof res.data === 'object' ? res.data : {}
      if (res.statusCode === 200 && body.code === 200) {
        resolve(body.data)
        return
      }
      // 401：会话过期。先静默重登续期并重放原请求；重放仍 401 或续期失败才回登录页
      if (res.statusCode === 401 || body.code === 401) {
        if (retried) {
          expireToLogin(body.msg, reject)
          return
        }
        renewSession()
          .then(() => {
            doRequest(options, true, resolve, reject)
          })
          .catch((e) => {
            if (e && e.isNetworkError) {
              // 网络异常导致续期失败：保留登录态，待网络恢复后重试（请求层已提示网络异常）
              reject(new Error('网络异常'))
              return
            }
            expireToLogin(body.msg, reject)
          })
        return
      }
      uni.showToast({ title: body.msg || '请求失败', icon: 'none' })
      reject(new Error(body.msg || '请求失败'))
    },
    fail() {
      const err = new Error('网络异常')
      err.isNetworkError = true
      uni.showToast({ title: '网络异常，请稍后重试', icon: 'none' })
      reject(err)
    }
  })
}

// 会话彻底失效：清理本地登录态并回到登录页
function expireToLogin(msg, reject) {
  clearLogin()
  uni.showToast({ title: '登录已过期，请重新登录', icon: 'none' })
  toLogin()
  reject(new Error(msg || '登录已过期'))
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
export const put = (url, data, needLogin) => request({ url, method: 'PUT', data, needLogin })

/**
 * 文件上传（multipart，带学员 token；401 静默续期后重放）
 * @param {string} url 接口路径
 * @param {string} filePath 本地文件路径
 * @param {string} [name] 文件字段名，默认 file
 * @returns {Promise<any>} 成功 resolve 业务 data
 */
export function upload(url, filePath, name = 'file') {
  return new Promise((resolve, reject) => {
    if (!getToken()) {
      toLogin()
      reject(new Error('请先登录'))
      return
    }
    doUpload(url, filePath, name, false, resolve, reject)
  })
}

function doUpload(url, filePath, name, retried, resolve, reject) {
  uni.uploadFile({
    url: BASE_URL + url,
    filePath,
    name,
    header: { Authorization: 'Bearer ' + getToken() },
    success(res) {
      let body = {}
      try {
        body = res.data ? JSON.parse(res.data) : {}
      } catch (e) {
        body = {}
      }
      if (res.statusCode === 200 && body.code === 200) {
        resolve(body.data)
        return
      }
      if (res.statusCode === 401 || body.code === 401) {
        if (retried) {
          expireToLogin(body.msg, reject)
          return
        }
        renewSession()
          .then(() => {
            doUpload(url, filePath, name, true, resolve, reject)
          })
          .catch((e) => {
            if (e && e.isNetworkError) {
              reject(new Error('网络异常'))
              return
            }
            expireToLogin(body.msg, reject)
          })
        return
      }
      uni.showToast({ title: body.msg || '上传失败', icon: 'none' })
      reject(new Error(body.msg || '上传失败'))
    },
    fail() {
      uni.showToast({ title: '网络异常，请稍后重试', icon: 'none' })
      reject(new Error('网络异常'))
    }
  })
}

/**
 * 资源地址绝对化：后端返回的相对路径（如头像 /minio-avatar/..）在 H5 走同源代理、
 * 小程序端拼接请求 BASE_URL；已是完整 http(s) 地址则原样返回
 */
export function resolveUrl(path) {
  if (!path) return ''
  if (path.startsWith('http://') || path.startsWith('https://')) {
    return path
  }
  return BASE_URL + path
}
