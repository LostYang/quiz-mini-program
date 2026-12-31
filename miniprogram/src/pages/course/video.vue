<script setup>
// 课时播放页：play-auth 签名地址播放 + 断点续看 + 进度上报 + 防快进（FR-V03/V06/V07/V09/V14/V15/V17）
import { ref } from 'vue'
import { onLoad, onUnload } from '@dcloudio/uni-app'
import { apiPlayAuth, apiReportProgress } from '@/api/video'
import { isLoggedIn } from '@/store/user'
import { resolveUrl } from '@/utils/request'

const videoId = ref(null)
const courseId = ref(null)
const auth = ref(null)
const loading = ref(true)
const loadError = ref('')
const resumeTip = ref('')

let videoContext = null
let seeked = false
let playing = false
let hasPlayed = false // 是否真正播放过（H5 不依赖 videoContext，避免上报被门控）
let playedMs = 0 // 本次未上报的有效播放时长（wall-clock，仅播放中累计）
let lastTick = 0
let timer = null
let currentTime = 0 // 当前播放位置（秒，浮点）
let maxAllowedTime = 0 // 已允许播放到达的最大进度（秒），超过即判定为快进
let reverting = false // 正在把进度拉回允许位置
let lastRevertTipAt = 0
// 正常播放 timeupdate 间隔约 0.25~1 秒，留 1.5 秒容差避免误判
const FORWARD_TOLERANCE = 1.5

onLoad((query) => {
  videoId.value = query.id
  courseId.value = query.courseId
  loadAuth()
})

onUnload(() => {
  stopTimer()
  reportProgress()
})

async function loadAuth() {
  loading.value = true
  loadError.value = ''
  try {
    auth.value = await apiPlayAuth(videoId.value)
    // 断点续看位置视为合法起点，其余进度只能顺序播放到达
    const lastPos = auth.value.lastPositionSeconds || 0
    maxAllowedTime = auth.value.completed === 1 ? 0 : (lastPos > 5 ? lastPos : 0)
    uni.setNavigationBarTitle({ title: auth.value.title || '课时播放' })
  } catch (e) {
    loadError.value = (e && e.message) || '获取播放地址失败'
  } finally {
    loading.value = false
  }
}

// video 组件就绪（Vue3 需在 onReady 周期外创建上下文，这里惰性创建）
function ensureContext() {
  if (!videoContext) {
    videoContext = uni.createVideoContext('lesson-player')
  }
  return videoContext
}

// 定位播放位置：H5 直接操作 video DOM（uni videoContext.seek 在 H5 不可靠），小程序端走 videoContext
function seekTo(seconds) {
  // #ifdef H5
  const el = document.querySelector('#lesson-player video') || document.querySelector('video')
  if (el) {
    el.currentTime = seconds
    return
  }
  // #endif
  // #ifndef H5
  ensureContext().seek(seconds)
  // #endif
}

// 断点续看（FR-V06）：已看完课时从头重学；未完成且断点 >5s 才续播
function tryResume() {
  if (seeked || !auth.value) return
  seeked = true
  const lastPos = auth.value.lastPositionSeconds || 0
  if (auth.value.completed === 1) {
    return
  }
  if (lastPos > 5) {
    seekTo(lastPos)
    resumeTip.value = `已为你续播到 ${formatSec(lastPos)}`
    setTimeout(() => (resumeTip.value = ''), 3000)
  }
}

function onLoadedMetadata() {
  // H5 需 metadata 加载后才能设置 currentTime
  tryResume()
}

function onPlay() {
  playing = true
  hasPlayed = true
  lastTick = Date.now()
  tryResume()
  startTimer()
}

function onPause() {
  playing = false
  stopTimer()
  reportProgress()
}

function onEnded() {
  playing = false
  stopTimer()
  reportProgress()
}

// 防快进（FR-V09）：拖进度条跳转超过允许进度时，立刻拉回并提示
function rollbackToAllowed() {
  const target = Math.max(0, maxAllowedTime)
  currentTime = target
  lastTick = Date.now()
  reverting = true
  seekTo(target)
  const now = Date.now()
  if (now - lastRevertTipAt > 2000) {
    lastRevertTipAt = now
    uni.showToast({ title: '学习过程中不允许快进', icon: 'none' })
  }
}

function onTimeUpdate(e) {
  const t = (e.detail && e.detail.currentTime) || 0
  if (t > maxAllowedTime + FORWARD_TOLERANCE) {
    if (!reverting) {
      rollbackToAllowed()
    }
    return
  }
  if (reverting) {
    reverting = false
  }
  currentTime = t
  if (t > maxAllowedTime) {
    maxAllowedTime = t
  }
  const now = Date.now()
  if (playing && lastTick) {
    playedMs += now - lastTick
  }
  lastTick = now
}

