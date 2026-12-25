<script setup>
// 我的课程：已授权（ACTIVE）课程分页列表
import { ref } from 'vue'
import { onLoad, onPullDownRefresh, onReachBottom } from '@dcloudio/uni-app'
import CourseCard from '@/components/CourseCard.vue'
import { apiMyCourses } from '@/api/user'
import { isLoggedIn } from '@/store/user'

const PAGE_SIZE = 10

const courses = ref([])
const total = ref(0)
const pageNum = ref(1)
const loading = ref(false)

onLoad(() => {
  if (!isLoggedIn()) {
    uni.navigateTo({ url: '/pages/login/login' })
    return
  }
  reload()
})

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
    const page = await apiMyCourses({ pageNum: pageNum.value, pageSize: PAGE_SIZE })
    const rows = page.rows || []
    courses.value = pageNum.value === 1 ? rows : courses.value.concat(rows)
    total.value = page.total || 0
  } catch (e) {
    // 失败已在请求层 toast（未登录会自动引导登录）
  } finally {
    loading.value = false
  }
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
    <CourseCard v-for="c in courses" :key="c.id" :course="c" @select="goDetail" />
    <view v-if="!courses.length && !loading" class="empty">
      <view class="empty-title">还没有已开通的课程</view>
      <view class="empty-desc">去「兑换」页输入兑换码开通课程吧</view>
    </view>
    <view v-if="courses.length && courses.length >= total" class="end">— 已经到底了 —</view>
  </view>
</template>

<style scoped>
.page {
  padding: 24rpx;
}

.empty {
  text-align: center;
  padding: 160rpx 0;
}

.empty-title {
  font-size: 30rpx;
  color: #26282c;
}

.empty-desc {
  font-size: 26rpx;
  color: #7a8290;
  margin-top: 16rpx;
}

.end {
  text-align: center;
  color: #a0a6b0;
  font-size: 24rpx;
  padding: 20rpx 0 40rpx;
}
</style>
