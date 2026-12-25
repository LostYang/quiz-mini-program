<script setup>
// 课程详情：课程信息 + 章节目录（试看标识/播放控制）+ 兑换入口
import { computed, ref } from 'vue'
import { onLoad, onShow } from '@dcloudio/uni-app'
import { apiCourseDetail, apiCourseChapters } from '@/api/course'
import { isLoggedIn } from '@/store/user'
import { fenToYuan, formatDuration } from '@/utils/format'

const courseId = ref(null)
const course = ref(null)
const chapters = ref([])
const loading = ref(true)
const logged = ref(false)

onLoad((query) => {
  courseId.value = Number(query.id)
  loadAll()
})

// 从登录页/兑换页返回时刷新（授权状态会变化）
let firstShow = true
onShow(() => {
  if (firstShow) {
    firstShow = false
    return
  }
  if (courseId.value) {
    loadAll()
  }
})

async function loadAll() {
  loading.value = true
  logged.value = isLoggedIn()
  try {
    const [detail, chapterList] = await Promise.all([
      apiCourseDetail(courseId.value),
      apiCourseChapters(courseId.value)
    ])
    course.value = detail
    chapters.value = chapterList || []
  } catch (e) {
    // 失败已在请求层 toast（课程不存在/已下架等）
  } finally {
    loading.value = false
  }
}

const authorized = computed(() => !!(course.value && course.value.authorized))

const priceText = computed(() => {
  const c = course.value
  if (!c) return ''
  if (c.chargeType === 'FREE') return '免费'
  return '¥' + fenToYuan(c.price)
})

const durationText = computed(() => formatDuration(course.value && course.value.totalDuration))

const trialText = computed(() => {
  const c = course.value
  if (!c || authorized.value) return ''
  const parts = []
  if (c.trialVideoCount > 0) parts.push(`${c.trialVideoCount} 节试看课时`)
  if (c.trialQuestionCount > 0) parts.push(`${c.trialQuestionCount} 道试做题`)
  return parts.join(' · ')
})

// 视频总课时数（后端冗余字段兜底为章节统计）
const videoCount = computed(() => {
  const c = course.value
  if (c && c.videoCount > 0) return c.videoCount
  return chapters.value.reduce((sum, ch) => sum + ((ch.videos || []).length), 0)
})

function tapVideo(video) {
  if (video.playable && video.playUrl) {
    const isTrial = video.freeTrial === 1 ? 1 : 0
    uni.navigateTo({
      url:
        '/pages/course/video?title=' +
        encodeURIComponent(video.title) +
        '&url=' +
        encodeURIComponent(video.playUrl) +
        '&trial=' +
        isTrial
    })
    return
  }
  if (!logged.value) {
    uni.showToast({ title: '请先登录', icon: 'none' })
    setTimeout(() => uni.navigateTo({ url: '/pages/login/login' }), 500)
    return
  }
  uni.showToast({ title: '本课时需开通课程后学习', icon: 'none' })
}

// 开始学习：跳到第一个可播放课时
function startStudy() {
  for (const ch of chapters.value) {
    const first = (ch.videos || []).find((v) => v.playable && v.playUrl)
    if (first) {
      tapVideo(first)
      return
    }
  }
  uni.showToast({ title: '暂无可播放课时', icon: 'none' })
}

// 未开通：引导兑换（tab 页需 switchTab）
function goRedeem() {
  if (!logged.value) {
    uni.navigateTo({ url: '/pages/login/login' })
    return
  }
  uni.switchTab({ url: '/pages/redeem/redeem' })
}
</script>

<template>
  <view class="page">
    <view v-if="loading" class="loading">加载中…</view>

    <template v-if="course">
      <!-- 课程信息头 -->
      <view class="head">
        <view class="cover">
          <image v-if="course.cover" class="cover-img" :src="course.cover" mode="aspectFill" />
          <view v-else class="cover-holder">精选课程</view>
        </view>
        <view class="head-info">
          <view class="name">{{ course.name }}</view>
          <view class="meta">
            {{ course.workTypeName || '通用' }} · {{ videoCount }}课时 · {{ durationText }}
          </view>
          <view class="price-line">
            <view class="price" :class="{ green: course.chargeType === 'FREE' }">{{ priceText }}</view>
            <view v-if="course.chargeType === 'PAID' && course.originalPrice" class="origin">
              ¥{{ fenToYuan(course.originalPrice) }}
            </view>
            <view v-if="authorized" class="badge-ok">已开通</view>
          </view>
          <view v-if="trialText" class="trial-line">{{ trialText }}</view>
          <view v-if="course.bankCount" class="bank-line">配套题库 {{ course.bankCount }} 套</view>
        </view>
      </view>

      <!-- 课程简介 -->
      <view v-if="course.summary" class="block">
        <view class="block-title">课程简介</view>
        <rich-text class="summary" :nodes="course.summary" />
      </view>

      <!-- 章节目录 -->
      <view class="block">
        <view class="block-title">章节目录</view>
        <view v-for="(ch, ci) in chapters" :key="ch.id" class="chapter">
          <view class="chapter-name">{{ ci + 1 }}. {{ ch.name }}</view>
          <view
            v-for="(v, vi) in ch.videos || []"
            :key="v.id"
            class="video-row"
            @tap="tapVideo(v)"
          >
            <view class="video-index">{{ ci + 1 }}-{{ vi + 1 }}</view>
            <view class="video-title">{{ v.title }}</view>
            <view v-if="v.freeTrial === 1 && !authorized" class="video-tag">试看</view>
            <view class="video-duration">{{ Math.max(1, Math.round((v.duration || 0) / 60)) }}分钟</view>
            <view class="video-state" :class="{ lock: !v.playable }">{{ v.playable ? '▶' : '🔒' }}</view>
          </view>
        </view>
        <view v-if="!chapters.length" class="empty">课程章节整理中</view>
      </view>

      <!-- 底部操作条 -->
      <view class="footer">
        <view v-if="authorized" class="footer-btn primary" @tap="startStudy">开始学习</view>
        <view v-else-if="logged" class="footer-btn primary" @tap="goRedeem">兑换码开通课程</view>
        <view v-else class="footer-btn primary" @tap="goRedeem">登录并开通课程</view>
      </view>
    </template>
  </view>
