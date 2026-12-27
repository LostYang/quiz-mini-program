<template>
  <div class="p-2 app-container quiz-aftersales-page">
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
        <el-form-item label="工单号" prop="ticketNo">
          <el-input v-model="queryParams.ticketNo" placeholder="请输入工单号" clearable @keyup.enter="handleQuery" />
        </el-form-item>
        <el-form-item label="类型" prop="type">
          <el-select v-model="queryParams.type" placeholder="全部类型" clearable>
            <el-option v-for="t in typeOptions" :key="t.value" :label="t.label" :value="t.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-select v-model="queryParams.status" placeholder="全部状态" clearable>
            <el-option v-for="s in statusOptions" :key="s.value" :label="s.label" :value="s.value" />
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
            <span class="panel-kicker">After Sales Dataset</span>
            <h3>售后工单</h3>
            <p>共 {{ total }} 条工单。处理方式：技术修复/补发授权/内容更正并回复学员；不提供退款（需求 7.8 FR-AO04~05）。</p>
          </div>
          <div class="toolbar-actions">
            <right-toolbar v-model:show-search="showSearch" :search="false" @query-table="getList"></right-toolbar>
          </div>
        </div>
      </template>

      <el-table v-loading="loading" border class="data-table" :data="ticketList">
        <el-table-column label="工单号" align="left" prop="ticketNo" width="180" :show-overflow-tooltip="true" />
        <el-table-column label="学员" align="left" width="130" :show-overflow-tooltip="true">
          <template #default="scope">
            <span>{{ scope.row.nickname || `ID ${scope.row.userId}` }}</span>
          </template>
        </el-table-column>
        <el-table-column label="课程" align="left" prop="courseName" min-width="150" :show-overflow-tooltip="true">
          <template #default="scope">
            <span>{{ scope.row.courseName || '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="类型" align="center" prop="type" width="110">
          <template #default="scope">
            <el-tag :type="typeTagType(scope.row.type)" effect="plain">{{ typeText(scope.row.type) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="问题描述" align="left" prop="content" min-width="200" :show-overflow-tooltip="true" />
        <el-table-column label="状态" align="center" prop="status" width="90">
          <template #default="scope">
            <el-tag :type="statusTagType(scope.row.status)">{{ statusText(scope.row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="客服回复" align="left" prop="reply" min-width="160" :show-overflow-tooltip="true">
          <template #default="scope">
            <span>{{ scope.row.reply || '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="提交时间" align="center" prop="createdAt" width="160">
          <template #default="scope">
            <span>{{ parseTime(scope.row.createdAt, '{y}-{m}-{d} {h}:{i}') || '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" align="center" width="90" class-name="small-padding fixed-width">
          <template #default="scope">
            <el-tooltip :content="scope.row.status === 'OPEN' ? '受理并处理工单' : '回复并完结工单'" placement="top">
              <el-button
                v-if="scope.row.status === 'OPEN' || scope.row.status === 'PROCESSING'"
                v-hasPermi="['quiz:afterSales:process']"
                link
                type="primary"
                icon="ChatDotRound"
                @click="handleProcess(scope.row)"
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

    <!-- 工单处理对话框 -->
    <el-dialog v-model="processDialog.visible" title="处理售后工单" width="620px" append-to-body destroy-on-close>
      <el-alert
        type="warning"
        :closable="false"
        show-icon
        title="售后仅处理技术修复、补发授权、内容更正；课程为虚拟内容，不提供退款。回复内容将展示给学员。"
        class="process-alert"
      />
      <el-descriptions :column="2" border class="process-desc">
        <el-descriptions-item label="工单号">{{ processForm.ticketNo }}</el-descriptions-item>
        <el-descriptions-item label="学员">{{ processForm.userDesc }}</el-descriptions-item>
        <el-descriptions-item label="类型">{{ typeText(processForm.type) }}</el-descriptions-item>
        <el-descriptions-item label="课程">{{ processForm.courseName || '—' }}</el-descriptions-item>
        <el-descriptions-item label="提交时间" :span="2">
          {{ parseTime(processForm.createdAt, '{y}-{m}-{d} {h}:{i}') || '—' }}
        </el-descriptions-item>
        <el-descriptions-item label="问题描述" :span="2">{{ processForm.content }}</el-descriptions-item>
      </el-descriptions>
      <el-form ref="processFormRef" :model="processForm" :rules="processRules" label-width="90px">
        <el-form-item label="处理动作" prop="action">
          <el-radio-group v-model="processForm.action">
            <el-radio v-for="a in actionOptions" :key="a.value" :value="a.value">{{ a.label }}</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="处理回复" prop="reply">
          <el-input
            v-model="processForm.reply"
            type="textarea"
            :rows="4"
            placeholder="必填，将回复给学员；请说明处理结果（如已修复/已补发授权/已更正内容）"
            maxlength="1000"
            show-word-limit
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="submitProcess">提交处理</el-button>
          <el-button @click="processDialog.visible = false">取 消</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="QuizAfterSales" lang="ts">
import { listAfterSales, processAfterSales } from '@/api/quiz/afterSales';
import type { AfterSalesQuery, AfterSalesVO } from '@/api/quiz/afterSales/types';
import { useLoading } from '@/hooks/async/useLoading';
import { useSearchReset } from '@/hooks/form/useSearchReset';
import { useSearchToggle } from '@/hooks/form/useSearchToggle';
import modal from '@/plugins/modal';
import { parseTime } from '@/utils/ruoyi';

const ticketList = ref<AfterSalesVO[]>([]);
const { loading, withLoading } = useLoading(true);
const { showSearch } = useSearchToggle();
const total = ref(0);

const queryFormRef = ref<ElFormInstance>();
const processFormRef = ref<ElFormInstance>();

const typeOptions = [
  { value: 'VIDEO', label: '视频无法播放' },
  { value: 'ACCOUNT', label: '账号换绑' },
  { value: 'UNLOCKED', label: '课程未解锁' },
  { value: 'CONTENT', label: '内容错误' },
  { value: 'OTHER', label: '其他' }
];
const statusOptions = [
  { value: 'OPEN', label: '待处理' },
  { value: 'PROCESSING', label: '处理中' },
  { value: 'RESOLVED', label: '已解决' },
  { value: 'CLOSED', label: '已关闭' }
];
// 处理动作随当前状态变化：OPEN 可受理/直接完结；PROCESSING 仅可完结
const actionOptions = ref([
  { value: 'PROCESSING', label: '开始处理' },
  { value: 'RESOLVED', label: '已解决' },
  { value: 'CLOSED', label: '关闭工单' }
]);

const typeText = (type: string) => typeOptions.find((t) => t.value === type)?.label || type;
const statusText = (status: string) => statusOptions.find((s) => s.value === status)?.label || status;
const typeTagType = (type: string) => {
  const map: Record<string, string> = { VIDEO: 'warning', ACCOUNT: 'primary', UNLOCKED: 'danger', CONTENT: 'warning', OTHER: 'info' };
  return map[type] || 'info';
};
const statusTagType = (status: string) => {
  const map: Record<string, string> = { OPEN: 'danger', PROCESSING: 'warning', RESOLVED: 'success', CLOSED: 'info' };
  return map[status] || 'info';
};

const data = reactive<PageData<AfterSalesProcessForm, AfterSalesQuery>>({
  form: {} as AfterSalesProcessForm,
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    ticketNo: undefined,
    type: undefined,
    status: undefined
  },
  rules: {}
});

const { queryParams } = toRefs(data);

const processDialog = reactive({ visible: false });
const processForm = reactive({
  id: undefined as string | number | undefined,
  ticketNo: '',
  userDesc: '',
  type: '',
  courseName: '',
  createdAt: '',
  content: '',
  action: 'PROCESSING',
  reply: ''
});
const processRules = {
  action: [{ required: true, message: '处理动作不能为空', trigger: 'change' }],
  reply: [{ required: true, message: '处理回复不能为空', trigger: 'blur' }]
};

/** 查询工单列表 */
const getList = async () => {
  await withLoading(async () => {
    const res = await listAfterSales(queryParams.value);
    ticketList.value = res.data?.rows || [];
    total.value = res.data?.total || 0;
  });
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
/** 处理工单 */
const handleProcess = (row: AfterSalesVO) => {
  actionOptions.value =
    row.status === 'OPEN'
      ? [
          { value: 'PROCESSING', label: '开始处理' },
          { value: 'RESOLVED', label: '已解决' },
          { value: 'CLOSED', label: '关闭工单' }
        ]
      : [
          { value: 'RESOLVED', label: '已解决' },
          { value: 'CLOSED', label: '关闭工单' }
        ];
  Object.assign(processForm, {
    id: row.id,
    ticketNo: row.ticketNo,
    userDesc: row.nickname || `ID ${row.userId}`,
    type: row.type,
    courseName: row.courseName || '',
    createdAt: row.createdAt,
    content: row.content,
    action: row.status === 'OPEN' ? 'PROCESSING' : 'RESOLVED',
    reply: ''
  });
  processDialog.visible = true;
};
const submitProcess = () => {
  processFormRef.value?.validate(async (valid: boolean) => {
    if (valid) {
      await processAfterSales(processForm.id!, { action: processForm.action, reply: processForm.reply });
      modal.msgSuccess('处理成功');
      processDialog.visible = false;
      await getList();
    }
  });
};

onMounted(() => {
  getList();
});
</script>

<style lang="scss" scoped>
@use '@/assets/styles/components/page-shell' as pageShell;

@include pageShell.table-crud-page;

.process-alert {
  margin-bottom: 16px;
}

.process-desc {
  margin-bottom: 16px;
}
</style>
