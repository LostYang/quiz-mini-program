<script setup>
// 登录页：wx.login code 换学员会话 token
import { ref } from 'vue'
import { loginByWechat } from '@/store/user'

const loading = ref(false)
const agreeChecked = ref(false)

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

async function handleLogin() {
  if (loading.value) return
  if (!ensureAgreed()) return
  loading.value = true
  try {
    const data = await loginByWechat()
    // FR-A10：手机号或身份证号未绑定时提示补绑（含老账号，未补齐每次登录继续提示）
    if (data.needProfile) {
      promptBindProfile(data)
      return
    }
    uni.showToast({ title: data.isNew ? '欢迎加入' : '欢迎回来', icon: 'none' })
    setTimeout(backOrHome, 600)
  } catch (e) {
    // 失败原因已在请求层 toast（网络异常/微信登录失败等）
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

    <!-- 能力说明 -->
    <view class="features">
      <view class="feature">📺 视频课时随时学习，支持试看</view>
      <view class="feature">📝 课程配套题库，高效刷题备考</view>
      <view class="feature">🎟️ 输入机构兑换码，一键开通课程</view>
    </view>

    <!-- 登录按钮 -->
    <button class="login-btn" :loading="loading" :disabled="loading" @tap="handleLogin">
      微信一键登录
    </button>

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
  padding: 120rpx 60rpx 60rpx;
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

.features {
  width: 100%;
  margin-top: 80rpx;
}

.feature {
  font-size: 28rpx;
  color: #3d4148;
  padding: 18rpx 0;
}

.login-btn {
  width: 100%;
  margin-top: 80rpx;
  background: #07c160;
  color: #ffffff;
  font-size: 32rpx;
  border-radius: 999rpx;
}

.login-btn[disabled] {
  opacity: 0.7;
}

.privacy {
  margin-top: 30rpx;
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
