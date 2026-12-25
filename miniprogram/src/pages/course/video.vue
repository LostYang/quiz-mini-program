<script setup>
// 课时播放页：video 组件播放（已授权/试看课时才携带播放地址进入）
import { ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'

const title = ref('')
const playUrl = ref('')
const isTrial = ref(false)

onLoad((query) => {
  title.value = decodeURIComponent(query.title || '')
  playUrl.value = decodeURIComponent(query.url || '')
  isTrial.value = query.trial === '1'
  if (title.value) {
    uni.setNavigationBarTitle({ title: title.value })
  }
})

function back() {
  uni.navigateBack()
}
</script>

<template>
  <view class="page">
    <video
      v-if="playUrl"
      class="player"
      :src="playUrl"
      controls
      autoplay
      show-center-play-btn
    />
    <view v-else class="error">
      <view class="error-title">播放地址无效</view>
      <view class="error-desc">请返回课程详情重新进入</view>
    </view>

    <view v-if="isTrial" class="trial-tip">当前为试看课时，开通课程后可学习全部内容</view>

    <view class="actions" v-if="!playUrl">
      <button class="back-btn" @tap="back">返回课程</button>
    </view>
  </view>
</template>

<style scoped>
.page {
  background: #101318;
  min-height: 100vh;
  display: flex;
  flex-direction: column;
}

.player {
  width: 100%;
  height: 422rpx;
}

.error {
  text-align: center;
  padding: 200rpx 0;
}

.error-title {
  color: #ffffff;
  font-size: 32rpx;
  font-weight: 600;
}

.error-desc {
  color: #8a8f99;
  font-size: 26rpx;
  margin-top: 16rpx;
}

.trial-tip {
  margin-top: 30rpx;
  text-align: center;
  color: #ffd25f;
  font-size: 26rpx;
}

.actions {
  margin-top: 40rpx;
  padding: 0 60rpx;
}

.back-btn {
  background: #2f6bff;
  color: #ffffff;
  font-size: 30rpx;
  border-radius: 999rpx;
}
</style>
