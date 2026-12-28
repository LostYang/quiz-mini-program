<script setup>
// 成绩排行榜（FR-E17）：某模拟考试成绩榜——每人最佳成绩，前 100 名 + 本人名次
// 默认匿名展示（匿名学员），可在此开启「实名上榜」显示昵称（§9.8 用户 opt-in）
import { ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { apiExamRank, apiUpdateRankSetting } from '@/api/rank'
import { formatDuration } from '@/utils/format'

const blueprintId = ref(null)
const loading = ref(true)
const rank = ref(null)
// 匿名开关交互中标记，避免列表刷新时开关抖动
const switching = ref(false)

onLoad((query) => {
  blueprintId.value = query.blueprintId
  load()
})

async function load() {
  loading.value = true
  try {
    rank.value = await apiExamRank(blueprintId.value)
  } catch (e) {
    // 失败已在请求层 toast
  } finally {
    loading.value = false
  }
}

// 实名上榜开关：更新后刷新榜单（匿名条目名称即时生效）
async function onOptInChange(e) {
  const optIn = !!e.detail.value
  switching.value = true
  try {
    await apiUpdateRankSetting(optIn)
    await load()
    uni.showToast({ title: optIn ? '已实名上榜' : '已匿名上榜', icon: 'none' })
  } catch (err) {
    // 失败回滚开关（重新加载取服务端真实状态）
    await load().catch(() => {})
  } finally {
    switching.value = false
  }
}

// 前三名徽章文案
function medalText(entry) {
  return ['🥇', '🥈', '🥉'][entry.rank - 1] || ''
}

// 用时展示：交卷时间 - 开始时间（秒）
function durationText(entry) {
  if (!entry.durationSeconds) return ''
  return '用时 ' + formatDuration(entry.durationSeconds)
}

// 交卷日期：yyyy-mm-dd（iOS 兼容在 formatDuration 外仅做展示截取）
function dateText(entry) {
  const s = String(entry.submittedAt || '')
  return s.length >= 10 ? s.slice(0, 10) : ''
}
</script>

<template>
  <view class="page">
    <view v-if="loading" class="loading">加载中…</view>

    <template v-if="rank">
      <!-- 头部：考试信息 + 我的名次 + 匿名开关 -->
      <view class="head-card">
        <view class="head-title">{{ rank.blueprintName || '模拟考试' }}</view>
        <view class="head-sub">{{ rank.participantCount }} 人已上榜 · 及格线 {{ rank.passScore }} 分</view>
        <view class="head-mine">
          <template v-if="rank.mine">
            <view class="mine-rank">
              <text class="mine-rank-num">第 {{ rank.mine.rank }} 名</text>
              <text class="mine-score">{{ rank.mine.score }} / {{ rank.mine.totalScore }}</text>
              <text class="mine-passed" :class="rank.mine.passed ? 'ok' : 'no'">{{ rank.mine.passed ? '及格' : '未及格' }}</text>
            </view>
            <view v-if="durationText(rank.mine)" class="mine-meta">
              {{ durationText(rank.mine) }} · {{ dateText(rank.mine) }}
            </view>
          </template>
          <view v-else class="mine-empty">交卷后即可查看你的名次</view>
        </view>
        <view class="optin-row">
          <view class="optin-text">
            <view class="optin-label">实名上榜</view>
            <view class="optin-tip">默认匿名展示；开启后榜单显示你的昵称</view>
          </view>
          <switch :checked="!!rank.optIn" :disabled="switching" color="#2f6bff" @change="onOptInChange" />
        </view>
      </view>

      <!-- 榜单 -->
      <view v-if="!rank.entries || !rank.entries.length" class="empty">暂无人上榜，快来抢占第一</view>
      <view v-else class="rank-list">
        <view
          v-for="entry in rank.entries"
          :key="entry.rank"
          class="rank-row"
          :class="{ mine: entry.mine }"
        >
          <view class="rank-no">
            <text v-if="medalText(entry)" class="medal">{{ medalText(entry) }}</text>
            <text v-else class="no-text">{{ entry.rank }}</text>
          </view>
          <view class="rank-name">{{ entry.name }}</view>
          <view class="rank-score">
            <text class="score" :class="{ fail: !entry.passed }">{{ entry.score }}</text>
            <text class="full"> / {{ entry.totalScore }}</text>
          </view>
          <view class="rank-meta">
            <view>{{ durationText(entry) }}</view>
            <view class="rank-date">{{ dateText(entry) }}</view>
          </view>
        </view>
        <view v-if="rank.entries.length >= 100" class="more-tip">仅展示前 100 名</view>
      </view>
    </template>
  </view>
</template>

<style scoped>
.page {
  padding: 24rpx 24rpx 40rpx;
  min-height: 100vh;
  background: #f5f6fa;
}

.loading {
  text-align: center;
  color: #9aa2af;
  font-size: 26rpx;
  padding: 120rpx 0;
}

.head-card {
  background: #ffffff;
  border-radius: 20rpx;
  padding: 32rpx 28rpx;
}

.head-title {
  font-size: 32rpx;
  font-weight: 700;
  color: #26282c;
}

.head-sub {
  margin-top: 10rpx;
  font-size: 24rpx;
  color: #9aa2af;
}

.head-mine {
  margin-top: 24rpx;
  background: #f7f9ff;
  border-radius: 16rpx;
  padding: 24rpx;
}

.mine-rank {
  display: flex;
  align-items: baseline;
  flex-wrap: wrap;
  gap: 16rpx;
}

.mine-rank-num {
  font-size: 34rpx;
  font-weight: 700;
  color: #2f6bff;
}

.mine-score {
  font-size: 28rpx;
  font-weight: 600;
  color: #26282c;
}

.mine-passed {
  font-size: 22rpx;
  padding: 4rpx 16rpx;
  border-radius: 999rpx;
}

.mine-passed.ok {
  color: #17b26a;
  background: rgba(23, 178, 106, 0.1);
}

.mine-passed.no {
  color: #ff5b2e;
  background: rgba(255, 91, 46, 0.1);
}

.mine-meta {
  margin-top: 10rpx;
  font-size: 22rpx;
  color: #9aa2af;
}

.mine-empty {
  font-size: 26rpx;
  color: #7a8290;
}

.optin-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 24rpx;
  padding-top: 24rpx;
  border-top: 1rpx solid #f2f3f6;
}

