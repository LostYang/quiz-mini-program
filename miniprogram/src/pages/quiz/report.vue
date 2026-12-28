<script setup>
// 考试成绩报告：得分/及格结论/统计 + 逐题解析（我的答案/正确答案/解析）
import { ref } from 'vue'
import { onLoad, onShareAppMessage } from '@dcloudio/uni-app'
import { apiExamReport } from '@/api/quiz'
import FeedbackSheet from '@/components/FeedbackSheet.vue'
import NoteSheet from '@/components/NoteSheet.vue'

const attemptId = ref(null)
const auto = ref(0)
const report = ref(null)
const loading = ref(true)
// 纠错弹层（FR-F12）：逐题纠错入口，记录当前纠错题目
const showFeedback = ref(false)
const feedbackQuestion = ref(null)

function openFeedback(q) {
  feedbackQuestion.value = q
  showFeedback.value = true
}
// 逐题笔记（FR-G08）：弹层自动加载已有笔记
const noteQuestion = ref(null)
const showNote = ref(false)

function openNote(q) {
  noteQuestion.value = q
  showNote.value = true
}

onLoad((query) => {
  attemptId.value = query.attemptId
  auto.value = query.auto === '1'
  load()
})

// 转发分享（FR-K01）：仅分享本人成绩摘要；报告详情属个人数据，落地首页而非报告页
onShareAppMessage(() => {
  if (!report.value) {
    return { title: '成绩报告', path: '/pages/index/index' }
  }
  const r = report.value
  const suffix = r.passed ? '，顺利通过' : ''
  return {
    title: `「${r.blueprintName || '模拟考试'}」${r.score} 分${suffix}`,
    path: '/pages/index/index'
  }
})

async function load() {
  loading.value = true
  try {
    const vo = await apiExamReport(attemptId.value)
    vo.questions = (vo.questions || []).map((q) => ({
      ...q,
      options: (q.options || []).slice().sort((a, b) => (a.sort || 0) - (b.sort || 0))
    }))
    report.value = vo
  } finally {
    loading.value = false
  }
}

function answerText(list) {
  if (!list || !list.length) return '未作答'
  return list.join('')
}

// 图片预览放大（FR-C08）
function previewImages(urls, current = 0) {
  const list = (urls || []).filter(Boolean)
  if (!list.length) return
  uni.previewImage({ urls: list, current: list[current] || list[0] })
}

// 选项状态：正确答案绿、我的错选红
function optionClass(opt, q) {
  const mine = q.userAnswer || []
  const correct = q.correctAnswer || []
  return {
    right: correct.indexOf(opt.key) >= 0,
    wrong: mine.indexOf(opt.key) >= 0 && correct.indexOf(opt.key) < 0
  }
}

function backToCourse() {
  // redirect 链条：报告页 ← 考试页(redirect)，返回即离开做题流程
  uni.navigateBack()
}

// 成绩排行榜（FR-E17）：按蓝图查看榜单（默认匿名，榜单页可实名 opt-in）
function goRank() {
  if (!report.value || !report.value.blueprintId) return
  uni.navigateTo({ url: '/pages/quiz/rank?blueprintId=' + report.value.blueprintId })
}

const TYPE_NAMES = { JUDGE: '判断', SINGLE: '单选', MULTI: '多选' }
</script>

