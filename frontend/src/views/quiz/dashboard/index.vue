<template>
  <div class="p-2 app-container quiz-dashboard-page">
    <el-row :gutter="12" class="stat-row">
      <el-col v-for="card in todayCards" :key="card.title" :xs="12" :sm="8" :md="6" :lg="3">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-card__body">
            <span class="stat-card__title">{{ card.title }}</span>
            <span class="stat-card__value">{{ card.value }}</span>
            <span class="stat-card__foot">{{ card.foot }}</span>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-card shadow="hover" class="panel-card">
      <template #header>
        <div class="panel-header">
          <div>
            <span class="panel-kicker">Quiz Module</span>
            <h3>运营告警</h3>
          </div>
          <span class="panel-tag">FR-AD06</span>
        </div>
      </template>
      <template v-if="alertItems.length > 0">
        <el-alert
          v-for="item in alertItems"
          :key="item.label"
          :title="item.label"
          :type="item.type"
          :description="item.description"
          show-icon
          class="alert-item"
        />
      </template>
      <el-alert v-else title="暂无告警：无支付失败、无掉单、无未完结工单" type="success" show-icon :closable="false" />
    </el-card>

    <el-card shadow="hover" class="panel-card">
      <template #header>
        <div class="panel-header">
          <div>
            <span class="panel-kicker">Quiz Module</span>
            <h3>学习与经营趋势</h3>
          </div>
          <el-radio-group v-model="trendDays" size="small" @change="loadTrend">
            <el-radio-button :value="7">近 7 天</el-radio-button>
            <el-radio-button :value="30">近 30 天</el-radio-button>
          </el-radio-group>
        </div>
      </template>
      <div ref="chartRef" class="trend-chart" />
    </el-card>

    <el-card shadow="hover" class="panel-card">
      <template #header>
        <div class="panel-header">
          <div>
            <span class="panel-kicker">Quiz Module</span>
            <h3>累计经营概览</h3>
          </div>
          <el-button :loading="loading" size="small" @click="loadAll">刷新</el-button>
        </div>
      </template>
      <el-row :gutter="12">
        <el-col v-for="card in summaryCards" :key="card.title" :xs="12" :sm="8" :md="6" :lg="4">
          <div class="summary-item">
            <span class="stat-card__title">{{ card.title }}</span>
            <span class="stat-card__value">{{ card.value }}</span>
            <span class="stat-card__foot">{{ card.foot }}</span>
          </div>
        </el-col>
      </el-row>
    </el-card>
  </div>
</template>

<script setup name="QuizDashboard" lang="ts">
import * as echarts from 'echarts';
import { computed, onBeforeUnmount, onMounted, ref, shallowRef } from 'vue';
import { getDashboardAlerts, getDashboardSummary, getDashboardToday, getDashboardTrend } from '@/api/quiz/dashboard';
import type { DashboardAlertsVO, DashboardSummaryVO, DashboardTodayVO, DashboardTrendVO } from '@/api/quiz/dashboard/types';

const loading = ref(false);
const today = ref<DashboardTodayVO>();
const summary = ref<DashboardSummaryVO>();
const alerts = ref<DashboardAlertsVO>();
const trend = ref<DashboardTrendVO[]>([]);
const trendDays = ref(7);
const chartRef = ref<HTMLDivElement>();
const chart = shallowRef<echarts.ECharts>();

// 金额：分 → 元（保留两位）
const fmtMoney = (cents?: number): string => ((cents ?? 0) / 100).toFixed(2);

// 时长：秒 → 中文
const fmtDuration = (seconds?: number): string => {
  const total = seconds ?? 0;
  if (total <= 0) {
    return '0 秒';
  }
  const h = Math.floor(total / 3600);
  const m = Math.floor((total % 3600) / 60);
  const s = total % 60;
  const parts: string[] = [];
  if (h > 0) parts.push(`${h} 小时`);
  if (m > 0) parts.push(`${m} 分`);
  if (s > 0 && h === 0) parts.push(`${s} 秒`);
  return parts.join(' ');
};

const fmtRate = (rate?: number): string => `${rate ?? 0}%`;

// 今日卡片（FR-AD01/AD02）
const todayCards = computed(() => [
  { title: '今日新增学员', value: today.value?.todayNewUsers ?? '—', foot: 'FR-AD01' },
  { title: '今日活跃学员', value: today.value?.todayActiveUsers ?? '—', foot: 'FR-AD01' },
  { title: '今日答题数', value: today.value?.todayAnswers ?? '—', foot: 'FR-AD01' },
  { title: '今日付费学员', value: today.value?.todayPaidUsers ?? '—', foot: 'FR-AD02' },
  { title: '今日课程开通', value: today.value?.todayEnrollments ?? '—', foot: 'FR-AD02' },
  { title: '今日订单数', value: today.value?.todayOrders ?? '—', foot: 'FR-AD02' },
  { title: '今日 GMV（元）', value: today.value ? fmtMoney(today.value.todayGmv) : '—', foot: 'FR-AD02' }
]);

