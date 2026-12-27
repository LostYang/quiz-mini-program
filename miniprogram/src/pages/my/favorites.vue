<script setup>
// 我的收藏（FR-G06/G07）：题目收藏列表，按课程筛选，可生成收藏练习、可移除
import { computed, ref } from 'vue'
import { onShow, onPullDownRefresh } from '@dcloudio/uni-app'
import { apiFavoriteList, apiFavoriteToggle } from '@/api/quiz'
import { getToken } from '@/utils/auth'

const TYPE_NAMES = { JUDGE: '判断', SINGLE: '单选', MULTI: '多选' }
const DIFF_NAMES = { EASY: '简单', MEDIUM: '中等', HARD: '较难' }

// 全量收藏（一次拉取，量级小）；[{questionId,questionType,stem,difficulty,courseId,courseName,favoritedAt}]
const list = ref([])
// 课程筛选项 [{id,name}]，id 为 null 表示全部
const courseOptions = ref([])
const activeCourse = ref(null)
const loading = ref(true)
const busyId = ref(null)
const logged = ref(false)

onShow(() => {
  load()
})

onPullDownRefresh(() => {
  load().finally(() => uni.stopPullDownRefresh())
})

async function load() {
  logged.value = !!getToken()
  if (!logged.value) {
    loading.value = false
    return
  }
  loading.value = true
  try {
    // 一次拉全量（学员收藏量级小），前端聚合课程筛选项
    const page = await apiFavoriteList({ pageNum: 1, pageSize: 999 })
    list.value = page.rows || []
    const seen = new Map()
    list.value.forEach((f) => {
      if (f.courseId && !seen.has(f.courseId)) {
        seen.set(f.courseId, { id: f.courseId, name: f.courseName || '未命名课程' })
      }
    })
    courseOptions.value = [...seen.values()]
    // 切换课程后若筛选失效则回到全部
    if (activeCourse.value && !seen.has(activeCourse.value)) {
      activeCourse.value = null
    }
  } catch (e) {
    // 失败已在请求层 toast
  } finally {
    loading.value = false
  }
}

// 当前筛选下的列表（课程筛选为 FR-G07）
const filtered = computed(() => {
  if (!activeCourse.value) return list.value
  return list.value.filter((f) => f.courseId === activeCourse.value)
})

function setFilter(course) {
  activeCourse.value = course ? course.id : null
}

function goLogin() {
  uni.navigateTo({ url: '/pages/login/login' })
}

// 生成收藏练习（FAVORITE 模式，须指定课程）
function goPractice() {
  if (!activeCourse.value) {
    uni.showToast({ title: '请先选择课程筛选', icon: 'none' })
    return
  }
  uni.navigateTo({
    url: `/pages/quiz/practice?courseId=${activeCourse.value}&mode=FAVORITE`
  })
}

// 移除收藏（toggle 语义：已收藏 -> 取消）
async function removeFavorite(f) {
  if (busyId.value) return
  busyId.value = f.questionId
  try {
    await apiFavoriteToggle(f.questionId)
    list.value = list.value.filter((x) => x.questionId !== f.questionId)
    uni.showToast({ title: '已移除收藏', icon: 'none' })
  } catch (e) {
    // 失败已在请求层 toast
  } finally {
    busyId.value = null
  }
}

