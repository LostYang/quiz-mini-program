<template>
  <div class="p-2 app-container quiz-reconciliation-page">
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
        <el-form-item label="对账日期" prop="dateRange">
          <el-date-picker
            v-model="queryParams.dateRange"
            type="daterange"
            value-format="YYYY-MM-DD"
            range-separator="-"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            :clearable="false"
            style="width: 260px"
          />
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
            <span class="panel-kicker">Reconciliation Dataset</span>
            <h3>按日对账单</h3>
            <p>
              共 {{ dailyList.length }} 天。口径为当日「已支付」订单（按支付时间归日）；虚拟支付金额与微信商户平台账单核对，
              兑换码/免费/手动为 0 元开通仅计单数；本产品无退款流程。
            </p>
          </div>
          <div class="toolbar-actions">
            <el-button v-hasPermi="['quiz:reconciliation:export']" type="warning" plain icon="Download" @click="handleExport">
              导出对账单
            </el-button>
            <right-toolbar v-model:show-search="showSearch" :search="false" @query-table="getList"></right-toolbar>
          </div>
        </div>
      </template>

      <el-table
        v-loading="loading"
        border
        class="data-table"
        :data="dailyList"
        show-summary
        :summary-method="summaryMethod"
      >
        <el-table-column label="日期" align="center" prop="date" width="120" fixed />
        <el-table-column label="虚拟支付单数" align="right" prop="wxpayCount" width="110" />
        <el-table-column label="虚拟支付金额(元)" align="right" width="140">
          <template #default="scope">
            <span>￥{{ formatAmount(scope.row.wxpayAmount) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="线下收款单数" align="right" prop="offlineCount" width="110" />
        <el-table-column label="线下收款金额(元)" align="right" width="140">
          <template #default="scope">
            <span>￥{{ formatAmount(scope.row.offlineAmount) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="兑换码(0元)" align="right" prop="redeemCount" width="110" />
        <el-table-column label="免费(0元)" align="right" prop="freeCount" width="100" />
        <el-table-column label="手动(0元)" align="right" prop="manualCount" width="100" />
        <el-table-column label="订单总数" align="right" prop="totalCount" width="90" />
        <el-table-column label="实付金额合计(元)" align="right" width="140">
          <template #default="scope">
            <span class="total-amount">￥{{ formatAmount(scope.row.totalAmount) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" align="center" width="100" class-name="small-padding fixed-width">
          <template #default="scope">
            <el-tooltip content="当日明细" placement="top">
              <el-button v-hasPermi="['quiz:reconciliation:query']" link type="primary" icon="View" @click="handleDetail(scope.row)"></el-button>
            </el-tooltip>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- 当日对账明细对话框（含微信交易号） -->
    <el-dialog v-model="detailDialog.visible" :title="`${detailDialog.date} 对账明细`" width="960px" append-to-body destroy-on-close>
      <el-table v-loading="detailDialog.loading" border size="small" :data="detailDialog.rows">
        <el-table-column label="订单号" align="left" prop="orderNo" min-width="180" :show-overflow-tooltip="true" />
        <el-table-column label="微信交易号" align="left" prop="transactionId" min-width="190" :show-overflow-tooltip="true">
          <template #default="scope">
            <span>{{ scope.row.transactionId || '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="学员" align="left" width="110" :show-overflow-tooltip="true">
          <template #default="scope">
            <span>{{ scope.row.userNickname || `ID:${scope.row.userId}` }}</span>
          </template>
        </el-table-column>
        <el-table-column label="课程" align="left" prop="courseName" min-width="140" :show-overflow-tooltip="true" />
        <el-table-column label="实付金额(元)" align="right" width="100">
          <template #default="scope">
            <span>￥{{ formatAmount(scope.row.amount) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="渠道" align="center" width="100">
          <template #default="scope">
            <span>{{ orderChannelLabel(scope.row.channel) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="支付时间" align="center" width="150">
          <template #default="scope">
            <span>{{ parseTime(scope.row.paidAt, '{y}-{m}-{d} {h}:{i}') || '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="备注" align="left" prop="remark" min-width="120" :show-overflow-tooltip="true" />
      </el-table>
      <pagination
        v-show="detailDialog.total > 0"
        v-model:page="detailDialog.pageNum"
        v-model:limit="detailDialog.pageSize"
        :total="detailDialog.total"
        @pagination="getDayDetail"
      />
    </el-dialog>
  </div>
</template>

<script setup name="QuizReconciliation" lang="ts">
import { dayReconciliation, exportReconciliation, summaryReconciliation } from '@/api/quiz/reconciliation';
import type { ReconciliationDailyVO, ReconciliationDetailVO } from '@/api/quiz/reconciliation/types';
import { formatAmount, orderChannelLabel } from '@/api/quiz/order/types';
import { useLoading } from '@/hooks/async/useLoading';
import { useSearchReset } from '@/hooks/form/useSearchReset';
import { useSearchToggle } from '@/hooks/form/useSearchToggle';
import modal from '@/plugins/modal';
import { parseTime } from '@/utils/ruoyi';

const dailyList = ref<ReconciliationDailyVO[]>([]);
const { loading, withLoading } = useLoading(true);
const { showSearch } = useSearchToggle();

/** 默认近 30 天 */
const defaultDateRange = (): string[] => {
  const end = new Date();
  const start = new Date();
  start.setDate(start.getDate() - 29);
  const fmt = (d: Date) => parseTime(d, '{y}-{m}-{d}') as string;
  return [fmt(start), fmt(end)];
};

const queryFormRef = ref<ElFormInstance>();
const queryParams = ref<{ dateRange: string[] | null }>({
  dateRange: defaultDateRange()
});

/** 查询按日汇总 */
const getList = async () => {
  const [beginDate, endDate] = queryParams.value.dateRange || [];
  await withLoading(async () => {
    const res = await summaryReconciliation({ beginDate, endDate });
    dailyList.value = res.data || [];
  });
};
/** 搜索按钮操作 */
const handleQuery = () => {
  getList();
};
const { resetQuery } = useSearchReset({
  queryFormRef,
  queryParams,
  afterReset: () => {
    queryParams.value.dateRange = defaultDateRange();
    handleQuery();
  }
});

/** 合计行：仅聚合数值列 */
const summaryMethod = ({ columns, data }: { columns: any[]; data: ReconciliationDailyVO[] }) => {
  return columns.map((col, index) => {
    if (index === 0) {
      return '合计';
    }
    const prop = col.property;
    if (!prop || data.length === 0) {
      return '';
    }
    const sum = data.reduce((acc, row) => acc + ((row as any)[prop] || 0), 0);
    if (prop === 'wxpayAmount' || prop === 'offlineAmount' || prop === 'totalAmount') {
      return `￥${formatAmount(sum)}`;
    }
    if (prop === 'wxpayCount' || prop === 'offlineCount' || prop === 'redeemCount' || prop === 'freeCount' || prop === 'manualCount' || prop === 'totalCount') {
      return String(sum);
    }
    return '';
  });
};

/** 当日对账明细（分页） */
const detailDialog = reactive<{
  visible: boolean;
  loading: boolean;
  date: string;
  rows: ReconciliationDetailVO[];
  total: number;
  pageNum: number;
  pageSize: number;
}>({
  visible: false,
  loading: false,
  date: '',
  rows: [],
  total: 0,
  pageNum: 1,
  pageSize: 10
});
const handleDetail = (row: ReconciliationDailyVO) => {
  detailDialog.date = row.date;
  detailDialog.pageNum = 1;
  detailDialog.rows = [];
  detailDialog.total = 0;
  detailDialog.visible = true;
  getDayDetail();
};
const getDayDetail = async () => {
  detailDialog.loading = true;
  try {
    const res = await dayReconciliation(detailDialog.date, {
      pageNum: detailDialog.pageNum,
      pageSize: detailDialog.pageSize
    });
    detailDialog.rows = res.data?.rows || [];
    detailDialog.total = res.data?.total || 0;
  } finally {
    detailDialog.loading = false;
  }
};

/** 按当前日期范围导出对账单（含微信交易号，与虚拟支付账单核对） */
const handleExport = () => {
  modal.confirm('是否确认按当前日期范围导出对账单明细（含微信交易号）？').then(() => {
    const [beginDate, endDate] = queryParams.value.dateRange || [];
    exportReconciliation({ beginDate, endDate });
  });
};

onMounted(() => {
  getList();
});
</script>

<style lang="scss" scoped>
@use '@/assets/styles/components/page-shell' as pageShell;

@include pageShell.table-crud-page;

.total-amount {
  font-weight: 600;
}
</style>
