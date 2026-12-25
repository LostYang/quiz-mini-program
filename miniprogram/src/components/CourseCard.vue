<script setup>
// 课程卡片（首页精选/课程列表/我的课程共用）
import { computed } from 'vue'
import { fenToYuan, formatDuration } from '@/utils/format'

const props = defineProps({
  course: { type: Object, required: true }
})
const emit = defineEmits(['select'])

const priceText = computed(() => {
  const c = props.course
  if (c.authorized) return '已开通'
  if (c.chargeType === 'FREE') return '免费'
  return '¥' + fenToYuan(c.price)
})

const durationText = computed(() => formatDuration(props.course.totalDuration))
</script>

<template>
  <view class="course-card" @tap="emit('select', course)">
    <view class="cover">
      <image v-if="course.cover" class="cover-img" :src="course.cover" mode="aspectFill" />
      <view v-else class="cover-holder">精选课程</view>
    </view>
    <view class="info">
      <view class="name">{{ course.name }}</view>
      <view class="meta">
        {{ course.workTypeName || '通用' }} · {{ course.videoCount || 0 }}课时 · {{ durationText }}
      </view>
      <view class="bottom">
        <view class="price" :class="{ green: course.chargeType === 'FREE' || course.authorized }">
          {{ priceText }}
        </view>
        <view v-if="course.trialVideoCount > 0 && !course.authorized" class="trial">
          可试看{{ course.trialVideoCount }}课时
        </view>
      </view>
    </view>
  </view>
</template>

<style scoped>
.course-card {
  display: flex;
  background: #ffffff;
  border-radius: 16rpx;
  padding: 20rpx;
  margin-bottom: 20rpx;
}

.cover {
  width: 220rpx;
  height: 150rpx;
  border-radius: 12rpx;
  overflow: hidden;
  flex-shrink: 0;
  background: linear-gradient(135deg, #2f6bff, #6f9bff);
  display: flex;
  align-items: center;
  justify-content: center;
}

.cover-img {
  width: 100%;
  height: 100%;
}

.cover-holder {
  color: #ffffff;
  font-size: 26rpx;
}

.info {
  flex: 1;
  margin-left: 20rpx;
  min-width: 0;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
}

.name {
  font-size: 30rpx;
  font-weight: 600;
  color: #26282c;
  overflow: hidden;
  text-overflow: ellipsis;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}

.meta {
  font-size: 24rpx;
  color: #7a8290;
  margin-top: 8rpx;
}

.bottom {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.price {
  color: #ff5b2e;
  font-size: 32rpx;
  font-weight: 700;
}

.price.green {
  color: #17b26a;
  font-size: 26rpx;
}

.trial {
  font-size: 22rpx;
  color: #2f6bff;
  background: #e8efff;
  padding: 4rpx 12rpx;
  border-radius: 999rpx;
}
</style>
