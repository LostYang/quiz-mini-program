<script setup>
// 模拟考试页：倒计时、静默保存答案、答题卡、交卷确认、超时自动交卷、切屏记录
import { computed, ref } from 'vue'
import { onHide, onLoad, onShow, onUnload } from '@dcloudio/uni-app'
import { apiExamStart, apiExamAnswer, apiExamSubmit, apiExamSwitch } from '@/api/quiz'
import { formatDuration } from '@/utils/format'

const blueprintId = ref(null)
const courseId = ref(null)
const title = ref('模拟考试')

const attempt = ref(null)
const questions = ref([])
// qid -> userAnswer（已保存）
const answers = ref({})
const current = ref(0)
const draft = ref([])
const showCard = ref(false)
const loading = ref(true)
const remaining = ref(0)
// 切屏次数（FR-E16 防作弊：仅提示与记录，不强制交卷）
const switchCount = ref(0)
// 离开期间有切屏，回页后提示
let pendingNotice = false
let timer = null
let submittingFinal = false

onLoad((query) => {
  blueprintId.value = query.blueprintId
  courseId.value = query.courseId || null
  title.value = query.title || '模拟考试'
  init()
})

onUnload(() => {
  if (timer) clearInterval(timer)
})

// 切屏记录：页面隐藏（切后台/跳走）计一次；交卷跳转不计
onHide(() => {
  if (!attempt.value || submittingFinal) return
  if (attempt.value.status !== 'IN_PROGRESS') return
  switchCount.value += 1
  pendingNotice = true
  // 上报失败静默（本地已累计，交卷前补报口径以服务端为准）
  apiExamSwitch(attempt.value.id).then((n) => {
    if (typeof n === 'number') switchCount.value = n
  }).catch(() => {})
})

onShow(() => {
  if (!pendingNotice) return
  pendingNotice = false
  const tip =
    switchCount.value >= 3
      ? `切屏 ${switchCount.value} 次，频繁切屏将被记录，请规范作答`
      : `切屏行为已记录（第 ${switchCount.value} 次）`
  uni.showToast({ title: tip, icon: 'none', duration: 2500 })
})

async function init() {
  loading.value = true
  try {
    const vo = await apiExamStart(blueprintId.value)
    attempt.value = vo
    questions.value = (vo.questions || []).map((q) => ({
      ...q,
      options: (q.options || []).slice().sort((a, b) => (a.sort || 0) - (b.sort || 0))
    }))
    answers.value = {}
    ;(vo.answers || []).forEach((a) => {
      answers.value[a.questionId] = a.userAnswer || []
    })
    remaining.value = vo.remainingSeconds || 0
    // 断线恢复：同步服务端切屏计数继续累计
    switchCount.value = vo.switchCount || 0
    uni.setNavigationBarTitle({ title: title.value })
    startTimer()
    const firstUnanswered = questions.value.findIndex((q) => !answers.value[q.id])
    goto(firstUnanswered >= 0 ? firstUnanswered : 0)
  } catch (e) {
    setTimeout(() => uni.navigateBack(), 600)
  } finally {
    loading.value = false
  }
}

// 倒计时：到 0 自动交卷（后端 attemptDetail 也会兜底 AUTO_SUBMITTED）
function startTimer() {
  if (timer) clearInterval(timer)
  timer = setInterval(() => {
    if (remaining.value <= 0) {
      clearInterval(timer)
      autoSubmit()
      return
    }
    remaining.value -= 1
  }, 1000)
}

async function autoSubmit() {
  if (submittingFinal) return
  uni.showToast({ title: '考试时间到，已自动交卷', icon: 'none', duration: 2000 })
  await doSubmit(true)
}

const currentQuestion = computed(() => questions.value[current.value] || null)
const answeredCount = computed(() => Object.keys(answers.value).length)
const unansweredCount = computed(
  () => questions.value.length - answeredCount.value
)

