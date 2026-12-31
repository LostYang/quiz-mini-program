<script setup>
// 错题本 Tab 页：未掌握优先，支持课程筛选、标记掌握、错题重练（FR-G）
import { ref } from 'vue'
import { onShow, onReachBottom, onPullDownRefresh } from '@dcloudio/uni-app'
import { apiWrongBook, apiWrongMarkMastered } from '@/api/quiz'
import { apiMyCourses } from '@/api/user'
import { isLoggedIn } from '@/store/user'

const logged = ref(false)
const courses = ref([])
const selectedCourse = ref(null) // null = 全部
const rows = ref([])
const total = ref(0)
const pageNum = ref(1)
const loading = ref(false)
const onlyUnmastered = ref(true)
// 展开的卡片（questionId 集合）
const expanded = ref({})

// 每次进入/返回都刷新：切 Tab、从重练页返回（错题被标记掌握）都能拿到最新状态
onShow(() => {
  logged.value = isLoggedIn()
  if (logged.value) reload()
})

onPullDownRefresh(() => {
  refresh().finally(() => uni.stopPullDownRefresh())
})

onReachBottom(() => {
  if (rows.value.length < total.value) {
    pageNum.value += 1
    load()
  }
})

async function reload() {
  await loadCourses()
  await refresh()
}

async function loadCourses() {
  try {
    const page = await apiMyCourses({ pageNum: 1, pageSize: 50 })
    courses.value = page.rows || []
  } catch (e) {
    courses.value = []
  }
}

async function refresh() {
  pageNum.value = 1
  rows.value = []
  await load()
}

async function load() {
  loading.value = true
  try {
    const params = {
      pageNum: pageNum.value,
      pageSize: 20,
      onlyUnmastered: onlyUnmastered.value ? 1 : 0
    }
    if (selectedCourse.value) {
      params.courseId = selectedCourse.value
    }
    const page = await apiWrongBook(params)
    rows.value = rows.value.concat(page.rows || [])
    total.value = page.total || 0
  } finally {
    loading.value = false
  }
}

function selectCourse(c) {
  selectedCourse.value = c ? c.id : null
  refresh()
}

function toggleMasteredFilter() {
  onlyUnmastered.value = !onlyUnmastered.value
  refresh()
}

function toggleExpand(item) {
  expanded.value[item.questionId] = !expanded.value[item.questionId]
}

async function markMastered(item) {
  try {
    await apiWrongMarkMastered(item.questionId)
    uni.showToast({ title: '已标记掌握', icon: 'success' })
    refresh()
  } catch (e) {
    // 失败已在请求层 toast
  }
}

// 错题重练：需选定具体课程（后端按课程定位错题）
function goWrongPractice() {
  if (!selectedCourse.value) {
    uni.showToast({ title: '请先选择课程筛选', icon: 'none' })
    return
  }
  const c = courses.value.find((x) => x.id === selectedCourse.value)
  uni.navigateTo({
    url:
      '/pages/quiz/practice?courseId=' +
      selectedCourse.value +
      '&mode=WRONG&title=错题重练·' +
      encodeURIComponent(c ? c.name : '错题重练')
  })
}

function goLogin() {
  uni.navigateTo({ url: '/pages/login/login' })
}

const TYPE_NAMES = { JUDGE: '判断', SINGLE: '单选', MULTI: '多选' }

// 图片预览放大（FR-C08）
function previewImages(urls) {
  const list = (urls || []).filter(Boolean)
  if (!list.length) return
  uni.previewImage({ urls: list })
}
</script>

<template>
  <view class="page">
    <!-- 未登录引导 -->
    <view v-if="!logged" class="login-guide">
      <view class="lg-title">登录后同步你的错题本</view>
      <view class="lg-desc">练习和考试中答错的题目会自动收录，逐个消灭错题</view>
      <view class="lg-btn" @tap="goLogin">微信一键登录</view>
    </view>

    <template v-else>
      <!-- 课程筛选 chips -->
      <scroll-view scroll-x class="chips-scroll" enhanced :show-scrollbar="false">
        <view class="chips">
          <view
            class="chip"
            :class="{ active: !selectedCourse }"
            @tap="selectCourse(null)"
          >全部</view>
          <view
            v-for="c in courses"
            :key="c.id"
            class="chip"
            :class="{ active: selectedCourse === c.id }"
            @tap="selectCourse(c)"
          >{{ c.name }}</view>
        </view>
      </scroll-view>

      <view class="toolbar">
        <view class="count">
          {{ onlyUnmastered ? '未掌握' : '全部' }}错题 {{ total }} 道
        </view>
        <view class="tool-btn" @tap="toggleMasteredFilter">
          {{ onlyUnmastered ? '看全部' : '只看未掌握' }}
        </view>
        <view class="tool-btn primary" @tap="goWrongPractice">错题重练</view>
      </view>

      <view v-if="loading && !rows.length" class="loading">加载中…</view>

      <view v-if="!loading && !rows.length" class="empty">
        <view class="empty-title">{{ onlyUnmastered ? '太棒了，没有未掌握的错题' : '暂无错题记录' }}</view>
        <view class="empty-desc">练习和考试中答错的题目会自动收录到这里</view>
      </view>

      <view v-for="item in rows" :key="item.questionId" class="card">
        <view class="card-head" @tap="toggleExpand(item)">
          <view class="q-type">{{ TYPE_NAMES[item.question && item.question.type] || '题目' }}</view>
          <view class="card-stem">{{ item.question && item.question.stem }}</view>
          <view class="wrong-count">错 {{ item.wrongCount }} 次</view>
        </view>

        <!-- 展开详情：选项 + 掌握操作 -->
        <view v-if="expanded[item.questionId]" class="card-body">
          <view
            v-for="opt in (item.question && item.question.options) || []"
            :key="opt.key"
            class="opt-row"
          >
            <view>{{ opt.key }}. {{ opt.content }}</view>
            <image
              v-if="opt.image"
              :src="opt.image"
              mode="widthFix"
              class="opt-img"
              @tap="previewImages([opt.image])"
            />
          </view>
          <view class="card-actions">
            <view class="mini-btn primary" @tap="markMastered(item)">标记已掌握</view>
          </view>
        </view>
        <view v-if="item.mastered" class="mastered-tag">已掌握</view>
      </view>

      <view v-if="rows.length && rows.length >= total" class="end-line">— 已经到底啦 —</view>
    </template>
  </view>
