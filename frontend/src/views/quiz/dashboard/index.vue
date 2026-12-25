<template>
  <div class="p-2 app-container quiz-dashboard-page">
    <el-row :gutter="12" class="stat-row">
      <el-col v-for="card in statCards" :key="card.title" :xs="12" :sm="8" :md="6" :lg="4">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-card__body">
            <span class="stat-card__title">{{ card.title }}</span>
            <span class="stat-card__value">{{ card.value }}</span>
            <span class="stat-card__foot">{{ card.foot }}</span>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-card shadow="hover" class="table-panel">
      <template #header>
        <div class="toolbar-shell">
          <div class="table-heading">
            <span class="panel-kicker">Quiz Module</span>
            <h3>数据看板</h3>
            <p>今日新增学员、活跃、答题量、开通数、GMV、告警与 7/30 天趋势（需求 7.1 FR-AD01~AD09）</p>
          </div>
        </div>
      </template>
      <el-empty :image-size="120" description="看板统计接口 /quiz/dashboard/** 尚未实现，第一切片优先完成兑换码闭环。" />
    </el-card>
  </div>
</template>

<script setup name="QuizDashboard" lang="ts">
// 骨架页面：统计卡占位。后端 /quiz/dashboard/** 落地后接入真实数据（今日学员/订单/GMV/告警）。
const statCards = [
  { title: '今日新增学员', value: '—', foot: 'FR-AD01' },
  { title: '今日活跃学员', value: '—', foot: 'FR-AD01' },
  { title: '今日答题数', value: '—', foot: 'FR-AD01' },
  { title: '今日课程开通', value: '—', foot: 'FR-AD02' },
  { title: '今日订单数', value: '—', foot: 'FR-AD02' },
  { title: '今日 GMV', value: '—', foot: 'FR-AD02' }
];
</script>

<style lang="scss" scoped>
@use '@/assets/styles/components/page-shell' as pageShell;

@include pageShell.table-crud-page;

.stat-row {
  margin-bottom: 4px;
}

.stat-card {
  &__body {
    display: flex;
    flex-direction: column;
    gap: 6px;
  }

  &__title {
    font-size: 13px;
    color: var(--el-text-color-secondary);
  }

  &__value {
    font-size: 26px;
    font-weight: 700;
    color: var(--el-text-color-primary);
  }

  &__foot {
    font-size: 12px;
    color: var(--el-text-color-placeholder);
  }
}
</style>