function goto(idx) {
  if (idx < 0 || idx >= questions.value.length) return
  current.value = idx
  const q = questions.value[idx]
  draft.value =
    q && q.type === 'MULTI' && answers.value[q.id]
      ? answers.value[q.id].slice()
      : []
}

function prev() {
  goto(current.value - 1)
}
function next() {
  goto(current.value + 1)
}

// 单选/判断：即选即存（静默保存，不判分）
function selectOption(opt) {
  const q = currentQuestion.value
  if (!q) return
  if (q.type === 'MULTI') {
    const i = draft.value.indexOf(opt.key)
    if (i >= 0) draft.value.splice(i, 1)
    else draft.value.push(opt.key)
    return
  }
  saveAnswer(q.id, [opt.key])
}

// 多选确认保存
function confirmMulti() {
  const q = currentQuestion.value
  if (!q) return
  if (!draft.value.length) {
    uni.showToast({ title: '请先选择答案', icon: 'none' })
    return
  }
  saveAnswer(q.id, draft.value.slice())
}

async function saveAnswer(questionId, userAnswer) {
  answers.value[questionId] = userAnswer
  try {
    await apiExamAnswer(attempt.value.id, { questionId, userAnswer })
  } catch (e) {
    // 保存失败在请求层 toast；本地已记录，交卷时以服务端为准
  }
}

// 交卷确认弹窗
function confirmSubmit() {
  if (submittingFinal) return
  const un = unansweredCount.value
  uni.showModal({
    title: '确认交卷',
    content: un > 0 ? `还有 ${un} 题未作答，交卷后不能修改，确定交卷吗？` : '确定交卷吗？交卷后不能修改。',
    confirmText: '交卷',
    confirmColor: '#ff5b2e',
    success: (res) => {
      if (res.confirm) doSubmit(false)
    }
  })
}

async function doSubmit(auto) {
  if (submittingFinal) return
  submittingFinal = true
  if (timer) clearInterval(timer)
  uni.showLoading({ title: '判分中…', mask: true })
  try {
    const report = await apiExamSubmit(attempt.value.id)
    uni.hideLoading()
    // redirectTo 防止返回时再回到考试页
    uni.redirectTo({
      url:
        '/pages/quiz/report?attemptId=' +
        attempt.value.id +
        '&auto=' + (auto ? 1 : 0)
    })
  } catch (e) {
    uni.hideLoading()
    submittingFinal = false
    // 失败（网络/超时误报）恢复计时
    if (!auto) startTimer()
  }
}

function optionLabel(opt, type) {
  if (type === 'JUDGE') return opt.key === 'W' ? '正确' : '错误'
  return opt.key
}

// 图片预览放大（FR-C08）
function previewImages(urls, current = 0) {
  const list = (urls || []).filter(Boolean)
  if (!list.length) return
  uni.previewImage({ urls: list, current: list[current] || list[0] })
}

// 已答选中态（多选看草稿）
function optionClass(opt, q) {
  const mine =
    q.type === 'MULTI' && currentQuestion.value && currentQuestion.value.id === q.id
      ? draft.value
      : answers.value[q.id] || []
  return { selected: mine.indexOf(opt.key) >= 0 }
}

const TYPE_NAMES = { JUDGE: '判断', SINGLE: '单选', MULTI: '多选' }
const timeText = computed(() => formatDuration(remaining.value))
const timeDanger = computed(() => remaining.value <= 300)
</script>

