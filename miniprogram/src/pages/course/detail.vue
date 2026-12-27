<script setup>
// 课程学习页：三 Tab（视频/题库/考试）——视频=章节目录、题库=练习入口、考试=蓝图开考
import { computed, ref } from 'vue'
import { onLoad, onShow, onShareAppMessage, onShareTimeline } from '@dcloudio/uni-app'
import { apiCourseDetail, apiCourseChapters } from '@/api/course'
import { apiCreateOrder, apiPayOrder, apiPayParams, apiConfirmPay } from '@/api/order'
import {
  apiPracticeChapters,
  apiPracticeLast,
  apiExamBlueprints
} from '@/api/quiz'
import { isLoggedIn } from '@/store/user'
import { fenToYuan, formatDuration } from '@/utils/format'

const courseId = ref(null)
const course = ref(null)
const chapters = ref([])
const loading = ref(true)
const logged = ref(false)

// 学习页 Tab：video 视频 / bank 题库 / exam 考试（懒加载）
const activeTab = ref('video')
const bankLoaded = ref(false)
const examLoaded = ref(false)

// 购买协议/课程协议/售后规则详情（后台可配置）
function goAgreement(type) {
  uni.navigateTo({ url: `/pages/agreement/detail?type=${type}` })
}

// 题库 Tab 数据
const lastSession = ref(null)
const bankChapters = ref([])
// 考试 Tab 数据
const blueprints = ref([])

onLoad((query) => {
  courseId.value = query.id
  loadAll()
})

// 转发/朋友圈分享（FR-K01）：分享课程卡片（名称+封面），落地详情页仅公开信息，无利益诱导
onShareAppMessage(() => ({
  title: course.value ? course.value.name : '精选课程',
  path: '/pages/course/detail?id=' + courseId.value,
  imageUrl: course.value ? course.value.cover : ''
}))

onShareTimeline(() => ({
  title: course.value ? course.value.name : '精选课程',
  query: 'id=' + courseId.value
}))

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
    // 已登录则刷新做题 Tab 数据（授权状态可能变化）
    if (logged.value) {
      bankLoaded.value = false
      examLoaded.value = false
      if (activeTab.value !== 'video') switchTab(activeTab.value)
    }
  } catch (e) {
    // 失败已在请求层 toast（课程不存在/已下架等）
  } finally {
    loading.value = false
  }
}

function switchTab(t) {
  activeTab.value = t
  if (t === 'bank' && !bankLoaded.value && logged.value) {
    bankLoaded.value = true
    loadBank()
  }
  if (t === 'exam' && !examLoaded.value && logged.value) {
    examLoaded.value = true
    loadExams()
  }
}

async function loadBank() {
  try {
    const [last, chs] = await Promise.all([
      apiPracticeLast(courseId.value),
      apiPracticeChapters(courseId.value)
    ])
    lastSession.value = last
    bankChapters.value = chs || []
  } catch (e) {
    lastSession.value = null
    bankChapters.value = []
  }
}

async function loadExams() {
  try {
    blueprints.value = (await apiExamBlueprints(courseId.value)) || []
  } catch (e) {
    blueprints.value = []
  }
}

const authorized = computed(() => !!(course.value && course.value.authorized))

// 有学习进度（视频断点或进行中的练习）时按钮切换为「继续学习」（FR-D09）
const hasProgress = computed(
  () =>
    chapters.value.some((ch) =>
      (ch.videos || []).some((v) => v.completed !== 1 && (v.lastPositionSeconds || 0) > 0)
    ) || !!lastSession.value
)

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

// 题库总题数（章节统计兜底）
const questionTotal = computed(() =>
  bankChapters.value.reduce((sum, ch) => sum + (ch.questionCount || 0), 0)
)

