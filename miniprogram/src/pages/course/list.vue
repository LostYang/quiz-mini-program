<script setup>
// 课程列表：工种筛选 + 关键词搜索 + 分页加载
import { ref } from 'vue'
import { onLoad, onShow, onPullDownRefresh, onReachBottom } from '@dcloudio/uni-app'
import CourseCard from '@/components/CourseCard.vue'
import { apiWorkTypes, apiCourseList } from '@/api/course'
import { courseFilter } from '@/store/courseFilter'

const PAGE_SIZE = 10

const keyword = ref('')
const workTypes = ref([])
// 当前选中工种 id（null = 全部）
const selectedId = ref(null)
const courses = ref([])
const total = ref(0)
const pageNum = ref(1)
const loading = ref(false)

onLoad(() => {
  loadWorkTypes()
})

// Tab 页无法 URL 传参：首页搜索/工种导航先写 store 再 switchTab 过来，此处消费后清空；
// 非首次 onShow（从详情/登录页返回）刷新列表（authorized 依赖登录态）
onShow(() => {
  const filter = courseFilter.value
  if (filter) {
    courseFilter.value = null
    selectedId.value = filter.workTypeId != null ? filter.workTypeId : null
    keyword.value = filter.keyword || ''
    if (filter.name) {
      uni.setNavigationBarTitle({ title: filter.name })
    } else {
      uni.setNavigationBarTitle({ title: '课程' })
    }
  }
  reload()
})

async function loadWorkTypes() {
  try {
    workTypes.value = (await apiWorkTypes()) || []
  } catch (e) {
    // 失败已在请求层 toast
  }
}

async function reload() {
  pageNum.value = 1
  courses.value = []
  total.value = 0
  await load()
}

async function load() {
  if (loading.value) return
  loading.value = true
  try {
    const params = {
      pageNum: pageNum.value,
      pageSize: PAGE_SIZE,
      keyword: keyword.value.trim() || undefined
    }
    if (selectedId.value != null) {
      params.workTypeId = selectedId.value
    }
    const page = await apiCourseList(params)
    const rows = page.rows || []
    courses.value = pageNum.value === 1 ? rows : courses.value.concat(rows)
    total.value = page.total || 0
  } catch (e) {
    // 失败已在请求层 toast
  } finally {
    loading.value = false
  }
}

function selectWorkType(wt) {
  selectedId.value = wt ? wt.id : null
  reload()
}

function onSearch() {
  reload()
}

onPullDownRefresh(() => {
  reload().finally(() => uni.stopPullDownRefresh())
})

onReachBottom(() => {
  if (courses.value.length < total.value) {
    pageNum.value += 1
    load()
  }
})

function goDetail(course) {
  uni.navigateTo({ url: '/pages/course/detail?id=' + course.id })
}
</script>

<template>
  <view class="page">
    <!-- 搜索 -->
    <view class="search">
      <input
        v-model="keyword"
        class="search-input"
        placeholder="搜索课程名称"
        confirm-type="search"
        @confirm="onSearch"
      />
      <view class="search-btn" @tap="onSearch">搜索</view>
    </view>

    <!-- 工种筛选 -->
    <scroll-view class="chips" scroll-x :show-scrollbar="false">
      <view
        class="chip"
        :class="{ active: selectedId == null }"
        @tap="selectWorkType(null)"
      >全部</view>
      <view
        v-for="wt in workTypes"
        :key="wt.id"
        class="chip"
        :class="{ active: selectedId === wt.id }"
        @tap="selectWorkType(wt)"
      >{{ wt.name }}</view>
    </scroll-view>

    <!-- 课程列表 -->
    <CourseCard v-for="c in courses" :key="c.id" :course="c" @select="goDetail" />
    <view v-if="!courses.length && !loading" class="empty">暂无符合条件的课程</view>
    <view v-if="courses.length && courses.length >= total" class="end">— 已经到底了 —</view>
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
  padding: 12rpx 24rpx;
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

.chips {
  white-space: nowrap;
  margin: 20rpx 0;
}

.chip {
  display: inline-block;
  background: #ffffff;
  color: #3d4148;
  font-size: 26rpx;
  border-radius: 999rpx;
  padding: 10rpx 28rpx;
  margin-right: 16rpx;
}

.chip.active {
  background: #2f6bff;
  color: #ffffff;
}

.empty {
  text-align: center;
  color: #a0a6b0;
  font-size: 26rpx;
  padding: 120rpx 0;
}

.end {
  text-align: center;
  color: #a0a6b0;
  font-size: 24rpx;
  padding: 20rpx 0 40rpx;
}
</style>
