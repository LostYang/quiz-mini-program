<script setup>
// 登录页：wx.login code 换学员会话 token
import { ref } from 'vue'
import { loginByWechat } from '@/store/user'

const loading = ref(false)

async function handleLogin() {
  if (loading.value) return
  loading.value = true
  try {
    const data = await loginByWechat()
    uni.showToast({ title: data.isNew ? '欢迎加入' : '欢迎回来', icon: 'none' })
    setTimeout(backOrHome, 600)
  } catch (e) {
    // 失败原因已在请求层 toast（网络异常/微信登录失败等）
  } finally {
    loading.value = false
  }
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
      登录即表示同意用户协议与隐私政策；仅使用微信身份标识用于课程学习记录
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
  font-size: 22rpx;
  color: #a0a6b0;
  text-align: center;
  line-height: 1.6;
}
</style>