function tapVideo(video, chapter) {
  // 顺序解锁（FR-V11）：被锁章节拦截引导（locked 仅对已授权+顺序模式课程下发）
  if (chapter && chapter.locked) {
    uni.showToast({ title: '请先完成前面章节的任务点以解锁本章', icon: 'none' })
    return
  }
  if (video.playable) {
    // 播放地址不在目录下发：播放页自行调 play-auth 获取签名 URL（FR-V15）
    uni.navigateTo({
      url: `/pages/course/video?id=${video.id}&courseId=${courseId.value}`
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

// 开始学习：跳到第一个可播放课时（优先上次未看完的；被锁章节跳过）
function startStudy() {
  const unlocked = chapters.value.filter((ch) => !ch.locked)
  const all = unlocked.flatMap((ch) => (ch.videos || []).map((v) => ({ v, ch }))).filter(({ v }) => v.playable)
  const target = all.find(({ v }) => v.completed !== 1 && (v.lastPositionSeconds || 0) > 0) || all[0]
  if (target) {
    tapVideo(target.v, target.ch)
    return
  }
  uni.showToast({ title: '暂无可播放课时', icon: 'none' })
}

// 课时观看百分比（FR-V08）：按有效观看时长 / 总时长
function watchPercent(v) {
  if (!v.duration) return 0
  return Math.min(100, Math.round(((v.watchedSeconds || 0) / v.duration) * 100))
}

// ---- 章节任务点进度（FR-V10） ----

const TASK_NAMES = { VIDEO: '视频', PRACTICE: '练习', EXAM: '考试' }

// 任务点进度摘要：如「视频 2/5 · 练习 12/30」
function taskSummary(ch) {
  const tasks = ch.tasks || []
  if (!tasks.length) return ''
  return tasks.map((t) => `${TASK_NAMES[t.type] || t.type} ${(t.currentValue || 0)}/${t.targetValue || 0}`).join(' · ')
}

// ---- 做题入口 ----

// 继续上次练习（断点续答）
function continuePractice() {
  uni.navigateTo({
    url: `/pages/quiz/practice?sessionId=${lastSession.value.id}&courseId=${courseId.value}&title=继续练习`
  })
}

// 开始练习（mode：SEQUENCE 顺序 / RANDOM 随机）
function goPractice(mode, chapter) {
  uni.navigateTo({
    url:
      `/pages/quiz/practice?courseId=${courseId.value}&mode=${mode}` +
      (chapter ? `&chapterId=${chapter.id}&title=${encodeURIComponent('章节·' + chapter.name)}` : '')
  })
}

// 开始考试
function goExam(bp) {
  uni.navigateTo({
    url: `/pages/quiz/exam?blueprintId=${bp.id}&courseId=${courseId.value}&title=${encodeURIComponent(bp.name || '模拟考试')}`
  })
}

function ensureLogin(then) {
  if (!logged.value) {
    uni.showToast({ title: '请先登录', icon: 'none' })
    setTimeout(() => uni.navigateTo({ url: '/pages/login/login' }), 500)
    return
  }
  then && then()
}

// 未开通：引导兑换（兑换页为普通页，navigateTo）
function goRedeem() {
  if (!logged.value) {
    uni.navigateTo({ url: '/pages/login/login' })
    return
  }
  uni.navigateTo({ url: '/pages/redeem/redeem' })
}

// ---- 在线购买（FR-I04~I07：微信小程序走虚拟支付，H5/联调走 mock） ----

// 确认订单弹层（FR-I05/I19：现价/原价、长期有效、不支持退款显著提示、协议勾选）
const showPay = ref(false)
const agree = ref(false)
const paying = ref(false)

const needBuy = computed(
  () => logged.value && !authorized.value && course.value && course.value.chargeType === 'PAID'
)

function openPay() {
  if (!logged.value) {
    uni.navigateTo({ url: '/pages/login/login' })
    return
  }
  agree.value = false
  showPay.value = true
}

function closePay() {
  if (paying.value) return
  showPay.value = false
}

async function confirmPay() {
  if (!agree.value) {
    uni.showToast({ title: '请先勾选同意购买协议', icon: 'none' })
    return
  }
  if (paying.value) return
  paying.value = true
  try {
    // 下单（同课程有待支付订单则复用，服务端保证继续支付）
    const order = await apiCreateOrder(courseId.value)
    if (order.reused) {
      uni.showToast({ title: '已为你找回待支付订单', icon: 'none' })
    }
    // 支付成功统一收敛到此处：关弹层 + 刷新授权状态
    const paid = await payOrder(order)
    if (paid && paid.status === 'PAID') {
      showPay.value = false
      uni.showToast({ title: '开通成功', icon: 'success' })
      await loadAll()
    } else if (paid) {
      // 微信侧尚未支付完成（确认接口按未支付返回订单当前状态），留在弹层可重试
      uni.showToast({ title: '支付结果确认中，请稍后在订单列表查看', icon: 'none' })
    }
  } catch (e) {
    // 失败已在请求层/支付层 toast（已拥有/订单失效/支付取消/登录态过期等）
  } finally {
    paying.value = false
  }
}

/**
 * 支付订单：按端与后端模式分流
 * - H5（仅联调）：无 wx.requestVirtualPayment，走 mock 支付
 * - 微信小程序：取服务端支付参数；后端 mock 模式仍走 mock 支付，
 *   生产模式调 wx.requestVirtualPayment 后由确认接口查单驱动订单 PAID
 * @returns {Promise<Object|null>} AppOrderVo；用户取消返回 null
 */
async function payOrder(order) {
  // #ifdef MP-WEIXIN
  const params = await apiPayParams(order.id)
  if (!params.mock) {
    return await requestVirtualPayment(params, order)
  }
  // #endif
  return await apiPayOrder(order.id)
}

// #ifdef MP-WEIXIN
/**
 * 拉起微信虚拟支付（道具直购）并确认支付结果
 * @param {Object} params AppPayParamsVo（服务端已算好签名）
 * @param {Object} order AppOrderVo
 * @returns {Promise<Object|null>} 支付成功/已确认返回 AppOrderVo；用户取消返回 null
 */
function requestVirtualPayment(params, order) {
  return new Promise((resolve) => {
    if (typeof wx.requestVirtualPayment !== 'function') {
      // 基础库 2.19.2 以下不支持虚拟支付，引导升级微信客户端
      uni.showToast({ title: '当前微信版本过低，请升级后购买', icon: 'none' })
      resolve(null)
      return
    }
    wx.requestVirtualPayment({
      mode: params.mode,
      signData: params.signData,
      paySig: params.paySig,
      signature: params.signature,
      success: async () => {
        try {
          // 支付成功后主动查单确认（服务端校验金额置 PAID 并授权；推送回调为并行路径）
          resolve(await apiConfirmPay(order.id))
        } catch (e) {
          // 查单确认失败（网络等）：推送/补偿任务仍会完成授权，提示即可
          uni.showToast({ title: '支付成功，授权开通确认中', icon: 'none' })
          resolve(null)
        }
      },
      fail: (err) => {
        handleVirtualPayError(err)
        resolve(null)
      }
    })
  })
}

/**
 * 虚拟支付错误分流（错误码见 wx.requestVirtualPayment 官方文档）
 */
function handleVirtualPayError(err) {
  const code = err && err.errCode
  if (code === -2) {
    return // 用户取消：静默，留在弹层可重新支付
  }
  if (code === -15007) {
    // session_key 过期：重新登录后可重试（下次点支付会重取支付参数）
    uni.showToast({ title: '登录态已过期，请退出重新进入小程序', icon: 'none' })
    return
  }
  uni.showToast({ title: (err && err.errMsg) || '支付失败，请稍后重试', icon: 'none' })
}
// #endif

const MODE_DESC = {
  SEQUENCE: '按顺序逐题练习，即时判分',
  RANDOM: '随机抽题，即时判分'
}

const TYPE_NAMES = { JUDGE: '判断', SINGLE: '单选', MULTI: '多选' }

// 规则标签：判断×4 题、每题 10 分
function ruleLabel(r) {
  return `${TYPE_NAMES[r.type] || r.type}×${r.questionCount}题 · ${r.scorePerQuestion}分/题`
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
          <button class="share-btn" open-type="share">⇗ 分享课程</button>
          <view v-if="trialText" class="trial-line">{{ trialText }}</view>
          <view v-if="course.learnMode === 'SEQUENTIAL'" class="bank-line">🔐 章节顺序解锁：完成本章任务点后开启下一章</view>
          <view v-if="course.bankCount" class="bank-line">配套题库 {{ course.bankCount }} 套</view>
        </view>
      </view>

      <!-- 学习页 Tab -->
      <view class="tabs">
        <view class="tab" :class="{ active: activeTab === 'video' }" @tap="switchTab('video')">视频</view>
        <view class="tab" :class="{ active: activeTab === 'bank' }" @tap="switchTab('bank')">题库</view>
        <view class="tab" :class="{ active: activeTab === 'exam' }" @tap="switchTab('exam')">考试</view>
      </view>

      <!-- 视频 Tab：章节目录 -->
      <view v-if="activeTab === 'video'">
        <view v-if="course.summary" class="block">
          <view class="block-title">课程简介</view>
          <rich-text class="summary" :nodes="course.summary" />
        </view>

        <view class="block">
          <view class="block-title">章节目录</view>
          <view v-for="(ch, ci) in chapters" :key="ch.id" class="chapter">
            <view class="chapter-name" :class="{ locked: ch.locked }">
              <view class="chapter-label">{{ ci + 1 }}. {{ ch.name }}</view>
              <view v-if="ch.locked" class="chapter-state lock">🔒 待解锁</view>
              <view v-else-if="ch.finished && (ch.tasks || []).length" class="chapter-state done">✓ 已完成</view>
            </view>
            <view v-if="!ch.locked && taskSummary(ch)" class="chapter-tasks">{{ taskSummary(ch) }}</view>
            <view
              v-for="(v, vi) in ch.videos || []"
              :key="v.id"
              class="video-row"
              :class="{ 'row-locked': ch.locked }"
              @tap="tapVideo(v, ch)"
            >
              <view class="video-index">{{ ci + 1 }}-{{ vi + 1 }}</view>
              <view class="video-title">{{ v.title }}</view>
              <view v-if="v.freeTrial === 1 && !authorized" class="video-tag">试看</view>
              <view v-if="v.completed === 1" class="video-done">✓ 已看完</view>
              <view v-else-if="(v.watchedSeconds || 0) > 0" class="video-progress">{{ watchPercent(v) }}%</view>
              <view class="video-duration">{{ Math.max(1, Math.round((v.duration || 0) / 60)) }}分钟</view>
              <view class="video-state" :class="{ lock: !v.playable || ch.locked }">
                {{ v.playable && !ch.locked ? '▶' : '🔒' }}
              </view>
            </view>
          </view>
          <view v-if="!chapters.length" class="empty">课程章节整理中</view>
        </view>
      </view>

      <!-- 题库 Tab：继续练习 + 练习模式 + 章节练习 -->
      <view v-if="activeTab === 'bank'">
        <view v-if="!logged" class="block login-tip" @tap="goRedeem">
          <view class="tip-title">登录后开始刷题</view>
          <view class="tip-desc">练习即时判分，答错自动收录错题本</view>
        </view>

        <template v-else>
          <!-- 继续上次练习 -->
          <view v-if="lastSession" class="block resume" @tap="continuePractice">
            <view class="resume-info">
              <view class="resume-title">继续上次练习</view>
              <view class="resume-desc">
                已答 {{ lastSession.answeredCount }}/{{ lastSession.total }} 题，接着练
              </view>
            </view>
            <view class="resume-go">继续 ›</view>
          </view>

          <!-- 练习模式 -->
          <view class="block">
            <view class="block-title">练习刷题</view>
            <view class="mode-card" @tap="goPractice('SEQUENCE')">
              <view class="mode-icon">📋</view>
              <view class="mode-info">
                <view class="mode-name">顺序练习</view>
                <view class="mode-desc">{{ MODE_DESC.SEQUENCE }}</view>
              </view>
              <view class="mode-count" v-if="questionTotal">{{ questionTotal }} 题</view>
              <view class="mode-go">›</view>
            </view>
            <view class="mode-card" @tap="goPractice('RANDOM')">
              <view class="mode-icon">🎲</view>
              <view class="mode-info">
                <view class="mode-name">随机练习</view>
                <view class="mode-desc">{{ MODE_DESC.RANDOM }}</view>
              </view>
              <view class="mode-go">›</view>
            </view>
          </view>

          <!-- 章节练习 -->
          <view class="block">
            <view class="block-title">章节练习</view>
            <view
              v-for="ch in bankChapters"
              :key="ch.id"
              class="chapter-row"
              @tap="goPractice('CHAPTER', ch)"
            >
              <view class="chapter-row-name">{{ ch.name }}</view>
              <view class="chapter-row-count">{{ ch.questionCount }} 题 ›</view>
            </view>
            <view v-if="!bankChapters.length" class="empty">题库整理中</view>
          </view>
        </template>
      </view>

      <!-- 考试 Tab：蓝图列表 -->
      <view v-if="activeTab === 'exam'">
        <view v-if="!logged" class="block login-tip" @tap="goRedeem">
          <view class="tip-title">登录后参加考试</view>
          <view class="tip-desc">随机组卷限时作答，交卷即刻出分</view>
        </view>

        <template v-else>
          <view v-for="bp in blueprints" :key="bp.id" class="block exam-card">
            <view class="exam-name">{{ bp.name }}</view>
            <view class="exam-meta">
              <view class="exam-cell">⏱ {{ bp.durationMinutes }} 分钟</view>
              <view class="exam-cell">满分 {{ bp.totalScore }}</view>
              <view class="exam-cell">{{ bp.passScore }} 分及格</view>
            </view>
            <view class="exam-rules">
              <view v-for="(r, i) in bp.rules" :key="i" class="rule-tag">
                {{ ruleLabel(r) }}
              </view>
            </view>
            <view v-if="bp.attemptCount" class="exam-history">
              已考 {{ bp.attemptCount }} 次 · 最好 {{ bp.bestScore }} 分 · 最近 {{ bp.lastScore }} 分
            </view>
            <view class="exam-go" @tap="goExam(bp)">
              {{ bp.attemptCount ? '再考一次' : '开始考试' }}
            </view>
          </view>
          <view v-if="!blueprints.length" class="block">
            <view class="empty">该课程暂未开放考试</view>
          </view>
        </template>
      </view>

      <!-- 确认订单弹层（FR-I05/I19：价格权益、不支持退款显著提示、协议勾选） -->
      <view v-if="showPay" class="pay-mask" @tap="closePay">
        <view class="pay-panel" @tap.stop>
          <view class="pay-title">确认订单</view>
          <view class="pay-close" @tap="closePay">✕</view>
          <view class="pay-course">
            <view class="pay-course-name">{{ course.name }}</view>
            <view class="pay-course-meta">{{ course.workTypeName || '通用' }} · 解锁全部视频与题库</view>
          </view>
          <view class="pay-price-line">
            <view class="pay-label">课程价格</view>
            <view class="pay-price">
              <text class="pay-now">¥{{ fenToYuan(course.price) }}</text>
              <text v-if="course.originalPrice" class="pay-origin">¥{{ fenToYuan(course.originalPrice) }}</text>
            </view>
          </view>
          <view class="pay-tips">
            <view class="pay-tip">购买后长期有效，视频与题库同步解锁</view>
            <view class="pay-tip warn">课程为虚拟内容服务，开通后不支持退款</view>
          </view>
          <view class="pay-agree" @tap="agree = !agree">
            <view class="agree-check" :class="{ on: agree }">{{ agree ? '✓' : '' }}</view>
            <view class="agree-text" @tap="agree = !agree">
              我已阅读并同意<text class="agree-link" @tap.stop="goAgreement('PURCHASE')">《购买协议》</text>（虚拟课程开通后不支持退款）
            </view>
          </view>
          <view class="pay-btn" :class="{ disabled: !agree || paying }" @tap="confirmPay">
            {{ paying ? '支付中…' : '确认支付 ¥' + fenToYuan(course.price) }}
          </view>
        </view>
      </view>

      <!-- 底部操作条 -->
      <view class="footer">
        <view v-if="authorized" class="footer-btn primary" @tap="startStudy">
          {{ hasProgress ? '继续学习' : '开始学习' }}
        </view>
        <view v-else-if="needBuy" class="footer-buy">
          <view class="footer-btn ghost" @tap="goRedeem">兑换码开通</view>
          <view class="footer-btn primary" @tap="openPay">立即购买</view>
        </view>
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

/* 分享课程按钮（FR-K01，open-type=share 拉起转发） */
.share-btn {
  display: inline-flex;
  align-items: center;
  margin-top: 14rpx;
  margin-left: 0;
  padding: 8rpx 26rpx;
  font-size: 24rpx;
  color: #2f6bff;
  background: #e8efff;
  border-radius: 999rpx;
  line-height: 1.5;
}

.share-btn::after {
  border: none;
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

/* 学习页 Tab 栏 */
.tabs {
  display: flex;
  margin-top: 24rpx;
  background: #ffffff;
  border-radius: 20rpx 20rpx 0 0;
  padding: 8rpx 8rpx 0;
}

.tab {
  flex: 1;
  text-align: center;
  font-size: 30rpx;
  color: #7a8290;
  padding: 22rpx 0;
  position: relative;
}

.tab.active {
  color: #2f6bff;
  font-weight: 700;
}

.tab.active::after {
  content: '';
  position: absolute;
  left: 50%;
  transform: translateX(-50%);
  bottom: 0;
  width: 48rpx;
  height: 6rpx;
  border-radius: 6rpx;
  background: #2f6bff;
}

.block {
  background: #ffffff;
  padding: 32rpx 24rpx;
}

.block + .block {
  margin-top: 20rpx;
}

.block:last-child {
  border-radius: 0 0 20rpx 20rpx;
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
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 28rpx;
  font-weight: 600;
  color: #26282c;
  padding-bottom: 16rpx;
  border-bottom: 1rpx solid #f2f3f6;
}

.chapter-name.locked .chapter-label {
  color: #a0a6b0;
}

.chapter-label {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.chapter-state {
  flex-shrink: 0;
  margin-left: 12rpx;
  font-size: 20rpx;
}

.chapter-state.lock {
  color: #a0a6b0;
}

.chapter-state.done {
  color: #17b26a;
}

.chapter-tasks {
  margin-top: 12rpx;
  padding-bottom: 4rpx;
  font-size: 22rpx;
  color: #7a8290;
}

.video-row.row-locked .video-title {
  color: #a0a6b0;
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

.video-done {
  color: #17b26a;
  font-size: 20rpx;
  margin: 0 12rpx;
}

.video-progress {
  color: #2f6bff;
  font-size: 20rpx;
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

/* 登录引导块 */
.login-tip {
  border-radius: 20rpx;
}

.tip-title {
  font-size: 30rpx;
  font-weight: 700;
  color: #2f6bff;
}

.tip-desc {
  margin-top: 10rpx;
  font-size: 24rpx;
  color: #7a8290;
}

/* 继续练习卡 */
.resume {
  border-radius: 20rpx 20rpx 0 0;
  display: flex;
  align-items: center;
  background: linear-gradient(90deg, #e8efff, #ffffff);
}

.resume-title {
  font-size: 30rpx;
  font-weight: 700;
  color: #26282c;
}

.resume-desc {
  margin-top: 8rpx;
  font-size: 24rpx;
  color: #2f6bff;
}

.resume-go {
  margin-left: auto;
  color: #2f6bff;
  font-size: 28rpx;
  font-weight: 700;
}

/* 练习模式卡 */
.mode-card {
  display: flex;
  align-items: center;
  padding: 24rpx 0;
  border-bottom: 1rpx solid #f2f3f6;
}

.mode-card:last-child {
  border-bottom: none;
}

.mode-icon {
  font-size: 44rpx;
  margin-right: 20rpx;
}

.mode-info {
  flex: 1;
  min-width: 0;
}

.mode-name {
  font-size: 28rpx;
  font-weight: 600;
  color: #26282c;
}

.mode-desc {
  margin-top: 6rpx;
  font-size: 22rpx;
  color: #a0a6b0;
}

.mode-count {
  color: #7a8290;
  font-size: 24rpx;
  margin-right: 12rpx;
}

.mode-go {
  color: #c3c8d1;
  font-size: 32rpx;
}

/* 章节练习行 */
.chapter-row {
  display: flex;
  align-items: center;
  padding: 24rpx 0;
  border-bottom: 1rpx solid #f2f3f6;
}

.chapter-row:last-child {
  border-bottom: none;
}

.chapter-row-name {
  flex: 1;
  min-width: 0;
  font-size: 26rpx;
  color: #3d4148;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.chapter-row-count {
  color: #a0a6b0;
  font-size: 24rpx;
}

/* 考试蓝图卡 */
.exam-card {
  border-radius: 0 0 20rpx 20rpx;
}

.exam-card:first-of-type {
  border-radius: 20rpx 20rpx 0 0;
}

.exam-name {
  font-size: 30rpx;
  font-weight: 700;
  color: #26282c;
}

.exam-meta {
  display: flex;
  gap: 24rpx;
  margin-top: 16rpx;
}

.exam-cell {
  color: #7a8290;
  font-size: 24rpx;
}

.exam-rules {
  display: flex;
  flex-wrap: wrap;
  gap: 12rpx;
  margin-top: 16rpx;
}

.rule-tag {
  color: #2f6bff;
  background: #e8efff;
  font-size: 22rpx;
  padding: 4rpx 16rpx;
  border-radius: 999rpx;
}

.exam-history {
  margin-top: 16rpx;
  color: #a0a6b0;
  font-size: 22rpx;
}

.exam-go {
  margin-top: 24rpx;
  text-align: center;
  background: #2f6bff;
  color: #ffffff;
  font-size: 30rpx;
  font-weight: 600;
  border-radius: 999rpx;
  padding: 20rpx 0;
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

.footer-buy {
  display: flex;
  gap: 16rpx;
}

.footer-btn.ghost {
  flex: 0 0 240rpx;
  background: #ffffff;
  color: #2f6bff;
  border: 2rpx solid #2f6bff;
}

.footer-buy .footer-btn.primary {
  flex: 1;
}

/* 确认订单弹层（FR-I05/I19） */
.pay-mask {
  position: fixed;
  inset: 0;
  background: rgba(0, 0, 0, 0.5);
  z-index: 99;
  display: flex;
  align-items: flex-end;
}

.pay-panel {
  width: 100%;
  background: #ffffff;
  border-radius: 32rpx 32rpx 0 0;
  padding: 40rpx 32rpx calc(32rpx + env(safe-area-inset-bottom));
  position: relative;
}

.pay-title {
  font-size: 34rpx;
  font-weight: 700;
  color: #26282c;
  text-align: center;
}

.pay-close {
  position: absolute;
  right: 32rpx;
  top: 32rpx;
  color: #a0a6b0;
  font-size: 32rpx;
  padding: 8rpx;
}

.pay-course {
  margin-top: 32rpx;
  background: #f7f8fa;
  border-radius: 16rpx;
  padding: 24rpx;
}

.pay-course-name {
  font-size: 28rpx;
  font-weight: 600;
  color: #26282c;
}

.pay-course-meta {
  margin-top: 8rpx;
  font-size: 22rpx;
  color: #7a8290;
}

.pay-price-line {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 28rpx;
}

.pay-label {
  font-size: 26rpx;
  color: #7a8290;
}

.pay-price {
  display: flex;
  align-items: baseline;
}

.pay-now {
  color: #ff5b2e;
  font-size: 44rpx;
  font-weight: 700;
}

.pay-origin {
  color: #a0a6b0;
  font-size: 24rpx;
  text-decoration: line-through;
  margin-left: 12rpx;
}

.pay-tips {
  margin-top: 20rpx;
}

.pay-tip {
  font-size: 24rpx;
  color: #7a8290;
  line-height: 1.8;
}

.pay-tip.warn {
  color: #ff5b2e;
}

.pay-agree {
  display: flex;
  align-items: flex-start;
  margin-top: 28rpx;
}

.agree-check {
  width: 32rpx;
  height: 32rpx;
  border: 2rpx solid #c3c8d1;
  border-radius: 8rpx;
  color: #ffffff;
  font-size: 22rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  margin-right: 12rpx;
  margin-top: 4rpx;
}

.agree-check.on {
  background: #2f6bff;
  border-color: #2f6bff;
}

.agree-text {
  font-size: 24rpx;
  color: #7a8290;
  line-height: 1.6;
}

.agree-link {
  color: #2f6bff;
}

.pay-btn {
  margin-top: 32rpx;
  text-align: center;
  background: linear-gradient(90deg, #ff7a45, #ff5b2e);
  color: #ffffff;
  font-size: 32rpx;
  font-weight: 600;
  border-radius: 999rpx;
  padding: 24rpx 0;
}

.pay-btn.disabled {
  opacity: 0.5;
}
</style>
