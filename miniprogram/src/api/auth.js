// 登录相关接口
import { post } from '@/utils/request'

/**
 * wx.login 获取微信登录凭证（一次性 code，5 分钟有效）
 * @returns {Promise<string>} code
 */
export function wxLogin() {
  // #ifdef H5
  // H5 本地联调：浏览器无 wx.login，后端 mock 登录接受任意 code（固定 openid），返回联调 code
  return Promise.resolve('h5-dev-login-code')
  // #endif
  // #ifndef H5
  return new Promise((resolve, reject) => {
    uni.login({
      provider: 'weixin',
      success: (res) => {
        if (res.code) {
          resolve(res.code)
        } else {
          reject(new Error('获取登录凭证失败'))
        }
      },
      fail: (err) => reject(new Error(err.errMsg || '微信登录失败'))
    })
  })
  // #endif
}

/**
 * code 换学员会话 token（首次登录自动注册）
 * @param {string} code wx.login 凭证
 * @returns {Promise<{token:string,userId:number,nickname:string,avatar:string,isNew:boolean}>}
 */
export function apiLogin(code) {
  return post('/api/auth/login', { code })
}

/**
 * 账密注册（FR-A11）：五项必填，注册成功即登录
 * @param {Object} data { username, password, realName, idCard, phone }
 * @returns {Promise<Object>} AppLoginVo
 */
export function apiRegister(data) {
  return post('/api/auth/register', data)
}

/**
 * 账密登录（FR-A12）：用户名+密码
 * @param {Object} data { username, password }
 * @returns {Promise<Object>} AppLoginVo
 */
export function apiPasswordLogin(data) {
  return post('/api/auth/login-password', data)
}

/**
 * 退出登录（销毁当前会话）
 */
export function apiLogout() {
  return post('/api/auth/logout', {}, true)
}
