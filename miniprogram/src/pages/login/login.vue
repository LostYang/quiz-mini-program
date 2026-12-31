<script setup>
// 登录页：微信一键登录（wx.login code 换会话）/ 账号密码登录（FR-A12），注册入口跳注册页（FR-A11）
import { ref } from 'vue'
import { loginByPassword, loginByWechat } from '@/store/user'

const loading = ref(false)
const agreeChecked = ref(false)
// 登录方式：wechat 微信一键 / account 账号密码（FR-A12；H5 联调也可用）
const mode = ref('wechat')
const username = ref('')
const password = ref('')

// 未勾选协议禁止登录（需求 FR-A03）
function ensureAgreed() {
  if (!agreeChecked.value) {
    uni.showToast({ title: '请先阅读并同意《用户协议》与《隐私政策》', icon: 'none' })
    return false
  }
  return true
}

function goAgreement(type) {
  uni.navigateTo({ url: `/pages/agreement/detail?type=${type}` })
}

function switchMode(target) {
  if (loading.value) return
  mode.value = target
}

function goRegister() {
  uni.navigateTo({ url: '/pages/login/register' })
}

// 登录成功统一收口：未绑齐身份信息引导补绑（FR-A10）
function afterLogin(data) {
  if (data.needProfile) {
    promptBindProfile(data)
    return
  }
  uni.showToast({ title: data.isNew ? '欢迎加入' : '欢迎回来', icon: 'none' })
  setTimeout(backOrHome, 600)
}

async function handleLogin() {
  if (loading.value) return
  if (!ensureAgreed()) return
  if (mode.value === 'account') {
    await handlePasswordLogin()
    return
  }
  loading.value = true
  try {
    const data = await loginByWechat()
    afterLogin(data)
  } catch (e) {
    // 失败原因已在请求层 toast（网络异常/微信登录失败等）
  } finally {
    loading.value = false
  }
}

async function handlePasswordLogin() {
  const name = (username.value || '').trim()
  const pwd = password.value || ''
  if (!name) {
    uni.showToast({ title: '请填写用户名', icon: 'none' })
    return
  }
  if (!pwd) {
    uni.showToast({ title: '请填写密码', icon: 'none' })
    return
  }
  loading.value = true
  try {
    const data = await loginByPassword(name, pwd)
    afterLogin(data)
  } catch (e) {
    // 失败已在请求层 toast（用户名或密码错误/锁定提示）
  } finally {
    loading.value = false
  }
}

// 登录成功但身份信息未绑齐：弹窗引导跳转绑定页（可跳过）
function promptBindProfile(data) {
  uni.showModal({
    title: '绑定身份信息',
    content: '首次登录请绑定手机号与身份证号，用于机构实名核验',
    confirmText: '去绑定',
    cancelText: '暂不',
    success: (res) => {
      if (res.confirm) {
        uni.redirectTo({ url: '/pages/my/bind-profile' })
      } else {
        uni.showToast({ title: data.isNew ? '欢迎加入' : '欢迎回来', icon: 'none' })
        setTimeout(backOrHome, 600)
      }
    }
  })
}

// 返回来源页；无来源（直接打开）时回首页
function backOrHome() {
  const pages = getCurrentPages()
  if (pages.length > 1) {
    uni.navigateBack()
  } else {
    uni.switchTab({ url: '/pages/index/index' })
  }
}
</script>

