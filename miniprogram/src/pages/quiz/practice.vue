<script setup>
// 练习做题页：逐题作答即时判分（多选全对才得分）、答题卡跳题、断点续答、完成汇总
import { computed, ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import {
  apiPracticeStart,
  apiPracticeDetail,
  apiPracticeAnswer,
  apiPracticeFinish,
  apiFavoriteToggle,
  apiFavoriteStatus
} from '@/api/quiz'
import { apiNoteStatus } from '@/api/note'
import FeedbackSheet from '@/components/FeedbackSheet.vue'
import NoteSheet from '@/components/NoteSheet.vue'
import { formatDuration } from '@/utils/format'

// 页面入参：courseId 必填；mode 练习模式；chapterId 章节练习；sessionId 断点续答；title 标题
const courseId = ref(null)
const mode = ref('SEQUENCE')
const chapterId = ref(null)
const initSessionId = ref(null)
const title = ref('')

const session = ref(null)
const questions = ref([])
// qid -> { userAnswer, correct, correctAnswer, analysis }
const answers = ref({})
const current = ref(0)
// 多选草稿（未确认的选择）
const draft = ref([])
const feedback = ref(null)
const finished = ref(null)
const showCard = ref(false)
const submitting = ref(false)
const loading = ref(true)
const enterTs = ref(0)
// 收藏状态（FR-G06）：qid -> true 已收藏；练习中可收藏/取消
const favoriteMap = ref({})
const favBusy = ref(false)
// 纠错弹层（FR-F12）：当前题纠错入口
const showFeedback = ref(false)
// 题目笔记（FR-G08）：qid -> 笔记内容；标记已记并可从弹层回显
const noteMap = ref({})
const showNote = ref(false)

onLoad((query) => {
  courseId.value = query.courseId
  mode.value = query.mode || 'SEQUENCE'
  chapterId.value = query.chapterId || null
  initSessionId.value = query.sessionId || null
  title.value = query.title || modeName(query.mode)
  init()
})

const MODE_NAMES = {
  SEQUENCE: '顺序练习',
  CHAPTER: '章节练习',
  RANDOM: '随机练习',
  WRONG: '错题重练',
  FAVORITE: '收藏练习',
  DAILY: '每日一练'
}
function modeName(m) {
  return MODE_NAMES[m] || '练习'
}

async function init() {
  loading.value = true
  try {
    const vo = initSessionId.value
      ? await apiPracticeDetail(initSessionId.value)
      : await apiPracticeStart({
          courseId: courseId.value,
          mode: mode.value,
          chapterId: chapterId.value
        })
    applySession(vo)
    uni.setNavigationBarTitle({ title: title.value })
  } catch (e) {
    // 失败已在请求层 toast（未授权/无题目等），返回上一页
    setTimeout(() => uni.navigateBack(), 600)
  } finally {
    loading.value = false
  }
}

// 会话数据落位：题目、已答回显，定位到第一道未答
function applySession(vo) {
  session.value = vo
  questions.value = sortOptions(vo.questions || [])
  answers.value = {}
  ;(vo.answers || []).forEach((a) => {
    answers.value[a.questionId] = {
      userAnswer: a.userAnswer || [],
      correct: a.correct,
      correctAnswer: null,
      analysis: null
    }
  })
  const firstUnanswered = questions.value.findIndex(
    (q) => !answers.value[q.id]
  )
  goto(firstUnanswered >= 0 ? firstUnanswered : 0)
  loadFavoriteStatus()
  loadNoteStatus()
}

// 初始化收藏星标（按题分批查询，静默失败不影响做题）
async function loadFavoriteStatus() {
  const ids = [...new Set(questions.value.map((q) => q.id))]
  if (!ids.length) return
  try {
    const map = {}
    // 后端单次上限 100，超出分批
    for (let i = 0; i < ids.length; i += 100) {
      const part = ids.slice(i, i + 100)
      const list = await apiFavoriteStatus(part)
      ;(list || []).forEach((id) => (map[id] = true))
    }
    favoriteMap.value = map
  } catch (e) {
    // 忽略：星标默认未收藏态
  }
}

// 初始化题目笔记标记（按题分批查询，静默失败不影响做题）
async function loadNoteStatus() {
  const ids = [...new Set(questions.value.map((q) => q.id))]
  if (!ids.length) return
  try {
    const map = {}
    for (let i = 0; i < ids.length; i += 100) {
      const part = ids.slice(i, i + 100)
      const list = await apiNoteStatus(part)
      ;(list || []).forEach((n) => (map[n.questionId] = n.content))
    }
    noteMap.value = map
  } catch (e) {
    // 忽略：笔记标记默认未记态
  }
}

// 当前题是否已记笔记（按钮高亮）
const hasNote = computed(() => !!(currentQuestion.value && noteMap.value[currentQuestion.value.id]))

// 笔记保存/删除后同步标记（弹层内已回显与提交）
function onNoteSaved(text) {
  if (currentQuestion.value) noteMap.value[currentQuestion.value.id] = text
}

function onNoteRemoved() {
  if (currentQuestion.value) delete noteMap.value[currentQuestion.value.id]
}

// 收藏/取消当前题（星标即时切换）
async function toggleFavorite() {
  const q = currentQuestion.value
  if (!q || favBusy.value) return
  favBusy.value = true
  try {
    const favorited = await apiFavoriteToggle(q.id)
    favoriteMap.value = { ...favoriteMap.value, [q.id]: favorited }
    uni.showToast({ title: favorited ? '已收藏' : '已取消收藏', icon: 'none' })
  } catch (e) {
    // 失败已在请求层 toast
  } finally {
    favBusy.value = false
  }
}

const isFav = computed(() => !!(currentQuestion.value && favoriteMap.value[currentQuestion.value.id]))

// 选项按 sort 排序（保险处理）
function sortOptions(list) {
  return (list || []).map((q) => ({
    ...q,
    options: (q.options || []).slice().sort((a, b) => (a.sort || 0) - (b.sort || 0))
  }))
}

const currentQuestion = computed(() => questions.value[current.value] || null)
const answeredCount = computed(
  () => Object.keys(answers.value).length
)
const isAnswered = computed(
  () => !!(currentQuestion.value && answers.value[currentQuestion.value.id])
)
const currentAnswered = computed(() => {
  const q = currentQuestion.value
  return q ? answers.value[q.id] || null : null
})

// 跳到指定题（草稿与反馈按已答状态重建）
function goto(idx) {
  if (idx < 0 || idx >= questions.value.length) return
  current.value = idx
  enterTs.value = Date.now()
  const q = questions.value[idx]
  const answered = q && answers.value[q.id]
  if (answered && q.type === 'MULTI') {
    draft.value = (answered.userAnswer || []).slice()
    feedback.value = { ...answered }
  } else {
    draft.value = []
    feedback.value = answered ? { ...answered } : null
  }
}

function prev() {
  goto(current.value - 1)
}
function next() {
  goto(current.value + 1)
}

// 单选/判断：点选项直接提交（已答再点其他选项 = 重答覆盖）
function selectOption(opt) {
  const q = currentQuestion.value
  if (!q || submitting.value) return
  if (q.type === 'MULTI') {
    // 多选走草稿 + 确认
    const i = draft.value.indexOf(opt.key)
    if (i >= 0) draft.value.splice(i, 1)
    else draft.value.push(opt.key)
    return
  }
  submitAnswer([opt.key])
}

// 多选确认提交（草稿至少选一项）
function confirmMulti() {
  if (!draft.value.length) {
    uni.showToast({ title: '请先选择答案', icon: 'none' })
    return
  }
  submitAnswer(draft.value.slice())
}

async function submitAnswer(userAnswer) {
  const q = currentQuestion.value
  if (!q || submitting.value) return
  submitting.value = true
  try {
    const durationMs = Math.max(0, Date.now() - (enterTs.value || Date.now()))
    const vo = await apiPracticeAnswer(session.value.id, {
      questionId: q.id,
      userAnswer,
      durationMs
    })
    answers.value[q.id] = {
      userAnswer: vo.userAnswer || userAnswer,
      correct: vo.correct,
      correctAnswer: vo.correctAnswer,
      analysis: vo.analysis
    }
    feedback.value = {
      correct: vo.correct,
      correctAnswer: vo.correctAnswer,
      analysis: vo.analysis,
      userAnswer: vo.userAnswer || userAnswer
    }
    if (session.value) {
      session.value.answeredCount = vo.answeredCount
      session.value.correctCount = vo.correctCount
    }
  } catch (e) {
    // 失败已在请求层 toast
  } finally {
    submitting.value = false
  }
}

const allAnswered = computed(
  () =>
    questions.value.length > 0 &&
    questions.value.every((q) => answers.value[q.id])
)

async function finishPractice() {
  if (!allAnswered.value || submitting.value) return
  submitting.value = true
  try {
    finished.value = await apiPracticeFinish(session.value.id)
  } catch (e) {
    // 失败已在请求层 toast
  } finally {
    submitting.value = false
  }
}

// 再练一组：同参数重开新会话
function restart() {
  finished.value = null
  initSessionId.value = null
  init()
}

function goWrongBook() {
  uni.switchTab({ url: '/pages/wrong-book/index' })
}

// 选项展示文案（判断题转图标文案）
function optionLabel(opt, type) {
  if (type === 'JUDGE') {
    return opt.key === 'W' ? '正确' : '错误'
  }
  return opt.key
}

// 图片预览放大（FR-C08）
function previewImages(urls, current = 0) {
  const list = (urls || []).filter(Boolean)
  if (!list.length) return
  uni.previewImage({ urls: list, current: list[current] || list[0] })
}

// 选项状态：selected 草稿/已答选中；wrong 我的错选；right 正确答案
function optionClass(opt, q) {
  const answered = answers.value[q.id]
  const mine = answered ? answered.userAnswer || [] : []
  const correct = answered && answered.correctAnswer ? answered.correctAnswer : []
  const selected =
    q.type === 'MULTI'
      ? draft.value.indexOf(opt.key) >= 0
      : mine.indexOf(opt.key) >= 0
  const classes = { selected }
  if (answered) {
    if (correct.indexOf(opt.key) >= 0) classes.right = true
    if (mine.indexOf(opt.key) >= 0 && correct.indexOf(opt.key) < 0) classes.wrong = true
  }
  return classes
}

const TYPE_NAMES = { JUDGE: '判断', SINGLE: '单选', MULTI: '多选' }
const DIFF_NAMES = { EASY: '简单', MEDIUM: '中等', HARD: '较难' }
</script>

<template>
  <view class="page">
    <view v-if="loading" class="loading">加载中…</view>

    <template v-if="currentQuestion && !finished">
      <!-- 顶部进度 -->
      <view class="topbar">
        <view class="mode-tag">{{ title }}</view>
        <view class="progress-num">{{ current + 1 }}/{{ questions.length }}</view>
        <view class="card-btn" @tap="showCard = !showCard">答题卡</view>
      </view>
      <view class="progress-track">
        <view class="progress-bar" :style="{ width: (answeredCount / questions.length) * 100 + '%' }" />
      </view>

      <!-- 题目卡 -->
      <view class="question-card">
        <view class="q-meta">
          <view class="q-type">{{ TYPE_NAMES[currentQuestion.type] || '题目' }}</view>
          <view v-if="currentQuestion.difficulty" class="q-diff">
            {{ DIFF_NAMES[currentQuestion.difficulty] || '' }}
          </view>
          <!-- 收藏星标（FR-G06） -->
          <view class="q-fav" :class="{ active: isFav }" @tap="toggleFavorite">
            {{ isFav ? '★' : '☆' }}
          </view>
          <!-- 笔记入口（FR-G08）：已记笔记高亮 -->
          <view class="q-note" :class="{ has: hasNote }" @tap="showNote = true">笔记</view>
          <!-- 纠错入口（FR-F12） -->
          <view class="q-fb" @tap="showFeedback = true">纠错</view>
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

        <!-- 选项 -->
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

        <!-- 多选确认 -->
        <view
          v-if="currentQuestion.type === 'MULTI'"
          class="confirm-btn"
          :class="{ disabled: !draft.length }"
          @tap="confirmMulti"
        >{{ isAnswered ? '重新提交' : '确认答案' }}</view>
      </view>

      <!-- 即时反馈 -->
      <view v-if="feedback" class="feedback" :class="{ ok: feedback.correct, bad: !feedback.correct }">
        <view class="fb-title">
          {{ feedback.correct ? '✓ 回答正确' : '✗ 回答错误' }}
          <text v-if="!feedback.correct && feedback.correctAnswer" class="fb-answer">
            正确答案：{{ feedback.correctAnswer.join('') }}
          </text>
        </view>
        <view v-if="feedback.analysis" class="fb-analysis">解析：{{ feedback.analysis }}</view>
        <!-- 解析图片（FR-C08） -->
        <view v-if="feedback.analysisImages && feedback.analysisImages.length" class="q-images">
          <image
            v-for="(url, i) in feedback.analysisImages"
            :key="url + i"
            :src="url"
            mode="widthFix"
            class="q-image"
            @tap="previewImages(feedback.analysisImages, i)"
          />
        </view>
      </view>

      <!-- 底部导航 -->
      <view class="bottombar">
        <view class="nav-btn" :class="{ disabled: current === 0 }" @tap="prev">上一题</view>
        <view v-if="allAnswered" class="nav-btn primary" @tap="finishPractice">完成练习</view>
        <view
          v-else
          class="nav-btn"
          :class="{ disabled: current >= questions.length - 1 }"
          @tap="next"
        >下一题</view>
      </view>

      <!-- 答题卡浮层 -->
      <view v-if="showCard" class="mask" @tap="showCard = false">
        <view class="sheet" @tap.stop>
          <view class="sheet-title">答题卡（{{ answeredCount }}/{{ questions.length }}）</view>
          <view class="grid">
            <view
              v-for="(q, i) in questions"
              :key="q.id"
              class="grid-cell"
              :class="{
                current: i === current,
                ok: answers[q.id] && answers[q.id].correct,
                bad: answers[q.id] && !answers[q.id].correct
              }"
              @tap="goto(i)"
            >{{ i + 1 }}</view>
          </view>
          <view class="legend">
            <view class="dot ok" />答对
            <view class="dot bad" />答错
            <view class="dot plain" />未答
          </view>
        </view>
      </view>
      <!-- 纠错弹层（FR-C11/FR-F12） -->
      <feedback-sheet
        :show="showFeedback"
        :question-id="currentQuestion.id"
        :stem="currentQuestion.stem"
        @close="showFeedback = false"
      />
      <!-- 笔记弹层（FR-G08） -->
      <note-sheet
        :show="showNote"
        :question-id="currentQuestion.id"
        :stem="currentQuestion.stem"
        @close="showNote = false"
        @saved="onNoteSaved"
        @removed="onNoteRemoved"
      />
    </template>

    <!-- 完成汇总 -->
    <template v-if="finished">
      <view class="summary">
        <view class="sum-title">练习完成</view>
        <view class="rate" :class="{ good: finished.accuracy >= 60 }">
          {{ finished.accuracy }}<text class="rate-unit">%</text>
        </view>
        <view class="rate-label">正确率</view>
        <view class="sum-row">
          <view class="sum-cell">
            <view class="cell-num">{{ finished.correctCount }}</view>
            <view class="cell-label">答对</view>
          </view>
          <view class="sum-cell">
            <view class="cell-num err">{{ finished.wrongCount }}</view>
            <view class="cell-label">错题</view>
          </view>
          <view class="sum-cell">
            <view class="cell-num">{{ formatDuration(finished.durationSeconds) }}</view>
            <view class="cell-label">用时</view>
          </view>
        </view>
        <view class="sum-actions">
          <view class="sum-btn" @tap="goWrongBook">查看错题本</view>
          <view class="sum-btn primary" @tap="restart">再练一组</view>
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