<template>
  <view class="page">
    <view v-if="loading" class="loading">报告生成中…</view>

    <template v-if="report">
      <!-- 成绩卡 -->
      <view class="score-card" :class="{ pass: report.passed, fail: !report.passed }">
        <view class="score-num">
          {{ report.score }}<text class="score-total">/ {{ report.totalScore }}</text>
        </view>
        <view class="score-verdict">{{ report.passed ? '恭喜通过考试' : '未达及格线' }}</view>
        <view class="score-pass-line">及格线 {{ report.passScore }} 分</view>
        <view v-if="auto" class="auto-tag">已到时自动交卷</view>
        <view v-if="report.switchCount" class="switch-tag">切屏记录：{{ report.switchCount }} 次</view>
        <view class="score-stats">
          <view class="stat">
            <view class="stat-num">{{ report.questionCount }}</view>
            <view class="stat-label">总题数</view>
          </view>
          <view class="stat">
            <view class="stat-num ok">{{ report.correctCount }}</view>
            <view class="stat-label">答对</view>
          </view>
          <view class="stat">
            <view class="stat-num err">{{ report.wrongCount }}</view>
            <view class="stat-label">答错/未答</view>
          </view>
          <view class="stat">
            <view class="stat-num">{{ report.accuracy }}%</view>
            <view class="stat-label">正确率</view>
          </view>
        </view>
        <view class="action-row">
          <button class="share-btn" open-type="share">⇗ 分享成绩</button>
          <button class="rank-btn" @tap="goRank">🏆 成绩排行榜</button>
        </view>
      </view>

      <!-- 逐题解析 -->
      <view class="block">
        <view class="block-title">逐题解析</view>
        <view v-for="(q, i) in report.questions" :key="q.questionId" class="rq">
          <view class="rq-head">
            <view class="rq-idx" :class="{ ok: q.correct, bad: !q.correct }">
              {{ q.correct ? '✓' : '✗' }}
            </view>
            <view class="rq-type">{{ TYPE_NAMES[q.type] || '题目' }}</view>
            <view class="rq-score">{{ q.score }}/{{ q.fullScore }} 分</view>
            <!-- 逐题笔记入口（FR-G08） -->
            <view class="rq-note" @tap="openNote(q)">笔记</view>
            <!-- 逐题纠错入口（FR-F12） -->
            <view class="rq-fb" @tap="openFeedback(q)">纠错</view>
          </view>
          <view class="rq-stem">{{ i + 1 }}. {{ q.stem }}</view>
          <!-- 题干图片（FR-C08） -->
          <view v-if="q.stemImages && q.stemImages.length" class="rq-images">
            <image
              v-for="(url, j) in q.stemImages"
              :key="url + j"
              :src="url"
              mode="widthFix"
              class="rq-image"
              @tap="previewImages(q.stemImages, j)"
            />
          </view>

          <view
            v-for="opt in q.options"
            :key="opt.key"
            class="rq-option"
            :class="optionClass(opt, q)"
          >
            <text class="rq-opt-key">{{ opt.key }}</text>
            <view class="rq-opt-body">
              <text class="rq-opt-content">{{ opt.content }}</text>
              <image
                v-if="opt.image"
                :src="opt.image"
                mode="widthFix"
                class="rq-opt-image"
                @tap.stop="previewImages([opt.image])"
              />
            </view>
          </view>

          <view class="rq-answer">
            <text class="mine" :class="{ ok: q.correct, bad: !q.correct }">
              我的答案：{{ answerText(q.userAnswer) }}
            </text>
            <text v-if="!q.correct" class="right">
              正确答案：{{ answerText(q.correctAnswer) }}
            </text>
          </view>
          <view v-if="q.analysis" class="rq-analysis">解析：{{ q.analysis }}</view>
          <!-- 解析图片（FR-C08） -->
          <view v-if="q.analysisImages && q.analysisImages.length" class="rq-images">
            <image
              v-for="(url, j) in q.analysisImages"
              :key="url + j"
              :src="url"
              mode="widthFix"
              class="rq-image"
              @tap="previewImages(q.analysisImages, j)"
            />
          </view>
        </view>
      </view>

      <view class="footer-btn" @tap="backToCourse">返回课程</view>

      <!-- 纠错弹层（FR-C11/FR-F12） -->
      <feedback-sheet
        :show="showFeedback"
        :question-id="feedbackQuestion && feedbackQuestion.questionId"
        :stem="feedbackQuestion ? feedbackQuestion.stem : ''"
        @close="showFeedback = false"
      />
      <!-- 笔记弹层（FR-G08） -->
      <note-sheet
        :show="showNote"
        :question-id="noteQuestion && noteQuestion.questionId"
        :stem="noteQuestion ? noteQuestion.stem : ''"
        @close="showNote = false"
      />
    </template>
  </view>
</template>

<style scoped>
.page {
  padding: 24rpx 24rpx 60rpx;
}

.loading {
  text-align: center;
  color: #7a8290;
  padding: 200rpx 0;
}

.score-card {
  background: #ffffff;
  border-radius: 24rpx;
  padding: 50rpx 32rpx;
  text-align: center;
  position: relative;
  overflow: hidden;
}