function formatDate(t) {
  if (!t) return ''
  const d = new Date(String(t).replace(/-/g, '/'))
  const pad = (n) => (n < 10 ? '0' + n : '' + n)
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}`
}
</script>

<template>
  <view class="page">
    <!-- 未登录 -->
    <view v-if="!logged" class="empty">
      <view class="empty-text">登录后可查看收藏的题目</view>
      <button class="login-btn" @tap="goLogin">去登录</button>
    </view>

    <template v-else>
      <!-- 课程筛选（FR-G07） -->
      <scroll-view v-if="courseOptions.length" class="chips" scroll-x>
        <view
          class="chip"
          :class="{ active: !activeCourse }"
          @tap="setFilter(null)"
        >全部</view>
        <view
          v-for="c in courseOptions"
          :key="c.id"
          class="chip"
          :class="{ active: activeCourse === c.id }"
          @tap="setFilter(c)"
        >{{ c.name }}</view>
      </scroll-view>

      <!-- 收藏列表 -->
      <template v-if="filtered.length">
        <view class="count">共 {{ filtered.length }} 道收藏题</view>
        <view v-for="f in filtered" :key="f.questionId" class="item">
          <view class="item-head">
            <view class="tag">{{ TYPE_NAMES[f.questionType] || '题目' }}</view>
            <view v-if="f.difficulty" class="diff">{{ DIFF_NAMES[f.difficulty] }}</view>
            <view class="fav-icon">★</view>
          </view>
          <view class="stem">{{ f.stem }}</view>
          <view class="item-foot">
            <view class="meta">
              <view class="course">{{ f.courseName }}</view>
              <view class="time">收藏于 {{ formatDate(f.favoritedAt) }}</view>
            </view>
            <view
              class="remove"
              :class="{ busy: busyId === f.questionId }"
              @tap="removeFavorite(f)"
            >移除</view>
          </view>
        </view>
        <!-- 生成收藏练习 -->
        <button class="practice-btn" @tap="goPractice">练习收藏题</button>
      </template>

      <!-- 空态 -->
      <view v-else-if="!loading" class="empty">
        <view class="empty-text">{{ activeCourse ? '该课程暂无收藏题' : '暂无收藏题目' }}</view>
        <view class="empty-tip">练习时点击题目右上角星标即可收藏</view>
      </view>
    </template>
  </view>
</template>

<style scoped>
.page {
  padding: 24rpx 24rpx 40rpx;
}

.chips {
  white-space: nowrap;
}

.chip {
  display: inline-block;
  padding: 10rpx 28rpx;
  margin-right: 16rpx;
  background: #ffffff;
  border-radius: 999rpx;
  font-size: 26rpx;
  color: #5a6070;
}

.chip.active {
  background: #2f6bff;
  color: #ffffff;
}

.count {
  margin-top: 24rpx;
  font-size: 24rpx;
  color: #a0a6b0;
}

.item {
  margin-top: 20rpx;
  background: #ffffff;
  border-radius: 16rpx;
  padding: 24rpx;
}

.item-head {
  display: flex;
  align-items: center;
}

.tag {
  color: #2f6bff;
  background: #e8efff;
  font-size: 22rpx;
  padding: 4rpx 14rpx;
  border-radius: 6rpx;
}

.diff {
  margin-left: 12rpx;
  font-size: 22rpx;
  color: #a0a6b0;
}

.fav-icon {
  margin-left: auto;
  color: #f7b500;
  font-size: 30rpx;
}

.stem {
  margin-top: 16rpx;
  font-size: 28rpx;
  color: #26282c;
  line-height: 1.5;
  display: -webkit-box;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
  overflow: hidden;
}

.item-foot {
  margin-top: 18rpx;
  padding-top: 18rpx;
  border-top: 1rpx solid #f0f1f4;
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
}

.course {
  font-size: 24rpx;
  color: #5a6070;
}

.time {
  margin-top: 6rpx;
  font-size: 22rpx;
  color: #a0a6b0;
}

.remove {
  font-size: 24rpx;
  color: #7a8290;
  padding: 8rpx 20rpx;
  border: 1rpx solid #e3e6eb;
  border-radius: 999rpx;
}

.remove.busy {
  opacity: 0.5;
}

.practice-btn {
  margin-top: 30rpx;
  background: #2f6bff;
  color: #ffffff;
  font-size: 30rpx;
  border-radius: 999rpx;
}

.empty {
  padding: 120rpx 0;
  text-align: center;
}

.empty-text {
  font-size: 28rpx;
  color: #5a6070;
}

.empty-tip {
  margin-top: 14rpx;
  font-size: 24rpx;
  color: #a0a6b0;
}

.login-btn {
  margin-top: 30rpx;
  width: 40%;
  background: #2f6bff;
  color: #ffffff;
  font-size: 28rpx;
  border-radius: 999rpx;
}
</style>
