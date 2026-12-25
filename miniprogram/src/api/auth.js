// 登录相关接口
import { post } from '@/utils/request'

/**
 * wx.login 获取微信登录凭证（一次性 code，5 分钟有效）
 * @returns {Promise<string>} code
 */
export function wxLogin() {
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
 * 退出登录（销毁当前会话）
 */
export function apiLogout() {
  return post('/api/auth/logout', {}, true)
}