</template>

<style scoped>
.page {
  padding: 24rpx 24rpx 60rpx;
}

.login-guide {
  margin-top: 120rpx;
  background: #ffffff;
  border-radius: 24rpx;
  padding: 80rpx 40rpx;
  text-align: center;
}

.lg-title {
  font-size: 32rpx;
  font-weight: 700;
  color: #26282c;
}

.lg-desc {
  margin-top: 16rpx;
  font-size: 26rpx;
  color: #7a8290;
}

.lg-btn {
  margin-top: 50rpx;
  background: #17b26a;
  color: #ffffff;
  font-size: 30rpx;
  font-weight: 600;
  border-radius: 999rpx;
  padding: 22rpx 0;
}

.chips-scroll {
  white-space: nowrap;
}

.chips {
  display: inline-flex;
  gap: 16rpx;
}

.chip {
  flex-shrink: 0;
  background: #ffffff;
  color: #3d4148;
  font-size: 24rpx;
  padding: 10rpx 26rpx;
  border-radius: 999rpx;
  max-width: 260rpx;
  overflow: hidden;
  text-overflow: ellipsis;
}

.chip.active {
  background: #2f6bff;
  color: #ffffff;
}

.toolbar {
  display: flex;
  align-items: center;
  margin-top: 24rpx;
}

.count {
  flex: 1;
  color: #7a8290;
  font-size: 24rpx;
}

.tool-btn {
  color: #2f6bff;
  font-size: 24rpx;
  margin-left: 24rpx;
}

.tool-btn.primary {
  background: #2f6bff;
  color: #ffffff;
  border-radius: 999rpx;
  padding: 8rpx 22rpx;
}

.loading,
.empty {
  text-align: center;
  color: #a0a6b0;
  padding: 80rpx 0;
}

.empty-title {
  font-size: 28rpx;
  color: #3d4148;
}

.empty-desc {
  margin-top: 10rpx;
  font-size: 24rpx;
}

.card {
  margin-top: 20rpx;
  background: #ffffff;
  border-radius: 16rpx;
  padding: 24rpx;
  position: relative;
}

.card-head {
  display: flex;
  align-items: center;
}

.q-type {
  flex-shrink: 0;
  color: #2f6bff;
  background: #e8efff;
  font-size: 20rpx;
  padding: 4rpx 14rpx;
  border-radius: 999rpx;
}

.card-stem {
  flex: 1;
  margin: 0 16rpx;
  font-size: 26rpx;
  color: #26282c;
  line-height: 1.5;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.wrong-count {
  flex-shrink: 0;
  color: #ff5b2e;
  font-size: 22rpx;
}

.card-body {
  margin-top: 20rpx;
  padding-top: 20rpx;
  border-top: 1rpx solid #f2f3f6;
}

.opt-row {
  font-size: 26rpx;
  color: #3d4148;
  padding: 8rpx 0;
  line-height: 1.6;
}

/* 选项图片（FR-C08） */
.opt-img {
  width: 320rpx;
  margin-top: 10rpx;
  border-radius: 10rpx;
}

.card-actions {
  margin-top: 20rpx;
  display: flex;
  justify-content: flex-end;
}

.mini-btn {
  font-size: 26rpx;
  border-radius: 999rpx;
  padding: 12rpx 32rpx;
}

.mini-btn.primary {
  background: #2f6bff;
  color: #ffffff;
}

.mastered-tag {
  position: absolute;
  top: 24rpx;
  right: 24rpx;
}

.end-line {
  text-align: center;
  color: #c3c8d1;
  font-size: 22rpx;
  padding: 30rpx 0;
}
</style>