<template>
  <view class="page">
    <view v-if="loading" class="loading">组卷中…</view>

    <template v-if="currentQuestion">
      <!-- 倒计时条 -->
      <view class="topbar">
        <view class="progress-num">{{ current + 1 }}/{{ questions.length }}</view>
        <view v-if="switchCount" class="switch-badge">切屏 ×{{ switchCount }}</view>
        <view class="countdown" :class="{ danger: timeDanger }">⏱ {{ timeText }}</view>
        <view class="card-btn" @tap="showCard = true">答题卡</view>
      </view>

      <view class="question-card">
        <view class="q-meta">
          <view class="q-type">{{ TYPE_NAMES[currentQuestion.type] || '题目' }}</view>
          <view v-if="currentQuestion.type === 'MULTI'" class="q-multi-tip">多选</view>
        </view>
        <view class="q-stem">{{ currentQuestion.stem }}</view>
        <!-- 题干图片（FR-C08） -->
        <view v-if="currentQuestion.stemImages && currentQuestion.stemImages.length" class="q-images">
          <image
            v-for="(url, i) in currentQuestion.stemImages"
            :key="url + i"
            :src="url"
            mode="widthFix"
            class="q-image"
            @tap="previewImages(currentQuestion.stemImages, i)"
          />
        </view>

        <view
          v-for="opt in currentQuestion.options"
          :key="opt.key"
          class="option"
          :class="optionClass(opt, currentQuestion)"
          @tap="selectOption(opt)"
        >
          <view class="opt-key">{{ optionLabel(opt, currentQuestion.type) }}</view>
          <view class="opt-content">
            <view>{{ opt.content }}</view>
            <image
              v-if="opt.image"
              :src="opt.image"
              mode="widthFix"
              class="opt-image"
              @tap.stop="previewImages([opt.image])"
            />
          </view>
        </view>

        <view
          v-if="currentQuestion.type === 'MULTI'"
          class="confirm-btn"
          @tap="confirmMulti"
        >保存答案</view>
      </view>

      <view class="bottombar">
        <view class="nav-btn" :class="{ disabled: current === 0 }" @tap="prev">上一题</view>
        <view class="nav-btn submit" @tap="confirmSubmit">交卷</view>
        <view
          class="nav-btn"
          :class="{ disabled: current >= questions.length - 1 }"
          @tap="next"
        >下一题</view>
      </view>

      <!-- 答题卡浮层 -->
      <view v-if="showCard" class="mask" @tap="showCard = false">
        <view class="sheet" @tap.stop>
          <view class="sheet-title">答题卡（已答 {{ answeredCount }}/{{ questions.length }}）</view>
          <view class="grid">
            <view
              v-for="(q, i) in questions"
              :key="q.id"
              class="grid-cell"
              :class="{ current: i === current, done: answers[q.id] }"
              @tap="goto(i); showCard = false"
            >{{ i + 1 }}</view>
          </view>
          <view class="legend">
            <view class="dot done" />已答
            <view class="dot plain" />未答
          </view>
        </view>
      </view>
    </template>
  </view>
</template>

<style scoped>
.page {
  padding: 24rpx 24rpx 60rpx;
  min-height: 100vh;
}

.loading {
  text-align: center;
  color: #7a8290;
  padding: 200rpx 0;
}

.topbar {
  display: flex;
  align-items: center;
}

.progress-num {
  color: #26282c;
  font-size: 30rpx;
  font-weight: 700;
}

.switch-badge {
  font-size: 22rpx;
  color: #ff5b2e;
  background: #fff1ec;
  border-radius: 999rpx;
  padding: 4rpx 14rpx;
  margin-left: 12rpx;
}

.countdown {
  flex: 1;
  text-align: center;
  color: #2f6bff;
  font-size: 28rpx;
  font-weight: 700;
}

.countdown.danger {
  color: #ff5b2e;
}

.card-btn {
  color: #2f6bff;
  font-size: 26rpx;
}

.question-card {
  margin-top: 24rpx;
  background: #ffffff;
  border-radius: 20rpx;
  padding: 32rpx 24rpx;
}

.q-meta {
  display: flex;
  align-items: center;
}

.q-type {
  color: #2f6bff;
  background: #e8efff;
  font-size: 22rpx;
  padding: 4rpx 16rpx;
  border-radius: 999rpx;
}

.q-multi-tip {
  margin-left: 16rpx;
  color: #ff8f1f;
  background: #fff3e8;
  font-size: 22rpx;
  padding: 4rpx 16rpx;
  border-radius: 999rpx;
}