.score-card.fail {
  background: linear-gradient(180deg, #fff5f3, #ffffff 70%);
}

.score-card.pass {
  background: linear-gradient(180deg, #effcf5, #ffffff 70%);
}

.score-num {
  font-size: 100rpx;
  font-weight: 800;
  color: #26282c;
}

.score-card.pass .score-num {
  color: #17b26a;
}

.score-card.fail .score-num {
  color: #ff5b2e;
}

.score-total {
  font-size: 36rpx;
  color: #a0a6b0;
  font-weight: 500;
}

/* 分享成绩按钮（FR-K01，open-type=share 拉起转发，仅分享成绩摘要） */
.action-row {
  margin-top: 30rpx;
  display: flex;
  gap: 20rpx;
}

.share-btn {
  flex: 1;
  padding: 10rpx 0;
  font-size: 26rpx;
  color: #2f6bff;
  background: #e8efff;
  border-radius: 999rpx;
  line-height: 1.5;
}

.rank-btn {
  flex: 1;
  padding: 10rpx 0;
  font-size: 26rpx;
  color: #c07a1f;
  background: #fdf3e2;
  border-radius: 999rpx;
  line-height: 1.5;
}

.rank-btn::after {
  border: none;
}

.share-btn::after {
  border: none;
}

.score-verdict {
  margin-top: 10rpx;
  font-size: 30rpx;
  font-weight: 700;
  color: #26282c;
}

.score-pass-line {
  margin-top: 8rpx;
  color: #7a8290;
  font-size: 24rpx;
}

.auto-tag {
  position: absolute;
  top: 24rpx;
  right: -50rpx;
  transform: rotate(45deg);
  background: #ff8f1f;
  color: #ffffff;
  font-size: 20rpx;
  padding: 6rpx 60rpx;
}

.switch-tag {
  display: inline-block;
  margin-top: 14rpx;
  font-size: 22rpx;
  color: #ff5b2e;
  background: rgba(255, 255, 255, 0.16);
  border-radius: 999rpx;
  padding: 4rpx 18rpx;
}

.score-stats {
  display: flex;
  margin-top: 44rpx;
  padding-top: 30rpx;
  border-top: 1rpx solid #f2f3f6;
}

.stat {
  flex: 1;
}

.stat-num {
  font-size: 32rpx;
  font-weight: 700;
  color: #26282c;
}

.stat-num.ok {
  color: #17b26a;
}

.stat-num.err {
  color: #ff5b2e;
}

.stat-label {
  margin-top: 6rpx;
  font-size: 22rpx;
  color: #7a8290;
}

.block {
  margin-top: 24rpx;
  background: #ffffff;
  border-radius: 20rpx;
  padding: 32rpx 24rpx;
}

.block-title {
  font-size: 30rpx;
  font-weight: 700;
  color: #26282c;
  margin-bottom: 10rpx;
}

.rq {
  padding: 30rpx 0;
  border-bottom: 1rpx solid #f2f3f6;
}

.rq:last-child {
  border-bottom: none;
}

.rq-head {
  display: flex;
  align-items: center;
}

.rq-idx {
  width: 44rpx;
  height: 44rpx;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 26rpx;
  color: #ffffff;
}

.rq-idx.ok {
  background: #17b26a;
}

.rq-idx.bad {
  background: #ff5b2e;
}

.rq-type {
  margin-left: 16rpx;
  color: #2f6bff;
  background: #e8efff;
  font-size: 22rpx;
  padding: 4rpx 16rpx;
  border-radius: 999rpx;
}

.rq-score {
  margin-left: auto;
  color: #a0a6b0;
  font-size: 24rpx;
}

/* 逐题笔记入口（FR-G08） */
.rq-note {
  margin-left: 16rpx;
  color: #7a8290;
  font-size: 22rpx;
  border: 2rpx solid #e3e6eb;
  border-radius: 999rpx;
  padding: 2rpx 16rpx;
}

/* 逐题纠错入口（FR-F12） */
.rq-fb {
  margin-left: 16rpx;
  color: #7a8290;
  font-size: 22rpx;
  border: 2rpx solid #e3e6eb;
  border-radius: 999rpx;
  padding: 2rpx 16rpx;
}

.rq-stem {
  margin-top: 20rpx;
  font-size: 28rpx;
  color: #26282c;
  font-weight: 600;
  line-height: 1.6;
}

/* 题干/解析图片（FR-C08） */
.rq-images {
  margin-top: 14rpx;
  display: flex;
  flex-direction: column;
  gap: 10rpx;
}

.rq-image {
  width: 100%;
  border-radius: 12rpx;
}

/* 选项图片（FR-C08） */
.rq-opt-image {
  width: 320rpx;
  margin-top: 10rpx;
  border-radius: 10rpx;
}

.rq-opt-body {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
}

.rq-option {
  display: flex;
  align-items: center;
  margin-top: 16rpx;
  border-radius: 12rpx;
  padding: 14rpx 16rpx;
  background: #f8f9fb;
}

.rq-option.right {
  background: #e6f8ef;
}

.rq-option.wrong {
  background: #ffefeb;
}

.rq-opt-key {
  color: #7a8290;
  font-size: 24rpx;
  margin-right: 16rpx;
  flex-shrink: 0;
}

.rq-opt-content {
  font-size: 26rpx;
  color: #3d4148;
}

.rq-answer {
  margin-top: 18rpx;
  display: flex;
  flex-direction: column;
  gap: 8rpx;
  font-size: 26rpx;
}

.rq-answer .mine.ok {
  color: #17b26a;
}

.rq-answer .mine.bad {
  color: #ff5b2e;
}

.rq-answer .right {
  color: #17b26a;
}

.rq-analysis {
  margin-top: 12rpx;
  background: #f8f9fb;
  border-radius: 12rpx;
  padding: 18rpx 20rpx;
  font-size: 24rpx;
  color: #5b616b;
  line-height: 1.7;
}

.footer-btn {
  margin-top: 40rpx;
  text-align: center;
  background: #2f6bff;
  color: #ffffff;
  font-size: 32rpx;
  font-weight: 600;
  border-radius: 999rpx;
  padding: 22rpx 0;
}
</style>
