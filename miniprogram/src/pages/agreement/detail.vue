<template>
  <view class="agreement-page">
    <view v-if="agreement" class="agreement-card">
      <view class="agreement-title">{{ agreement.title }}</view>
      <view v-if="agreement.updatedAt" class="agreement-time">更新时间：{{ formatTime(agreement.updatedAt) }}</view>
      <view class="agreement-content">
        <rich-text :nodes="agreement.content || ''"></rich-text>
      </view>
    </view>
    <view v-else-if="!loading" class="agreement-empty">
      <text>协议暂未配置，请稍后再试</text>
    </view>
  </view>
</template>

<script setup>
import { onLoad } from '@dcloudio/uni-app'
import { ref } from 'vue'
import { apiAgreementByType } from '@/api/operation'

const loading = ref(true)
const agreement = ref(null)

// 支持的协议类型（与后端白名单一致）
const TYPE_TITLES = {
  USER: '用户服务协议',
  PRIVACY: '隐私政策',
  COURSE: '课程服务协议',
  PURCHASE: '购买协议',
  AFTER_SALES: '售后规则'
}

const formatTime = (val) => {
  if (!val) return ''
  return String(val).slice(0, 10)
}

onLoad((query) => {
  const type = (query && query.type) || ''
  uni.setNavigationBarTitle({ title: TYPE_TITLES[type] || '协议' })
  if (!TYPE_TITLES[type]) {
    loading.value = false
    return
  }
  apiAgreementByType(type)
    .then((data) => {
      agreement.value = data || null
    })
    .catch(() => {
      agreement.value = null
    })
    .finally(() => {
      loading.value = false
    })
})
</script>

<style lang="scss" scoped>
.agreement-page {
  padding: 24rpx;
  min-height: 100vh;
  background: #f5f6fa;

  .agreement-card {
    background: #ffffff;
    border-radius: 16rpx;
    padding: 32rpx;
  }

  .agreement-title {
    font-size: 36rpx;
    font-weight: bold;
    color: #262626;
    text-align: center;
  }

  .agreement-time {
    margin-top: 12rpx;
    font-size: 24rpx;
    color: #999999;
    text-align: center;
  }

  .agreement-content {
    margin-top: 24rpx;
    font-size: 28rpx;
    color: #333333;
    line-height: 1.7;
  }

  .agreement-empty {
    margin-top: 200rpx;
    text-align: center;
    font-size: 26rpx;
    color: #999999;
  }
}
</style>
