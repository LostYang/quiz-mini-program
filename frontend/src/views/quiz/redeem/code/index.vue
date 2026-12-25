<template>
  <div class="p-2 app-container quiz-redeem-code-page">
    <el-card shadow="hover" class="search-panel" :class="{ 'is-collapsed': !showSearch }">
      <template #header>
        <div class="panel-heading search-panel-toggle" @click.stop="showSearch = !showSearch">
          <div>
            <span class="panel-kicker">Search Filters</span>
            <h3>筛选条件</h3>
          </div>
        </div>
      </template>
      <el-form ref="queryFormRef" :model="queryParams" :inline="true" class="query-form">
        <el-form-item label="所属批次" prop="batchId">
          <el-select v-model="queryParams.batchId" placeholder="全部批次" clearable filterable>
            <el-option v-for="b in batchOptions" :key="b.id" :label="`${b.batchNo}（${b.name}）`" :value="b.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="绑定课程" prop="courseId">
          <el-select v-model="queryParams.courseId" placeholder="全部课程" clearable filterable>
            <el-option v-for="c in courseOptions" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="码状态" prop="status">
          <el-select v-model="queryParams.status" placeholder="全部状态" clearable>
            <el-option label="未使用" value="UNUSED" />
            <el-option label="已兑换" value="REDEEMED" />
            <el-option label="已作废" value="DISABLED" />
            <el-option label="已过期" value="EXPIRED" />
          </el-select>
        </el-form-item>
        <el-form-item label="码尾号" prop="codeSuffix">
          <el-input v-model="queryParams.codeSuffix" placeholder="如 8F3K" clearable style="width: 140px" @keyup.enter="handleQuery" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
          <el-button icon="Refresh" @click="resetQuery">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card shadow="hover" class="table-panel">
      <template #header>
        <div class="toolbar-shell">
          <div class="table-heading">
            <span class="panel-kicker">Redeem Code Dataset</span>
            <h3>兑换码明细</h3>
            <p>共 {{ total }} 枚码。明文不可查询，仅展示尾号；已兑换码不可删除。</p>
          </div>
          <div class="toolbar-actions">
            <right-toolbar v-model:show-search="showSearch" :search="false" @query-table="getList"></right-toolbar>
          </div>
        </div>
      </template>

      <el-table v-loading="loading" border class="data-table" :data="codeList">
        <el-table-column label="所属批次" align="center" prop="batchNo" width="170" />
        <el-table-column label="尾号" align="center" prop="codeSuffix" width="90">
          <template #default="scope">
            <el-text class="code-text">****{{ scope.row.codeSuffix }}</el-text>
          </template>
        </el-table-column>
        <el-table-column label="绑定课程" align="left" prop="courseName" min-width="150" :show-overflow-tooltip="true" />
        <el-table-column label="状态" align="center" prop="status" width="90">
          <template #default="scope">
            <el-tag :type="statusTagType(scope.row.status)">{{ statusText(scope.row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="核销学员" align="center" prop="redeemedNickname" width="120">
          <template #default="scope">
            <span>{{ scope.row.status === 'REDEEMED' ? scope.row.redeemedNickname || `ID ${scope.row.redeemedBy}` : '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="核销时间" align="center" prop="redeemedAt" width="160">
          <template #default="scope">
            <span>{{ scope.row.redeemedAt ? parseTime(scope.row.redeemedAt, '{y}-{m}-{d} {h}:{i}') : '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="失败次数" align="center" prop="failCount" width="85">
          <template #default="scope">
            <el-text :type="(scope.row.failCount || 0) >= 5 ? 'danger' : ''">{{ scope.row.failCount || 0 }}</el-text>
          </template>
        </el-table-column>
        <el-table-column label="作废原因" align="center" prop="disabledReason" width="130" :show-overflow-tooltip="true">
          <template #default="scope">
            <span>{{ scope.row.disabledReason || '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" align="center" width="100" class-name="small-padding fixed-width">
          <template #default="scope">
            <el-tooltip content="作废（仅未使用）" placement="top">
              <el-button
                v-if="scope.row.status === 'UNUSED'"
                v-hasPermi="['quiz:redeem:disable']"
                link
                type="danger"
                icon="CircleClose"
                @click="handleDisable(scope.row)"
              ></el-button>
            </el-tooltip>
          </template>
        </el-table-column>
      </el-table>

      <pagination
        v-show="total > 0"
        v-model:page="queryParams.pageNum"
        v-model:limit="queryParams.pageSize"
        :total="total"
        @pagination="getList"
      />
    </el-card>
  </div>
</template>

<script setup name="QuizRedeemCode" lang="ts">
import { disableCode, listCode, listBatch } from '@/api/quiz/redeem';
import type { RedeemCodeBatchVO, RedeemCodeQuery, RedeemCodeVO } from '@/api/quiz/redeem/types';
import { listCourse } from '@/api/quiz/course';
import type { CourseQuery, CourseVO } from '@/api/quiz/course/types';
import { useLoading } from '@/hooks/async/useLoading';
import { useSearchReset } from '@/hooks/form/useSearchReset';
import { useSearchToggle } from '@/hooks/form/useSearchToggle';
import modal from '@/plugins/modal';
import { parseTime } from '@/utils/ruoyi';

const route = useRoute();

const codeList = ref<RedeemCodeVO[]>([]);
const batchOptions = ref<RedeemCodeBatchVO[]>([]);
const courseOptions = ref<CourseVO[]>([]);
const { loading, withLoading } = useLoading(true);
const { showSearch } = useSearchToggle();
const total = ref(0);

const queryFormRef = ref<ElFormInstance>();

const data = reactive<PageData<any, RedeemCodeQuery>>({
  form: {},
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    batchId: undefined,
    courseId: undefined,
    status: '',
    codeSuffix: '',
    redeemedBy: undefined
  },
  rules: {}
});

const { queryParams } = toRefs(data);

const statusText = (status: string) => {
  const map: Record<string, string> = {
    UNUSED: '未使用',
    LOCKED: '兑换中',
    REDEEMED: '已兑换',
    DISABLED: '已作废',
    EXPIRED: '已过期'
  };
  return map[status] || status;
};
const statusTagType = (status: string) => {
  const map: Record<string, string> = {
    UNUSED: 'primary',
    LOCKED: 'warning',
    REDEEMED: 'success',
    DISABLED: 'danger',
    EXPIRED: 'info'
  };
  return map[status] || 'info';
};

/** 查询码列表 */
const getList = async () => {
  await withLoading(async () => {
    const res = await listCode(queryParams.value);
    codeList.value = res.data?.rows || [];
    total.value = res.data?.total || 0;
  });
};
/** 查询批次下拉 */
const getBatchOptions = async () => {
  const res = await listBatch({ pageNum: 1, pageSize: 200 } as any);
  batchOptions.value = res.data?.rows || [];
};
/** 查询课程下拉 */
const getCourseOptions = async () => {
  const res = await listCourse({ pageNum: 1, pageSize: 500 } as CourseQuery);
  courseOptions.value = res.data?.rows || [];
};
/** 搜索按钮操作 */
const handleQuery = () => {
  queryParams.value.pageNum = 1;
  getList();
};
const { resetQuery } = useSearchReset({
  queryFormRef,
  queryParams,
  pageNumKey: 'pageNum',
  afterReset: () => {
    handleQuery();
  }
});
/** 作废单个兑换码（弹窗填写原因） */
const handleDisable = async (row: RedeemCodeVO) => {
  try {
    const { value: reason } = await modal.prompt(`确认作废尾号 ****${row.codeSuffix} 的兑换码？作废后不可恢复。可填写作废原因：`);
    await disableCode(row.id, reason || '管理员作废');
    modal.msgSuccess('已作废');
    await getList();
  } catch {
    // 用户取消
  }
};

onMounted(() => {
  // 支持从批次页跳转携带 batchId
  const batchId = route.query.batchId as string;
  if (batchId) {
    queryParams.value.batchId = batchId;
  }
  getList();
  getBatchOptions();
  getCourseOptions();
});
</script>

<style lang="scss" scoped>
@use '@/assets/styles/components/page-shell' as pageShell;

@include pageShell.table-crud-page;

.code-text {
  font-family: 'JetBrains Mono', Consolas, monospace;
  font-weight: 600;
  letter-spacing: 1px;
}
</style>