</template>

<style scoped>
.page {
  padding: 24rpx 24rpx 160rpx;
}

.loading {
  text-align: center;
  color: #7a8290;
  padding: 200rpx 0;
}

.head {
  display: flex;
  background: #ffffff;
  border-radius: 20rpx;
  padding: 24rpx;
}

.cover {
  width: 260rpx;
  height: 180rpx;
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
  font-size: 28rpx;
}

.head-info {
  flex: 1;
  margin-left: 24rpx;
  min-width: 0;
}

.name {
  font-size: 32rpx;
  font-weight: 700;
  color: #26282c;
}

.meta {
  font-size: 24rpx;
  color: #7a8290;
  margin-top: 10rpx;
}

.price-line {
  display: flex;
  align-items: baseline;
  margin-top: 16rpx;
}

.price {
  color: #ff5b2e;
  font-size: 36rpx;
  font-weight: 700;
}

.price.green {
  color: #17b26a;
}

.origin {
  color: #a0a6b0;
  font-size: 24rpx;
  text-decoration: line-through;
  margin-left: 16rpx;
}

.badge-ok {
  margin-left: auto;
  color: #17b26a;
  background: #e6f8ef;
  font-size: 24rpx;
  padding: 4rpx 16rpx;
  border-radius: 999rpx;
}

.trial-line {
  margin-top: 12rpx;
  color: #2f6bff;
  font-size: 24rpx;
}

.bank-line {
  margin-top: 10rpx;
  color: #7a8290;
  font-size: 24rpx;
}

.block {
  margin-top: 24rpx;
  background: #ffffff;
  border-radius: 20rpx;
  padding: 32rpx 24rpx;
}

.block-title {
  font-size: 30rpx;
  font-weight: 700;
  color: #26282c;
  margin-bottom: 24rpx;
}

.summary {
  font-size: 26rpx;
  color: #3d4148;
  line-height: 1.7;
}

.chapter {
  margin-bottom: 30rpx;
}

.chapter:last-child {
  margin-bottom: 0;
}

.chapter-name {
  font-size: 28rpx;
  font-weight: 600;
  color: #26282c;
  padding-bottom: 16rpx;
  border-bottom: 1rpx solid #f2f3f6;
}

.video-row {
  display: flex;
  align-items: center;
  padding: 22rpx 0;
}

.video-index {
  color: #a0a6b0;
  font-size: 24rpx;
  width: 70rpx;
}

.video-title {
  flex: 1;
  min-width: 0;
  font-size: 26rpx;
  color: #3d4148;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.video-tag {
  color: #2f6bff;
  background: #e8efff;
  font-size: 20rpx;
  padding: 2rpx 10rpx;
  border-radius: 999rpx;
  margin: 0 12rpx;
}

.video-duration {
  color: #a0a6b0;
  font-size: 22rpx;
  margin: 0 16rpx;
}

.video-state {
  color: #2f6bff;
  font-size: 26rpx;
}

.video-state.lock {
  color: #c3c8d1;
}

.empty {
  text-align: center;
  color: #a0a6b0;
  font-size: 26rpx;
  padding: 40rpx 0;
}

.footer {
  position: fixed;
  left: 0;
  right: 0;
  bottom: 0;
  padding: 16rpx 24rpx calc(16rpx + env(safe-area-inset-bottom));
  background: #ffffff;
  box-shadow: 0 -4rpx 16rpx rgba(0, 0, 0, 0.04);
}

.footer-btn {
  text-align: center;
  background: #2f6bff;
  color: #ffffff;
  font-size: 32rpx;
  font-weight: 600;
  border-radius: 999rpx;
  padding: 22rpx 0;
}
</style>