// 累计卡片（AS01~AS06、FR-AD08）
const summaryCards = computed(() => [
  { title: '学员总数', value: summary.value?.totalUsers ?? '—', foot: 'AS01' },
  { title: '上架课程', value: summary.value?.totalCoursesOn ?? '—', foot: 'AS02' },
  { title: '已发布题目', value: summary.value?.totalQuestionsPublished ?? '—', foot: 'AS02' },
  { title: '生效授权', value: summary.value?.totalEnrollmentsActive ?? '—', foot: 'AS02' },
  { title: '累计 GMV（元）', value: summary.value ? fmtMoney(summary.value.totalGmv) : '—', foot: 'AS02' },
  { title: '待处理工单', value: summary.value?.pendingTickets ?? '—', foot: 'AD06' },
  { title: '累计答题数', value: summary.value?.totalAnswers ?? '—', foot: 'AS04' },
  { title: '答题正确率', value: summary.value ? fmtRate(summary.value.answerCorrectRate) : '—', foot: 'AS04' },
  { title: '考试次数', value: summary.value?.examAttempts ?? '—', foot: 'AS06' },
  { title: '考试通过率', value: summary.value ? fmtRate(summary.value.examPassRate) : '—', foot: 'AS06' },
  { title: '视频学习学员', value: summary.value?.videoLearners ?? '—', foot: 'AS03/AD08' },
  {
    title: '完课率 / 均观看',
    value: summary.value ? `${fmtRate(summary.value.videoCompletedRate)} / ${fmtDuration(summary.value.avgWatchSeconds)}` : '—',
    foot: 'AS03/AD08'
  }
]);

// 告警条目（FR-AD06）：仅展示非零项
const alertItems = computed(() => {
  const items: { label: string; type: 'error' | 'warning'; description: string }[] = [];
  if (alerts.value) {
    if (alerts.value.failedOrders > 0) {
      items.push({ label: `支付失败订单 ${alerts.value.failedOrders} 笔`, type: 'error', description: '存在支付失败订单，请核对渠道侧状态并跟进学员。' });
    }
    if (alerts.value.droppedOrders > 0) {
      items.push({ label: `疑似掉单 ${alerts.value.droppedOrders} 笔`, type: 'error', description: '订单待支付超过 24 小时未完成，请核对支付回调与订单状态。' });
    }
    if (alerts.value.openTickets > 0) {
      items.push({ label: `待处理售后工单 ${alerts.value.openTickets} 单`, type: 'warning', description: '学员工单待受理，请及时处理（工单页支持按状态筛选）。' });
    }
    if (alerts.value.processingTickets > 0) {
      items.push({ label: `处理中售后工单 ${alerts.value.processingTickets} 单`, type: 'warning', description: '工单处理中，请跟进完结。' });
    }
  }
  return items;
});

// 趋势图渲染（FR-AD03）
const renderChart = () => {
  if (!chartRef.value) {
    return;
  }
  if (!chart.value) {
    chart.value = echarts.init(chartRef.value);
  }
  chart.value.setOption({
    grid: { left: 48, right: 48, top: 40, bottom: 32 },
    tooltip: { trigger: 'axis' },
    legend: { data: ['新增学员', '答题数'] },
    xAxis: { type: 'category', data: trend.value.map((p) => p.date.slice(5)) },
    yAxis: [
      { type: 'value', name: '新增学员', minInterval: 1 },
      { type: 'value', name: '答题数', minInterval: 1 }
    ],
    series: [
      { name: '新增学员', type: 'bar', data: trend.value.map((p) => p.newUsers), barMaxWidth: 28 },
      { name: '答题数', type: 'line', yAxisIndex: 1, smooth: true, data: trend.value.map((p) => p.answers) }
    ]
  });
};

const resizeChart = () => chart.value?.resize();

const loadTrend = async () => {
  const res = await getDashboardTrend(trendDays.value);
  trend.value = res.data;
  renderChart();
};

const loadAll = async () => {
  loading.value = true;
  try {
    const [todayRes, summaryRes, alertsRes] = await Promise.all([
      getDashboardToday(),
      getDashboardSummary(),
      getDashboardAlerts()
    ]);
    today.value = todayRes.data;
    summary.value = summaryRes.data;
    alerts.value = alertsRes.data;
    await loadTrend();
  } finally {
    loading.value = false;
  }
};

onMounted(() => {
  loadAll();
  window.addEventListener('resize', resizeChart);
});

onBeforeUnmount(() => {
  window.removeEventListener('resize', resizeChart);
  chart.value?.dispose();
});
</script>

<style lang="scss" scoped>
.quiz-dashboard-page {
  .stat-row {
    margin-bottom: 12px;
  }

  .panel-card {
    margin-bottom: 12px;
  }

  .panel-header {
    display: flex;
    align-items: center;
    justify-content: space-between;

    .panel-kicker {
      font-size: 12px;
      letter-spacing: 0.08em;
      text-transform: uppercase;
      color: var(--el-text-color-placeholder);
    }

    h3 {
      margin: 2px 0 0;
      font-size: 16px;
      color: var(--el-text-color-primary);
    }

    .panel-tag {
      font-size: 12px;
      color: var(--el-text-color-secondary);
    }
  }

  .stat-card__body {
    display: flex;
    flex-direction: column;
    gap: 6px;
  }

  .stat-card__title {
    font-size: 13px;
    color: var(--el-text-color-secondary);
  }

  .stat-card__value {
    font-size: 24px;
    font-weight: 700;
    color: var(--el-text-color-primary);
  }

  .stat-card__foot {
    font-size: 12px;
    color: var(--el-text-color-placeholder);
  }

  .summary-item {
    display: flex;
    flex-direction: column;
    gap: 6px;
    padding: 14px 16px;
    border: 1px solid var(--el-border-color-lighter);
    border-radius: 8px;
    margin-bottom: 12px;
  }

  .alert-item + .alert-item {
    margin-top: 8px;
  }

  .trend-chart {
    width: 100%;
    height: 320px;
  }
}
</style>
