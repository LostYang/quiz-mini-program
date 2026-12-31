// 学员登录态（模块级单例，跨页面共享）
import { ref } from 'vue'
import { apiLogin, apiLogout, apiPasswordLogin, apiRegister, wxLogin } from '@/api/auth'
import { getToken, setToken, getUser, setUser, clearLogin } from '@/utils/auth'

const token = ref(getToken())
const user = ref(getUser())

// 导出响应式用户信息（「我的」页头像昵称展示用）
export { user }

export function isLoggedIn() {
  return !!token.value
}

/**
 * 微信登录闭环：wx.login 获取 code -> POST /api/auth/login 换学员会话 -> 本地保存
 */
export async function loginByWechat() {
  const code = await wxLogin()
  const data = await apiLogin(code)
  applyLoginData(data)
  return data
}

/**
 * 账密登录（FR-A12）：用户名+密码换学员会话
 */
export async function loginByPassword(username, password) {
  const data = await apiPasswordLogin({ username, password })
  applyLoginData(data)
  return data
}

/**
 * 账密注册（FR-A11）：五项必填，注册成功即登录
 */
export async function registerAccount(form) {
  const data = await apiRegister(form)
  applyLoginData(data)
  return data
}

// 保存登录结果到本地与内存响应式状态
function applyLoginData(data) {
  const profile = { userId: data.userId, nickname: data.nickname, avatar: data.avatar, needProfile: !!data.needProfile }
  setToken(data.token)
  setUser(profile)
  token.value = data.token
  user.value = profile
}

/**
 * 启动静默登录（App onLaunch 调用）：无 token 时尝试登录，失败不阻塞（游客可浏览）
 */
export async function silentLogin() {
  if (token.value) return
  try {
    await loginByWechat()
  } catch (e) {
    // 忽略：后端未启动/无网络等场景按游客处理
  }
}

/**
 * 更新本地学员资料（资料编辑保存后调用）：同步本地存储与内存响应式状态，
 * 「我的」等页面引用 user 的头像昵称即时刷新
 */
export function updateUser(profile) {
  const current = user.value || getUser() || {}
  const next = { ...current, ...profile }
  setUser(next)
  user.value = next
}

/**
 * 退出登录：销毁后端会话后清理本地登录态（后端失败也继续清理本地）
 */
export async function logout() {
  try {
    await apiLogout()
  } catch (e) {
    // 忽略：token 已过期等场景
  }
  clearLogin()
  token.value = ''
  user.value = null
}

/**
 * 仅清理本地登录态（账号注销等后端会话已销毁的场景，避免再触发登出请求被静默重登）
 */
export function clearLocalLogin() {
  clearLogin()
  token.value = ''
  user.value = null
}