.q-stem {
  margin-top: 24rpx;
  font-size: 30rpx;
  color: #26282c;
  line-height: 1.7;
  font-weight: 600;
}

/* 题干图片（FR-C08） */
.q-images {
  margin-top: 16rpx;
  display: flex;
  flex-direction: column;
  gap: 12rpx;
}

.q-image {
  width: 100%;
  border-radius: 12rpx;
}

/* 选项图片（FR-C08） */
.opt-image {
  width: 320rpx;
  margin-top: 12rpx;
  border-radius: 10rpx;
}

.option {
  display: flex;
  align-items: center;
  margin-top: 24rpx;
  border: 2rpx solid #e8eaef;
  border-radius: 14rpx;
  padding: 22rpx 20rpx;
}

.option.selected {
  border-color: #2f6bff;
  background: #e8efff;
}

.opt-key {
  width: 52rpx;
  height: 52rpx;
  border-radius: 50%;
  background: #f2f3f6;
  color: #3d4148;
  font-size: 26rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  margin-right: 20rpx;
}

.option.selected .opt-key {
  background: #2f6bff;
  color: #ffffff;
}

.opt-content {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  font-size: 28rpx;
  color: #3d4148;
  line-height: 1.5;
}

.confirm-btn {
  margin-top: 30rpx;
  text-align: center;
  background: #2f6bff;
  color: #ffffff;
  font-size: 30rpx;
  font-weight: 600;
  border-radius: 999rpx;
  padding: 20rpx 0;
}

.bottombar {
  position: fixed;
  left: 0;
  right: 0;
  bottom: 0;
  display: flex;
  gap: 16rpx;
  padding: 16rpx 24rpx calc(16rpx + env(safe-area-inset-bottom));
  background: #ffffff;
  box-shadow: 0 -4rpx 16rpx rgba(0, 0, 0, 0.04);
}

.nav-btn {
  flex: 1;
  text-align: center;
  border: 2rpx solid #2f6bff;
  color: #2f6bff;
  font-size: 30rpx;
  font-weight: 600;
  border-radius: 999rpx;
  padding: 18rpx 0;
}

.nav-btn.submit {
  background: #2f6bff;
  color: #ffffff;
}

.nav-btn.disabled {
  border-color: #e8eaef;
  color: #c3c8d1;
  background: #f5f6f8;
}

.mask {
  position: fixed;
  inset: 0;
  background: rgba(0, 0, 0, 0.5);
  z-index: 10;
  display: flex;
  align-items: flex-end;
}

.sheet {
  width: 100%;
  background: #ffffff;
  border-radius: 32rpx 32rpx 0 0;
  padding: 40rpx 32rpx calc(40rpx + env(safe-area-inset-bottom));
}

.sheet-title {
  font-size: 30rpx;
  font-weight: 700;
  color: #26282c;
  margin-bottom: 30rpx;
}

.grid {
  display: flex;
  flex-wrap: wrap;
}

.grid-cell {
  width: calc((100% - 72rpx) / 8);
  margin-right: 12rpx;
  margin-bottom: 20rpx;
  height: 72rpx;
  border-radius: 12rpx;
  background: #f2f3f6;
  color: #3d4148;
  font-size: 26rpx;
  display: flex;
  align-items: center;
  justify-content: center;
}

.grid-cell:nth-child(8n) {
  margin-right: 0;
}

.grid-cell.done {
  background: #2f6bff;
  color: #ffffff;
}

.grid-cell.current {
  outline: 4rpx solid #ff8f1f;
}

.legend {
  display: flex;
  align-items: center;
  color: #7a8290;
  font-size: 24rpx;
  margin-top: 10rpx;
}

.dot {
  width: 18rpx;
  height: 18rpx;
  border-radius: 4rpx;
  margin: 0 8rpx 0 24rpx;
}

.dot:first-child {
  margin-left: 0;
}

.dot.done {
  background: #2f6bff;
}

.dot.plain {
  background: #f2f3f6;
}
</style>
