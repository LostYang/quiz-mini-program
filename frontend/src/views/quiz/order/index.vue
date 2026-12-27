<template>
  <div class="p-2 app-container quiz-order-page">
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
        <el-form-item label="订单号" prop="orderNo">
          <el-input v-model="queryParams.orderNo" placeholder="请输入订单号" clearable style="width: 190px" @keyup.enter="handleQuery" />
        </el-form-item>
        <el-form-item label="学员ID" prop="userId">
          <el-input v-model="queryParams.userId" placeholder="请输入学员ID" clearable style="width: 140px" @keyup.enter="handleQuery" />
        </el-form-item>
        <el-form-item label="所属课程" prop="courseId">
          <el-select v-model="queryParams.courseId" placeholder="全部课程" clearable filterable style="width: 200px">
            <el-option v-for="c in courseOptions" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-select v-model="queryParams.status" placeholder="全部" clearable style="width: 120px">
            <el-option v-for="s in ORDER_STATUS_OPTIONS" :key="s.value" :label="s.label" :value="s.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="渠道" prop="channel">
          <el-select v-model="queryParams.channel" placeholder="全部" clearable style="width: 120px">
            <el-option v-for="c in ORDER_CHANNEL_OPTIONS" :key="c.value" :label="c.label" :value="c.value" />
          </el-select>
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
            <span class="panel-kicker">Order Dataset</span>
            <h3>订单列表</h3>
            <p>共 {{ total }} 笔订单。支持详情/支付流水查看、对账导出与线下收款登记（无退款入口）。</p>
          </div>
          <div class="toolbar-actions">
            <el-button v-hasPermi="['quiz:order:export']" type="warning" plain icon="Download" @click="handleExport">
              导出
            </el-button>
            <right-toolbar v-model:show-search="showSearch" :search="false" @query-table="getList"></right-toolbar>
          </div>
        </div>
      </template>

      <el-table v-loading="loading" border class="data-table" :data="orderList">
        <el-table-column label="订单号" align="left" prop="orderNo" min-width="190" :show-overflow-tooltip="true" />
        <el-table-column label="学员" align="left" width="110" :show-overflow-tooltip="true">
          <template #default="scope">
            <span>{{ scope.row.userNickname || `ID:${scope.row.userId}` }}</span>
          </template>
        </el-table-column>
        <el-table-column label="课程" align="left" prop="courseName" min-width="150" :show-overflow-tooltip="true" />
        <el-table-column label="实付金额(元)" align="right" width="110">
          <template #default="scope">
            <span>￥{{ formatAmount(scope.row.amount) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" align="center" width="90">
          <template #default="scope">
            <el-tag :type="orderStatusTagType(scope.row.status)">{{ orderStatusLabel(scope.row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="渠道" align="center" width="100">
          <template #default="scope">
            <span>{{ orderChannelLabel(scope.row.channel) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="支付时间" align="center" width="160">
          <template #default="scope">
            <span>{{ parseTime(scope.row.paidAt, '{y}-{m}-{d} {h}:{i}') || '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="创建时间" align="center" width="160">
          <template #default="scope">
            <span>{{ parseTime(scope.row.createdAt, '{y}-{m}-{d} {h}:{i}') || '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" align="center" width="130" class-name="small-padding fixed-width">
          <template #default="scope">
            <el-tooltip content="详情" placement="top">
              <el-button v-hasPermi="['quiz:order:query']" link type="primary" icon="View" @click="handleDetail(scope.row)"></el-button>
            </el-tooltip>
            <el-tooltip content="线下收款登记" placement="top">
              <el-button
                v-if="canOffline(scope.row)"
                v-hasPermi="['quiz:order:confirm']"
                link
                type="warning"
                icon="Money"
                @click="handleOffline(scope.row)"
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

    <!-- 订单详情对话框（含支付流水） -->
    <el-dialog v-model="detailDialog.visible" title="订单详情" width="860px" append-to-body destroy-on-close>
      <el-descriptions v-if="detailDialog.order" :column="2" border size="small">
        <el-descriptions-item label="订单号">{{ detailDialog.order.orderNo }}</el-descriptions-item>
        <el-descriptions-item label="状态">
          <el-tag :type="orderStatusTagType(detailDialog.order.status)">{{ orderStatusLabel(detailDialog.order.status) }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="学员">{{ detailDialog.order.userNickname || '—' }}（ID: {{ detailDialog.order.userId }}）</el-descriptions-item>
        <el-descriptions-item label="课程">{{ detailDialog.order.courseName || '—' }}</el-descriptions-item>
        <el-descriptions-item label="实付金额">￥{{ formatAmount(detailDialog.order.amount) }}</el-descriptions-item>
        <el-descriptions-item label="支付渠道">{{ orderChannelLabel(detailDialog.order.channel) }}</el-descriptions-item>
        <el-descriptions-item label="支付时间">{{ parseTime(detailDialog.order.paidAt, '{y}-{m}-{d} {h}:{i}') || '—' }}</el-descriptions-item>
        <el-descriptions-item label="创建时间">{{ parseTime(detailDialog.order.createdAt, '{y}-{m}-{d} {h}:{i}') || '—' }}</el-descriptions-item>
        <el-descriptions-item label="备注" :span="2">{{ detailDialog.order.remark || '—' }}</el-descriptions-item>
      </el-descriptions>
      <h4 class="detail-section-title">支付流水</h4>
      <el-table v-if="detailDialog.payments.length > 0" border size="small" :data="detailDialog.payments">
        <el-table-column label="交易单号" prop="transactionId" min-width="190" :show-overflow-tooltip="true">
          <template #default="scope">
            <span>{{ scope.row.transactionId || '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="金额(元)" align="right" width="100">
          <template #default="scope">
            <span>￥{{ formatAmount(scope.row.amount) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="渠道" align="center" width="100">
          <template #default="scope">
            <span>{{ orderChannelLabel(scope.row.channel) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" align="center" width="90">
          <template #default="scope">
            <el-tag :type="scope.row.status === 'SUCCESS' ? 'success' : 'info'">
              {{ scope.row.status === 'SUCCESS' ? '支付成功' : '已退款' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="时间" align="center" width="160">
          <template #default="scope">
            <span>{{ parseTime(scope.row.createdAt, '{y}-{m}-{d} {h}:{i}') || '—' }}</span>
          </template>
        </el-table-column>
      </el-table>
      <el-empty v-else description="暂无支付流水" :image-size="80" />
    </el-dialog>

    <!-- 线下收款登记对话框 -->
    <el-dialog v-model="offlineDialog.visible" title="线下收款登记" width="500px" append-to-body destroy-on-close>
      <el-alert type="warning" :closable="false" show-icon class="offline-tip">
        <template #title>登记后订单将置为「已支付」并开通对应课程授权，操作不可撤销。</template>
      </el-alert>
      <el-descriptions v-if="offlineDialog.order" :column="1" border size="small" class="offline-desc">
        <el-descriptions-item label="订单号">{{ offlineDialog.order.orderNo }}</el-descriptions-item>
        <el-descriptions-item label="课程">{{ offlineDialog.order.courseName || '—' }}</el-descriptions-item>
        <el-descriptions-item label="应收金额">￥{{ formatAmount(offlineDialog.order.amount) }}</el-descriptions-item>
      </el-descriptions>
      <el-form :model="offlineForm" label-width="90px">
        <el-form-item label="收款备注">
          <el-input
            v-model="offlineForm.remark"
            type="textarea"
            :rows="3"
            maxlength="255"
            show-word-limit
            placeholder="如：现金收款 / 对公转账凭证号"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" :loading="offlineDialog.loading" @click="submitOffline">确认登记</el-button>
          <el-button @click="offlineDialog.visible = false">取 消</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="QuizOrder" lang="ts">
import { exportOrder, getOrder, listOrder, offlineOrder } from '@/api/quiz/order';
import type { OrderQuery, OrderVO, PaymentRecordVO } from '@/api/quiz/order/types';
import { ORDER_CHANNEL_OPTIONS, ORDER_STATUS_OPTIONS, formatAmount, orderChannelLabel, orderStatusTagType, orderStatusLabel } from '@/api/quiz/order/types';
import { listCourse } from '@/api/quiz/course';
import type { CourseVO } from '@/api/quiz/course/types';
import { useLoading } from '@/hooks/async/useLoading';
import { useSearchReset } from '@/hooks/form/useSearchReset';
import { useSearchToggle } from '@/hooks/form/useSearchToggle';
import modal from '@/plugins/modal';
import { parseTime } from '@/utils/ruoyi';

const orderList = ref<OrderVO[]>([]);
const courseOptions = ref<CourseVO[]>([]);
const { loading, withLoading } = useLoading(true);
const { showSearch } = useSearchToggle();
const total = ref(0);

const queryFormRef = ref<ElFormInstance>();
const queryParams = ref<OrderQuery>({
  pageNum: 1,
  pageSize: 10,
  orderNo: undefined,
  userId: undefined,
  courseId: undefined,
  status: undefined,
  channel: undefined
});

/** 查询订单列表 */
const getList = async () => {
  await withLoading(async () => {
    const res = await listOrder(queryParams.value);
    orderList.value = res.data?.rows || [];
    total.value = res.data?.total || 0;
  });
};
/** 查询课程下拉（对账筛选用） */
const getCourseOptions = async () => {
  const res = await listCourse({ pageNum: 1, pageSize: 200 });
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

/** 是否可线下收款登记：线下渠道且未支付 */
const canOffline = (row: OrderVO) => row.channel === 'OFFLINE' && (row.status === 'CREATED' || row.status === 'PENDING');

/** 订单详情（含支付流水） */
const detailDialog = reactive<{
  visible: boolean;
  order: OrderVO | null;
  payments: PaymentRecordVO[];
}>({ visible: false, order: null, payments: [] });
const handleDetail = async (row: OrderVO) => {
  const res = await getOrder(row.id);
  detailDialog.order = res.data?.order || null;
  detailDialog.payments = res.data?.payments || [];
  detailDialog.visible = true;
};

/** 线下收款登记 */
const offlineDialog = reactive<{ visible: boolean; loading: boolean; order: OrderVO | null }>({
  visible: false,
  loading: false,
  order: null
});
const offlineForm = reactive<{ remark?: string }>({ remark: undefined });
const handleOffline = (row: OrderVO) => {
  offlineDialog.order = row;
  offlineForm.remark = undefined;
  offlineDialog.visible = true;
};
const submitOffline = async () => {
  if (!offlineDialog.order) return;
  offlineDialog.loading = true;
  try {
    await offlineOrder(offlineDialog.order.id, { remark: offlineForm.remark });
    modal.msgSuccess('线下收款登记成功，已开通课程授权');
    offlineDialog.visible = false;
    await getList();
  } finally {
    offlineDialog.loading = false;
  }
};

/** 按当前筛选条件导出订单 */
const handleExport = () => {
  modal.confirm('是否确认按当前筛选条件导出订单数据？').then(() => {
    const { orderNo, userId, courseId, status, channel } = queryParams.value;
    exportOrder({ orderNo, userId, courseId, status, channel });
  });
};

onMounted(() => {
  getList();
  getCourseOptions();
});
</script>

<style lang="scss" scoped>
@use '@/assets/styles/components/page-shell' as pageShell;

@include pageShell.table-crud-page;

.detail-section-title {
  margin: 16px 0 8px;
  font-size: 14px;
  font-weight: 600;
}

.offline-tip {
  margin-bottom: 12px;
}

.offline-desc {
  margin-bottom: 12px;
}
</style>
