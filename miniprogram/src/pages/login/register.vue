<script setup>
// 注册页（FR-A11）：用户名/密码/姓名/身份证/手机号五项必填，注册成功即登录；
// 本地格式校验后提交，身份证校验位由后端校验
import { ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { registerAccount } from '@/store/user'

const form = ref({
  username: '',
  password: '',
  confirmPassword: '',
  realName: '',
  idCard: '',
  phone: ''
})
const agreeChecked = ref(false)
const submitting = ref(false)

onLoad(() => {})

function goAgreement(type) {
  uni.navigateTo({ url: `/pages/agreement/detail?type=${type}` })
}

// 逐项本地校验（格式），身份证校验位与重复性由后端校验
function validate() {
  const f = form.value
  if (!/^[A-Za-z0-9_]{6,30}$/.test(f.username)) {
    return '用户名须为 6-30 位字母、数字或下划线'
  }
  if (!/^(?=.*[A-Za-z])(?=.*\d).{8,30}$/.test(f.password)) {
    return '密码须为 8-30 位且同时包含字母与数字'
  }
  if (f.password !== f.confirmPassword) {
    return '两次输入的密码不一致'
  }
  if (!f.realName.trim()) {
    return '请填写姓名'
  }
  if (!/^\d{17}[\dXx]$/.test(f.idCard)) {
    return '请输入 18 位身份证号'
  }
  if (!/^1\d{10}$/.test(f.phone)) {
    return '手机号格式不正确'
  }
  if (!agreeChecked.value) {
    return '请先阅读并同意《用户协议》与《隐私政策》'
  }
  return ''
}

async function submit() {
  if (submitting.value) return
  const error = validate()
  if (error) {
    uni.showToast({ title: error, icon: 'none' })
    return
  }
  submitting.value = true
  try {
    const data = await registerAccount({
      username: form.value.username.trim(),
      password: form.value.password,
      realName: form.value.realName.trim(),
      idCard: form.value.idCard.trim(),
      phone: form.value.phone.trim()
    })
    // 注册时身份信息已绑齐，不触发补绑提示（FR-A10）
    uni.showToast({ title: '注册成功，欢迎加入', icon: 'success' })
    setTimeout(() => {
      const pages = getCurrentPages()
      if (pages.length > 1) {
        uni.navigateBack()
      } else {
        uni.switchTab({ url: '/pages/index/index' })
      }
    }, 800)
    return data
  } catch (e) {
    // 失败已在请求层 toast（用户名/身份证/手机号重复等）
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <view class="page">
    <view class="intro">
      <view class="intro-title">注册账号</view>
      <view class="intro-desc">姓名、身份证号与手机号用于机构实名核验，注册即完成绑定</view>
    </view>

    <view class="form">
      <view class="form-item">
        <view class="item-label"><text class="required-star">*</text>用户名</view>
        <input
          v-model="form.username"
          class="form-input"
          placeholder="6-30 位字母、数字或下划线"
          :maxlength="30"
          placeholder-class="placeholder"
        />
      </view>
      <view class="form-item">
        <view class="item-label"><text class="required-star">*</text>密码</view>
        <input
          v-model="form.password"
          class="form-input"
          password
          placeholder="8-30 位，须包含字母与数字"
          :maxlength="30"
          placeholder-class="placeholder"
        />
      </view>
      <view class="form-item">
        <view class="item-label"><text class="required-star">*</text>确认密码</view>
        <input
          v-model="form.confirmPassword"
          class="form-input"
          password
          placeholder="再次输入密码"
          :maxlength="30"
          placeholder-class="placeholder"
        />
      </view>
      <view class="form-item">
        <view class="item-label"><text class="required-star">*</text>姓名</view>
        <input
          v-model="form.realName"
          class="form-input"
          placeholder="真实姓名（机构核验用）"
          :maxlength="30"
          placeholder-class="placeholder"
        />
      </view>
      <view class="form-item">
        <view class="item-label"><text class="required-star">*</text>身份证号</view>
        <input
          v-model="form.idCard"
          class="form-input"
          type="idcard"
          placeholder="18 位身份证号"
          :maxlength="18"
          placeholder-class="placeholder"
        />
      </view>
      <view class="form-item">
        <view class="item-label"><text class="required-star">*</text>手机号</view>
        <input
          v-model="form.phone"
          class="form-input"
          type="number"
          placeholder="11 位手机号"
          :maxlength="11"
          placeholder-class="placeholder"
        />
      </view>
    </view>

    <button class="submit-btn" :class="{ busy: submitting }" :disabled="submitting" @tap="submit">
      {{ submitting ? '注册中…' : '注册并登录' }}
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
  padding: 60rpx 48rpx;
  min-height: 100vh;
  background: #ffffff;
  box-sizing: border-box;
}

.intro-title {
  font-size: 40rpx;
  font-weight: 700;
  color: #26282c;
}

.intro-desc {
  font-size: 24rpx;
  color: #7a8290;
  margin-top: 12rpx;
  line-height: 1.6;
}

.form {
  margin-top: 50rpx;
}

.form-item {
  background: #f5f6f8;
  border-radius: 14rpx;
  padding: 20rpx 26rpx 10rpx;
  margin-bottom: 26rpx;
}

.item-label {
  font-size: 22rpx;
  color: #8a90a0;
}

.required-star {
  color: #e53935;
  margin-right: 6rpx;
}

.form-input {
  font-size: 30rpx;
  height: 76rpx;
}

.placeholder {
  color: #b3b8c2;
}

.submit-btn {
  margin-top: 30rpx;
  background: #2f6bff;
  color: #ffffff;
  font-size: 32rpx;
  border-radius: 999rpx;
}

.submit-btn.busy {
  opacity: 0.6;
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
