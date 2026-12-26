<script setup>
// 首页：搜索入口 + 培训项目/工种导航 + 精选课程
import { ref } from 'vue'
import { onLoad, onShow } from '@dcloudio/uni-app'
import CourseCard from '@/components/CourseCard.vue'
import { apiWorkTypes, apiCourseList } from '@/api/course'
import { courseFilter } from '@/store/courseFilter'

const keyword = ref('')
// 工种按培训项目分组 [{name, items}]
const groups = ref([])
// 精选课程（首屏前 6 条）
const courses = ref([])
const loading = ref(true)

onLoad(() => {
  loadCatalog()
})

// onShow 刷新课程列表：首次进入与登录/兑换后返回都会触发（authorized 依赖学员身份）
onShow(() => {
  loadCourses()
})

async function loadCatalog() {
  try {
    const list = await apiWorkTypes()
    const map = new Map()
    ;(list || []).forEach((wt) => {
      const key = wt.projectName || '其他项目'
      if (!map.has(key)) map.set(key, [])
      map.get(key).push(wt)
    })
    groups.value = [...map.entries()].map(([name, items]) => ({ name, items }))
  } catch (e) {
    // 失败已在请求层 toast
  }
}

async function loadCourses() {
  loading.value = true
  try {
    const page = await apiCourseList({ pageNum: 1, pageSize: 6 })
    courses.value = page.rows || []
  } catch (e) {
    // 失败已在请求层 toast
  } finally {
    loading.value = false
  }
}

function goSearch() {
  // 课程页是 Tab 页无法 URL 传参，经 store 中转
  const kw = keyword.value.trim()
  courseFilter.value = kw ? { keyword: kw } : null
  uni.switchTab({ url: '/pages/course/list' })
}

function goWorkType(wt) {
  courseFilter.value = { workTypeId: wt.id, name: wt.name }
  uni.switchTab({ url: '/pages/course/list' })
}

function goDetail(course) {
  uni.navigateTo({ url: '/pages/course/detail?id=' + course.id })
}

function goAll() {
  courseFilter.value = null
  uni.switchTab({ url: '/pages/course/list' })
}
</script>

<template>
  <view class="page">
    <!-- 搜索入口 -->
    <view class="search">
      <view class="search-icon" @tap="goSearch">⌕</view>
      <input
        v-model="keyword"
        class="search-input"
        placeholder="搜索课程名称"
        confirm-type="search"
        @confirm="goSearch"
      />
      <view class="search-btn" @tap="goSearch">搜索</view>
    </view>

    <!-- 工种导航（按培训项目分组） -->
    <view v-for="group in groups" :key="group.name" class="section">
      <view class="section-title">{{ group.name }}</view>
      <view class="grid">
        <view v-for="wt in group.items" :key="wt.id" class="grid-item" @tap="goWorkType(wt)">
          {{ wt.name }}
        </view>
      </view>
    </view>
    <view v-if="!groups.length && !loading" class="empty">暂无上架工种目录</view>

    <!-- 精选课程 -->
    <view class="section">
      <view class="section-head">
        <view class="section-title">精选课程</view>
        <view class="more" @tap="goAll">全部 ›</view>
      </view>
      <CourseCard v-for="c in courses" :key="c.id" :course="c" @select="goDetail" />
      <view v-if="!courses.length && !loading" class="empty">暂无上架课程</view>
    </view>
  </view>
</template>

<style scoped>
.page {
  padding: 20rpx 24rpx 40rpx;
}

.search {
  display: flex;
  align-items: center;
  background: #ffffff;
  border-radius: 999rpx;
  padding: 14rpx 24rpx;
}

.search-icon {
  color: #7a8290;
  font-size: 34rpx;
  margin-right: 16rpx;
}

.search-input {
  flex: 1;
  font-size: 28rpx;
}

.search-btn {
  color: #2f6bff;
  font-size: 28rpx;
  margin-left: 16rpx;
}

.section {
  margin-top: 30rpx;
}

.section-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.section-title {
  font-size: 32rpx;
  font-weight: 700;
  color: #26282c;
  margin-bottom: 20rpx;
}

.more {
  font-size: 26rpx;
  color: #7a8290;
}

.grid {
  display: flex;
  flex-wrap: wrap;
}

.grid-item {
  width: calc((100% - 30rpx) / 3);
  margin-right: 15rpx;
  margin-bottom: 15rpx;
  background: #ffffff;
  border-radius: 12rpx;
  text-align: center;
  padding: 22rpx 10rpx;
  font-size: 26rpx;
  color: #26282c;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  box-sizing: border-box;
}

.grid-item:nth-child(3n) {
  margin-right: 0;
}

.empty {
  text-align: center;
  color: #a0a6b0;
  font-size: 26rpx;
  padding: 60rpx 0;
}
</style>