function onError() {
  loadError.value = '视频加载失败，请检查网络后重试'
}

function retry() {
  loadAuth()
}

// 每 15 秒自动上报（FR-V07）
function startTimer() {
  stopTimer()
  timer = setInterval(reportProgress, 15000)
}

function stopTimer() {
  if (timer) {
    clearInterval(timer)
    timer = null
  }
}

// 上报断点与有效观看增量；游客试看记录不进服务端（未登录不产生学习记录）
function reportProgress() {
  const delta = Math.round(playedMs / 1000)
  playedMs = 0
  lastTick = playing ? Date.now() : 0
  if (!isLoggedIn() || !hasPlayed) {
    return
  }
  const position = Math.floor(currentTime)
  apiReportProgress(videoId.value, {
    positionSeconds: position,
    watchedDeltaSeconds: Math.min(delta, 60)
  }).catch(() => {
    // 上报失败不打断播放（网络抖动时静默，下个周期重试）
  })
}

function formatSec(sec) {
  const m = Math.floor(sec / 60)
  const s = sec % 60
  return `${m}:${String(s).padStart(2, '0')}`
}

function back() {
  uni.navigateBack()
}

// 试看结束/未开通引导购买（FR-V14）
function goBuy() {
  if (courseId.value) {
    uni.navigateBack()
  } else {
    uni.switchTab({ url: '/pages/index/index' })
  }
}
</script>

<template>
  <view class="page">
    <view v-if="loading" class="tip">正在获取播放地址…</view>

    <template v-else-if="auth && auth.playUrl">
      <video
        id="lesson-player"
        class="player"
        :src="resolveUrl(auth.playUrl)"
        :title="auth.title"
        controls
        autoplay
        show-center-play-btn
        :enable-progress-gesture="false"
        :enable-play-gesture="true"
        @play="onPlay"
        @pause="onPause"
        @ended="onEnded"
        @loadedmetadata="onLoadedMetadata"
        @timeupdate="onTimeUpdate"
        @error="onError"
      />

      <view v-if="resumeTip" class="resume-tip">{{ resumeTip }}</view>

      <view class="info">
        <view class="title">{{ auth.title }}</view>
        <view v-if="auth.trial" class="trial-tip">
          当前为试看课时，开通课程后可学习全部内容
        </view>
        <!-- 防下载/版权提示（FR-V17）：不提供下载入口 -->
        <view class="copyright">课程视频仅供在线学习，请勿录制、下载、传播</view>
      </view>

      <view v-if="auth.trial" class="buy-bar" @tap="goBuy">开通课程，解锁全部课时 ›</view>
    </template>

    <view v-else class="error">
      <view class="error-title">暂时无法播放</view>
      <view class="error-desc">{{ loadError || '请返回课程详情重新进入' }}</view>
      <view class="actions">
        <button class="btn primary" @tap="retry">重试</button>
        <button class="btn" @tap="back">返回课程</button>
      </view>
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

.tip {
  color: #8a8f99;
  text-align: center;
  padding: 200rpx 0;
}

.player {
  width: 100%;
  height: 422rpx;
}

.resume-tip {
  margin: 16rpx 24rpx 0;
  text-align: center;
  color: #2f6bff;
  background: rgba(47, 107, 255, 0.15);
  font-size: 24rpx;
  padding: 12rpx;
  border-radius: 12rpx;
}

.info {
  padding: 30rpx 24rpx;
}

.title {
  color: #ffffff;
  font-size: 30rpx;
  font-weight: 600;
}

.trial-tip {
  margin-top: 20rpx;
  text-align: center;
  color: #ffd25f;
  font-size: 26rpx;
}

.copyright {
  margin-top: 24rpx;
  text-align: center;
  color: #6a707c;
  font-size: 22rpx;
}

.buy-bar {
  margin: 10rpx 24rpx;
  text-align: center;
  background: linear-gradient(90deg, #ff7a45, #ff5b2e);
  color: #ffffff;
  font-size: 30rpx;
  font-weight: 600;
  border-radius: 999rpx;
  padding: 22rpx 0;
}

.error {
  text-align: center;
  padding: 160rpx 0 0;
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

.actions {
  margin-top: 40rpx;
  padding: 0 60rpx;
}

.btn {
  background: #2a2f3a;
  color: #c9ced8;
  font-size: 30rpx;
  border-radius: 999rpx;
}

.btn.primary {
  background: #2f6bff;
  color: #ffffff;
  margin-bottom: 20rpx;
}
</style>
