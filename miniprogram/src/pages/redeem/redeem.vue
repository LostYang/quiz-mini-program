<script setup>
// 兑换中心：输入 12 位兑换码核销开课（核心闭环：POST /api/redeem，FR-I21 图形验证码防刷）
import { ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { apiRedeem, apiRedeemCaptcha } from '@/api/redeem'
import { isLoggedIn } from '@/store/user'

const code = ref('')
// 图形验证码（FR-I21）：图片 data URL + 本次标识 + 用户输入
const captchaId = ref('')
const captchaCode = ref('')
const captchaImage = ref('')
const submitting = ref(false)
// 兑换成功结果 { courseId, courseName, enrollmentId, orderId }
const result = ref(null)
const logged = ref(isLoggedIn())

// onShow 刷新登录态（从登录页返回后按钮态切换）
onShow(() => {
  logged.value = isLoggedIn()
  // 验证码可能已过期，返回页面时刷新（无验证码时拉取）
  loadCaptcha()
})

// 拉取/刷新图形验证码
function loadCaptcha() {
  apiRedeemCaptcha()
    .then((c) => {
      captchaId.value = c.captchaId
      captchaImage.value = c.image
      captchaCode.value = ''
    })
    .catch(() => {
      captchaImage.value = ''
    })
}

async function handleRedeem() {
  if (!logged.value) {
    goLogin()
    return
  }
  const value = code.value.trim().toUpperCase()
  if (!value) {
    uni.showToast({ title: '请输入兑换码', icon: 'none' })
    return
  }
  if (value.length !== 12) {
    uni.showToast({ title: '兑换码应为 12 位字母数字', icon: 'none' })
    return
  }
  const captcha = captchaCode.value.trim()
  if (!captcha) {
    uni.showToast({ title: '请输入图形验证码', icon: 'none' })
    return
  }
  if (submitting.value) return
  submitting.value = true
  result.value = null
  try {
    result.value = await apiRedeem({
      code: value,
      captchaId: captchaId.value,
      captchaCode: captcha
    })
    code.value = ''
    captchaCode.value = ''
    uni.showToast({ title: '兑换成功', icon: 'success' })
    // 兑换成功后原验证码已消耗，刷新备用
    loadCaptcha()
  } catch (e) {
    // 失败原因已在请求层 toast（验证码错误/兑换码无效/已被使用/已过期等）；验证码已失效，重新拉取
    loadCaptcha()
  } finally {
    submitting.value = false
  }
}

function goStudy() {
  if (result.value) {
    uni.navigateTo({ url: '/pages/course/detail?id=' + result.value.courseId })
  }
}

function goLogin() {
  uni.navigateTo({ url: '/pages/login/login' })
}
</script>

<template>
  <view class="page">
    <view class="card">
      <view class="card-title">兑换码开课</view>
      <view class="card-desc">输入机构发放的 12 位兑换码，核销后立即开通对应课程</view>
      <view class="code-input">
        <input
          v-model="code"
          class="input"
          maxlength="12"
          placeholder="请输入兑换码"
          placeholder-class="ph"
        />
      </view>
      <view class="captcha-row">
        <input
          v-model="captchaCode"
          class="captcha-input"
          maxlength="4"
          placeholder="图形验证码"
          placeholder-class="ph"
        />
        <image
          v-if="captchaImage"
          class="captcha-img"
          :src="captchaImage"
          mode="aspectFill"
          @tap="loadCaptcha"
        />
        <view v-else class="captcha-img captcha-loading" @tap="loadCaptcha">点击加载</view>
      </view>
      <view v-if="captchaImage" class="captcha-tip">看不清？点击图片换一张</view>
      <button
        class="redeem-btn"
        :loading="submitting"
        :disabled="submitting"
        @tap="handleRedeem"
      >
        {{ logged ? '立即兑换' : '登录并兑换' }}
      </button>
      <view v-if="!logged" class="login-tip" @tap="goLogin">
        未登录？点击先完成微信登录 ›
      </view>

      <!-- 兑换结果 -->
      <view v-if="result" class="result">
        <view class="result-icon">✓</view>
        <view class="result-title">兑换成功</view>
        <view class="result-course">{{ result.courseName }}</view>
        <button class="study-btn" @tap="goStudy">去学习</button>
      </view>
    </view>

    <!-- 说明 -->
    <view class="tips">
      <view class="tips-title">兑换说明</view>
      <view class="tips-item">1. 兑换码由培训机构线下/班级群发放，一码一课一人；</view>
      <view class="tips-item">2. 兑换码核销后立即生效，可在「我的-我的课程」中查看；</view>
      <view class="tips-item">3. 若兑换失败请联系发放机构核对兑换码状态。</view>
    </view>
  </view>
</template>

<style scoped>
.page {
  padding: 30rpx 24rpx;
}

.card {
  background: #ffffff;
  border-radius: 20rpx;
  padding: 40rpx 32rpx;
}

.card-title {
  font-size: 36rpx;
  font-weight: 700;
  color: #26282c;
}

.card-desc {
  font-size: 24rpx;
  color: #7a8290;
  margin-top: 12rpx;
}

.code-input {
  margin-top: 40rpx;
  background: #f5f6f8;
  border-radius: 12rpx;
  padding: 24rpx;
}

.input {
  font-size: 36rpx;
  letter-spacing: 8rpx;
  text-transform: uppercase;
  text-align: center;
}

.ph {
  color: #a0a6b0;
  letter-spacing: 0;
  font-size: 28rpx;
}

.captcha-row {
  margin-top: 24rpx;
  display: flex;
  align-items: center;
  gap: 20rpx;
}

.captcha-input {
  flex: 1;
  background: #f5f6f8;
  border-radius: 12rpx;
  padding: 20rpx 24rpx;
  font-size: 32rpx;
  text-align: center;
}

.captcha-img {
  width: 200rpx;
  height: 80rpx;
  border-radius: 12rpx;
  flex-shrink: 0;
}

.captcha-loading {
  background: #f5f6f8;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 24rpx;
  color: #7a8290;
}

.captcha-tip {
  margin-top: 12rpx;
  font-size: 22rpx;
  color: #a0a6b0;
  text-align: right;
}

.redeem-btn {
  margin-top: 40rpx;
  background: #2f6bff;
  color: #ffffff;
  font-size: 32rpx;
  border-radius: 999rpx;
}

.redeem-btn[disabled] {
  opacity: 0.7;
}

.login-tip {
  margin-top: 24rpx;
  text-align: center;
  font-size: 24rpx;
  color: #2f6bff;
}

.result {
  margin-top: 40rpx;
  border-top: 1rpx solid #eef0f4;
  padding-top: 40rpx;
  display: flex;
  flex-direction: column;
  align-items: center;
}

.result-icon {
  width: 88rpx;
  height: 88rpx;
  border-radius: 50%;
  background: #e6f8ef;
  color: #17b26a;
  font-size: 44rpx;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
}

.result-title {
  font-size: 32rpx;
  font-weight: 700;
  margin-top: 20rpx;
  color: #26282c;
}

.result-course {
  font-size: 28rpx;
  color: #3d4148;
  margin-top: 10rpx;
  text-align: center;
}

.study-btn {
  margin-top: 30rpx;
  width: 60%;
  background: #17b26a;
  color: #ffffff;
  font-size: 30rpx;
  border-radius: 999rpx;
}

.tips {
  margin-top: 30rpx;
  background: #ffffff;
  border-radius: 20rpx;
  padding: 32rpx;
}

.tips-title {
  font-size: 28rpx;
  font-weight: 600;
  color: #26282c;
}

.tips-item {
  font-size: 24rpx;
  color: #7a8290;
  margin-top: 14rpx;
  line-height: 1.6;
}
</style>
