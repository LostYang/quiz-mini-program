<script setup>
// 首页：Banner 轮播 + 公告栏 + 搜索入口 + 每日一练 + 培训项目/工种导航 + 精选课程
import { ref } from 'vue'
import { onLoad, onShow } from '@dcloudio/uni-app'
import CourseCard from '@/components/CourseCard.vue'
import { apiWorkTypes, apiCourseList } from '@/api/course'
import { apiBanners, apiAnnouncements, apiDailyChallenges } from '@/api/operation'
import { courseFilter } from '@/store/courseFilter'
import { getToken } from '@/utils/auth'

const keyword = ref('')
// 工种按培训项目分组 [{name, items}]
const groups = ref([])
// 精选课程（首屏前 6 条）
const courses = ref([])
const loading = ref(true)
// 首页运营内容（免登录）
const banners = ref([])
const announcements = ref([])
// 当日每日一练 [{courseId, courseName, questionCount}]
const dailies = ref([])

onLoad(() => {
  loadCatalog()
})

// onShow 刷新课程列表：首次进入与登录/兑换后返回都会触发（authorized 依赖学员身份）
onShow(() => {
  loadCourses()
  // 运营内容随后台配置与日期变化，随 onShow 刷新
  loadOperation()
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

// 三个运营接口互不依赖，分别落地，单个失败不影响其余模块
function loadOperation() {
  apiBanners()
    .then((b) => (banners.value = b || []))
    .catch(() => {})
  apiAnnouncements()
    .then((a) => (announcements.value = a || []))
    .catch(() => {})
  apiDailyChallenges()
    .then((d) => (dailies.value = d || []))
    .catch(() => {})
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

// Banner 跳转：COURSE 课程详情 / ANNOUNCEMENT 公告详情 / NONE 仅展示
function goBanner(b) {
  if (b.linkType === 'COURSE' && b.linkValue) {
    uni.navigateTo({ url: '/pages/course/detail?id=' + b.linkValue })
  } else if (b.linkType === 'ANNOUNCEMENT' && b.linkValue) {
    uni.navigateTo({ url: '/pages/notice/detail?id=' + b.linkValue })
  }
}

function goNotice(a) {
  uni.navigateTo({ url: '/pages/notice/detail?id=' + a.id })
}

// 每日一练：做题需登录，未登录先引导（登录成功 navigateBack 返回后再点一次）
function goDaily(d) {
  if (!getToken()) {
    uni.navigateTo({ url: '/pages/login/login' })
    return
  }
  uni.navigateTo({
    url: `/pages/quiz/practice?courseId=${d.courseId}&mode=DAILY&title=每日一练`
  })
}
</script>

<template>
  <view class="page">
    <!-- Banner 轮播 -->
    <swiper
      v-if="banners.length"
      class="banner"
      indicator-dots
      indicator-color="rgba(255,255,255,0.4)"
      indicator-active-color="#ffffff"
      autoplay
      circular
      :interval="4000"
    >
      <swiper-item v-for="b in banners" :key="b.id" @tap="goBanner(b)">
        <image class="banner-img" :src="b.image" mode="aspectFill" />
      </swiper-item>
    </swiper>

    <!-- 公告栏（标题纵向轮播，点击查看详情） -->
    <view v-if="announcements.length" class="notice">
      <view class="notice-icon">📢</view>
      <swiper class="notice-swiper" vertical autoplay circular :interval="3000">
        <swiper-item v-for="a in announcements" :key="a.id" @tap="goNotice(a)">
          <view class="notice-text">{{ a.title }}</view>
        </swiper-item>
      </swiper>
    </view>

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

    <!-- 每日一练 -->
    <view v-if="dailies.length" class="section">
      <view class="section-title">每日一练</view>
      <view class="daily">
        <view v-for="d in dailies" :key="d.id" class="daily-item" @tap="goDaily(d)">
          <view class="daily-info">
            <view class="daily-name">{{ d.courseName }}</view>
            <view class="daily-meta">今日 {{ d.questionCount || 0 }} 题</view>
          </view>
          <view class="daily-go">去练习 ›</view>
        </view>
      </view>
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

.banner {
  height: 300rpx;
  border-radius: 16rpx;
  overflow: hidden;
}

.banner-img {
  width: 100%;
  height: 100%;
}

.notice {
  display: flex;
  align-items: center;
  background: #ffffff;
  border-radius: 999rpx;
  padding: 8rpx 24rpx;
  margin-top: 20rpx;
}

.notice-icon {
  font-size: 26rpx;
  margin-right: 12rpx;
}

.notice-swiper {
  flex: 1;
  height: 44rpx;
}

.notice-text {
  font-size: 26rpx;
  color: #5a6070;
  line-height: 44rpx;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.daily {
  background: #ffffff;
  border-radius: 12rpx;
}

.daily-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 22rpx 24rpx;
  border-bottom: 1rpx solid #f0f1f4;
}

.daily-item:last-child {
  border-bottom: none;
}

.daily-name {
  font-size: 28rpx;
  font-weight: 600;
  color: #26282c;
}

.daily-meta {
  font-size: 24rpx;
  color: #a0a6b0;
  margin-top: 6rpx;
}

.daily-go {
  color: #2f6bff;
  font-size: 26rpx;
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