.mode-tag {
  color: #2f6bff;
  background: #e8efff;
  font-size: 22rpx;
  padding: 6rpx 18rpx;
  border-radius: 999rpx;
  max-width: 300rpx;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.progress-num {
  flex: 1;
  text-align: center;
  color: #26282c;
  font-size: 30rpx;
  font-weight: 700;
}

.card-btn {
  color: #2f6bff;
  font-size: 26rpx;
}

.progress-track {
  height: 8rpx;
  background: #e8eaef;
  border-radius: 999rpx;
  margin-top: 20rpx;
  overflow: hidden;
}

.progress-bar {
  height: 100%;
  background: #2f6bff;
  border-radius: 999rpx;
  transition: width 0.2s;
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

.q-fav {
  margin-left: 16rpx;
  font-size: 40rpx;
  color: #c3c8d1;
  padding: 4rpx 8rpx;
}

/* 笔记入口（FR-G08）：已记笔记高亮 */
.q-note {
  margin-left: auto;
  color: #7a8290;
  font-size: 24rpx;
  border: 2rpx solid #e3e6eb;
  border-radius: 999rpx;
  padding: 2rpx 18rpx;
}

.q-note.has {
  color: #2f6bff;
  border-color: #2f6bff;
  background: #e8efff;
}

/* 纠错入口（FR-F12） */
.q-fb {
  margin-left: 16rpx;
  color: #7a8290;
  font-size: 24rpx;
  border: 2rpx solid #e3e6eb;
  border-radius: 999rpx;
  padding: 2rpx 18rpx;
}

.q-fav.active {
  color: #f7b500;
}

.q-type {
  color: #2f6bff;
  background: #e8efff;
  font-size: 22rpx;
  padding: 4rpx 16rpx;
  border-radius: 999rpx;
}

.q-diff {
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

/* 题干/解析图片（FR-C08） */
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

.option.right {
  border-color: #17b26a;
  background: #e6f8ef;
}

.option.wrong {
  border-color: #ff5b2e;
  background: #ffefeb;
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

.option.right .opt-key {
  background: #17b26a;
  color: #ffffff;
}

.option.wrong .opt-key {
  background: #ff5b2e;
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

.confirm-btn.disabled {
  background: #c3c8d1;
}

.feedback {
  margin-top: 24rpx;
  border-radius: 20rpx;
  padding: 28rpx 24rpx;
}

.feedback.ok {
  background: #e6f8ef;
}

.feedback.bad {
  background: #ffefeb;
}

.fb-title {
  font-size: 28rpx;
  font-weight: 700;
  color: #17b26a;
}

.feedback.bad .fb-title {
  color: #ff5b2e;
}

.fb-answer {
  margin-left: 16rpx;
  font-weight: 500;
}

.fb-analysis {
  margin-top: 14rpx;
  font-size: 26rpx;
  color: #3d4148;
  line-height: 1.7;
}

.bottombar {
  position: fixed;
  left: 0;
  right: 0;
  bottom: 0;
  display: flex;
  gap: 20rpx;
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

.nav-btn.primary {
  background: #2f6bff;
  color: #ffffff;
  border-color: #2f6bff;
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

.grid-cell.ok {
  background: #e6f8ef;
  color: #17b26a;
}

.grid-cell.bad {
  background: #ffefeb;
  color: #ff5b2e;
}

.grid-cell.current {
  outline: 4rpx solid #2f6bff;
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

.dot.ok {
  background: #e6f8ef;
  outline: 2rpx solid #17b26a;
}

.dot.bad {
  background: #ffefeb;
  outline: 2rpx solid #ff5b2e;
}

.dot.plain {
  background: #f2f3f6;
}

.summary {
  margin-top: 80rpx;
  background: #ffffff;
  border-radius: 24rpx;
  padding: 60rpx 40rpx;
  text-align: center;
}

.sum-title {
  font-size: 32rpx;
  font-weight: 700;
  color: #26282c;
}

.rate {
  margin-top: 30rpx;
  font-size: 96rpx;
  font-weight: 800;
  color: #ff5b2e;
}

.rate.good {
  color: #17b26a;
}

.rate-unit {
  font-size: 40rpx;
}

.rate-label {
  color: #7a8290;
  font-size: 26rpx;
  margin-top: 4rpx;
}

.sum-row {
  display: flex;
  margin-top: 50rpx;
}

.sum-cell {
  flex: 1;
}

.cell-num {
  font-size: 34rpx;
  font-weight: 700;
  color: #26282c;
}

.cell-num.err {
  color: #ff5b2e;
}

.cell-label {
  margin-top: 8rpx;
  font-size: 24rpx;
  color: #7a8290;
}

.sum-actions {
  display: flex;
  gap: 24rpx;
  margin-top: 60rpx;
}

.sum-btn {
  flex: 1;
  text-align: center;
  border: 2rpx solid #2f6bff;
  color: #2f6bff;
  font-size: 30rpx;
  font-weight: 600;
  border-radius: 999rpx;
  padding: 20rpx 0;
}

.sum-btn.primary {
  background: #2f6bff;
  color: #ffffff;
}
</style>