.optin-label {
  font-size: 26rpx;
  font-weight: 600;
  color: #26282c;
}

.optin-tip {
  margin-top: 6rpx;
  font-size: 22rpx;
  color: #9aa2af;
}

.empty {
  text-align: center;
  color: #9aa2af;
  font-size: 26rpx;
  padding: 120rpx 0;
  background: #ffffff;
  border-radius: 20rpx;
  margin-top: 20rpx;
}

.rank-list {
  margin-top: 20rpx;
  background: #ffffff;
  border-radius: 20rpx;
  padding: 12rpx 0;
}

.rank-row {
  display: flex;
  align-items: center;
  padding: 22rpx 28rpx;
  border-bottom: 1rpx solid #f2f3f6;
}

.rank-row:last-child {
  border-bottom: none;
}

.rank-row.mine {
  background: #f7f9ff;
}

.rank-no {
  width: 72rpx;
  flex-shrink: 0;
  text-align: center;
}

.medal {
  font-size: 40rpx;
}

.no-text {
  font-size: 28rpx;
  font-weight: 700;
  color: #7a8290;
}

.rank-name {
  flex: 1;
  min-width: 0;
  font-size: 28rpx;
  color: #26282c;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  margin-right: 16rpx;
}

.rank-row.mine .rank-name {
  color: #2f6bff;
  font-weight: 600;
}

.rank-score {
  flex-shrink: 0;
  margin-right: 24rpx;
}

.score {
  font-size: 30rpx;
  font-weight: 700;
  color: #17b26a;
}

.score.fail {
  color: #ff5b2e;
}

.full {
  font-size: 22rpx;
  color: #9aa2af;
}

.rank-meta {
  flex-shrink: 0;
  width: 190rpx;
  text-align: right;
  font-size: 20rpx;
  color: #9aa2af;
  line-height: 1.6;
}

.rank-date {
  color: #b6bcc6;
}

.more-tip {
  text-align: center;
  font-size: 22rpx;
  color: #9aa2af;
  padding: 18rpx 0 8rpx;
}
</style>