<template>
  <view class="page">
    <!-- 品牌区 -->
    <view class="brand">
      <view class="logo">安</view>
      <view class="brand-name">安全学堂</view>
      <view class="brand-slogan">安全培训 · 视频课时 · 刷题备考</view>
    </view>

    <!-- 登录方式切换 -->
    <view class="mode-tabs">
      <view class="mode-tab" :class="{ active: mode === 'wechat' }" @tap="switchMode('wechat')">微信登录</view>
      <view class="mode-tab" :class="{ active: mode === 'account' }" @tap="switchMode('account')">账号登录</view>
    </view>

    <!-- 账号密码表单 -->
    <view v-if="mode === 'account'" class="form">
      <view class="form-item">
        <input
          v-model="username"
          class="form-input"
          placeholder="用户名"
          :maxlength="30"
          placeholder-class="placeholder"
        />
      </view>
      <view class="form-item">
        <input
          v-model="password"
          class="form-input"
          password
          placeholder="密码"
          :maxlength="30"
          placeholder-class="placeholder"
        />
      </view>
      <button class="login-btn account-btn" :loading="loading" :disabled="loading" @tap="handleLogin">
        {{ loading ? '登录中…' : '登录' }}
      </button>
      <view class="register-entry">
        <text class="register-tip">还没有账号？</text>
        <text class="register-link" @tap="goRegister">立即注册</text>
      </view>
    </view>

    <!-- 微信一键登录 -->
    <view v-else class="wechat-zone">
      <view class="features">
        <view class="feature">📺 视频课时随时学习，支持试看</view>
        <view class="feature">📝 课程配套题库，高效刷题备考</view>
        <view class="feature">🎟️ 输入机构兑换码，一键开通课程</view>
      </view>
      <button class="login-btn" :loading="loading" :disabled="loading" @tap="handleLogin">
        微信一键登录
      </button>
    </view>

    <view class="privacy">
      <view class="agree-checkbox" :class="{ checked: agreeChecked }" @tap="agreeChecked = !agreeChecked">
        <text v-if="agreeChecked" class="agree-tick">✓</text>
      </view>
      <view class="privacy-text-wrap">
        <text class="privacy-text">已阅读并同意</text>
        <text class="privacy-link" @tap.stop="goAgreement('USER')">《用户协议》</text>
        <text class="privacy-text">与</text>
        <text class="privacy-link" @tap.stop="goAgreement('PRIVACY')">《隐私政策》</text>
      </view>
    </view>
  </view>
</template>

<style scoped>
.page {
  padding: 100rpx 60rpx 60rpx;
  display: flex;
  flex-direction: column;
  align-items: center;
  min-height: 100vh;
  background: #ffffff;
  box-sizing: border-box;
}

.brand {
  display: flex;
  flex-direction: column;
  align-items: center;
}

.logo {
  width: 140rpx;
  height: 140rpx;
  border-radius: 32rpx;
  background: linear-gradient(135deg, #2f6bff, #6f9bff);
  color: #ffffff;
  font-size: 64rpx;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
}

.brand-name {
  font-size: 40rpx;
  font-weight: 700;
  margin-top: 30rpx;
  color: #26282c;
}

.brand-slogan {
  font-size: 26rpx;
  color: #7a8290;
  margin-top: 12rpx;
}

.mode-tabs {
  display: flex;
  margin-top: 70rpx;
  border-bottom: 1rpx solid #f0f1f4;
  width: 100%;
}

.mode-tab {
  flex: 1;
  text-align: center;
  font-size: 30rpx;
  color: #7a8290;
  padding-bottom: 20rpx;
}

.mode-tab.active {
  color: #2f6bff;
  font-weight: 700;
  border-bottom: 4rpx solid #2f6bff;
}

.form {
  width: 100%;
  margin-top: 50rpx;
}

.form-item {
  background: #f5f6f8;
  border-radius: 14rpx;
  padding: 6rpx 26rpx;
  margin-bottom: 26rpx;
}

.form-input {
  font-size: 30rpx;
  height: 88rpx;
}

.placeholder {
  color: #b3b8c2;
}

.register-entry {
  margin-top: 30rpx;
  text-align: center;
  font-size: 26rpx;
}

.register-tip {
  color: #7a8290;
}

.register-link {
  color: #2f6bff;
}

.wechat-zone {
  width: 100%;
  margin-top: 60rpx;
}

.features {
  width: 100%;
  margin-bottom: 60rpx;
}

.feature {
  font-size: 28rpx;
  color: #3d4148;
  padding: 18rpx 0;
}

.login-btn {
  width: 100%;
  margin-top: 20rpx;
  background: #07c160;
  color: #ffffff;
  font-size: 32rpx;
  border-radius: 999rpx;
}

.login-btn.account-btn {
  margin-top: 0;
  background: #2f6bff;
}

.login-btn[disabled] {
  opacity: 0.7;
}

.privacy {
  margin-top: 40rpx;
  display: flex;
  align-items: flex-start;
  justify-content: center;
  line-height: 1.6;
}

.agree-checkbox {
  width: 32rpx;
  height: 32rpx;
  border: 2rpx solid #c0c6cf;
  border-radius: 50%;
  margin-right: 10rpx;
  margin-top: 4rpx;
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: center;
}

.agree-checkbox.checked {
  background: #07c160;
  border-color: #07c160;
}

.agree-tick {
  color: #ffffff;
  font-size: 20rpx;
  line-height: 1;
}

.privacy-text-wrap {
  font-size: 22rpx;
  color: #a0a6b0;
  text-align: left;
}

.privacy-link {
  color: #2979ff;
  font-size: 22rpx;
}
</style>
