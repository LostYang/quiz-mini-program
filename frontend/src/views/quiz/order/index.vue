<template>
  <div class="p-2 app-container quiz-skeleton-page">
    <el-card shadow="hover" class="table-panel">
      <template #header>
        <div class="toolbar-shell">
          <div class="table-heading">
            <span class="panel-kicker">Quiz Module</span>
            <h3>订单管理</h3>
            <p>订单列表/详情、查单补发、对账、线下收款登记（需求 7.8 FR-AO01~AO11，无退款入口）</p>
          </div>
        </div>
      </template>
      <el-empty :image-size="120" description="页面骨架已就绪，等待后端接口 /quiz/order/** 落地后补全列表与表单。" />
    </el-card>
  </div>
</template>

<script setup name="QuizOrder" lang="ts">
// 骨架页面：第一切片仅完成课程/兑换码/授权闭环，
// 本页面对应后端接口 /quiz/order/** 尚未实现，接口落地后按 course/index.vue 模式补全。
</script>

<style lang="scss" scoped>
@use '@/assets/styles/components/page-shell' as pageShell;

@include pageShell.table-crud-page;
</style>
