<template>
  <div class="p-2 app-container quiz-feedback-page">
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
        <el-form-item label="处理状态" prop="status">
          <el-select v-model="queryParams.status" placeholder="全部" clearable style="width: 140px">
            <el-option label="处理中" value="PENDING" />
            <el-option label="已采纳" value="ACCEPTED" />
            <el-option label="未采纳" value="REJECTED" />
            <el-option label="已关闭" value="CLOSED" />
          </el-select>
        </el-form-item>
        <el-form-item label="纠错类型" prop="type">
          <el-select v-model="queryParams.type" placeholder="全部" clearable style="width: 140px">
            <el-option v-for="t in FEEDBACK_TYPE_OPTIONS" :key="t.value" :label="t.label" :value="t.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="所属题库" prop="bankId">
          <el-select v-model="queryParams.bankId" placeholder="全部题库" clearable filterable style="width: 200px">
            <el-option v-for="b in bankOptions" :key="b.id" :label="b.name" :value="b.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="学员ID" prop="userId">
          <el-input v-model="queryParams.userId" placeholder="请输入学员ID" clearable style="width: 140px" @keyup.enter="handleQuery" />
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
            <span class="panel-kicker">Feedback Ticket Dataset</span>
            <h3>纠错工单列表</h3>
            <p>共 {{ total }} 条纠错工单（处理中优先）。处理后回复将同步至学员端「我的纠错」。</p>
          </div>
          <div class="toolbar-actions">
            <right-toolbar v-model:show-search="showSearch" :search="false" @query-table="getList"></right-toolbar>
          </div>
        </div>
      </template>

      <el-table v-loading="loading" border class="data-table" :data="feedbackList">
        <el-table-column label="ID" align="center" prop="id" width="80" />
        <el-table-column label="学员" align="left" width="110" :show-overflow-tooltip="true">
          <template #default="scope">
            <span>{{ scope.row.userNickname || `ID:${scope.row.userId}` }}</span>
          </template>
        </el-table-column>
        <el-table-column label="题库" align="left" prop="bankName" min-width="120" :show-overflow-tooltip="true">
          <template #default="scope">
            <span>{{ scope.row.bankName || '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="题目" align="left" min-width="180" :show-overflow-tooltip="true">
          <template #default="scope">
            <span>{{ scope.row.questionStem || `题目ID:${scope.row.questionId}` }}</span>
          </template>
        </el-table-column>
        <el-table-column label="类型" align="center" width="100">
          <template #default="scope">
            <el-tag effect="plain">{{ feedbackTypeLabel(scope.row.type) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" align="center" width="90">
          <template #default="scope">
            <el-tag :type="feedbackStatusTagType(scope.row.status)">{{ feedbackStatusLabel(scope.row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="问题描述" align="left" min-width="180" :show-overflow-tooltip="true">
          <template #default="scope">
            <span>{{ scope.row.content }}</span>
          </template>
        </el-table-column>
        <el-table-column label="处理回复" align="left" min-width="140" :show-overflow-tooltip="true">
          <template #default="scope">
            <span>{{ scope.row.reply || '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="提交时间" align="center" width="160">
          <template #default="scope">
            <span>{{ parseTime(scope.row.createdAt, '{y}-{m}-{d} {h}:{i}') || '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" align="center" width="90" class-name="small-padding fixed-width">
          <template #default="scope">
            <el-tooltip content="处理工单" placement="top">
              <el-button v-hasPermi="['quiz:feedback:edit']" link type="primary" icon="Edit" @click="openHandle(scope.row)"></el-button>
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

    <!-- 处理工单对话框（FR-AQ10：状态 + 回复，学员端可见） -->
    <el-dialog v-model="handleDialog.visible" title="处理纠错工单" width="640px" append-to-body destroy-on-close>
      <el-descriptions v-if="handleDialog.record" :column="2" border size="small">
        <el-descriptions-item label="学员">{{ handleDialog.record.userNickname || `ID:${handleDialog.record.userId}` }}</el-descriptions-item>
        <el-descriptions-item label="题库">{{ handleDialog.record.bankName || '—' }}</el-descriptions-item>
        <el-descriptions-item label="纠错类型">{{ feedbackTypeLabel(handleDialog.record.type) }}</el-descriptions-item>
        <el-descriptions-item label="当前状态">
          <el-tag :type="feedbackStatusTagType(handleDialog.record.status)">{{ feedbackStatusLabel(handleDialog.record.status) }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="题目" :span="2">{{ handleDialog.record.questionStem || `题目ID:${handleDialog.record.questionId}` }}</el-descriptions-item>
        <el-descriptions-item label="问题描述" :span="2">{{ handleDialog.record.content }}</el-descriptions-item>
      </el-descriptions>
      <el-form ref="handleFormRef" :model="handleForm" :rules="handleRules" label-width="90px" class="handle-form">
        <el-form-item label="处理结果" prop="status">
          <el-radio-group v-model="handleForm.status">
            <el-radio v-for="o in FEEDBACK_HANDLE_OPTIONS" :key="o.value" :value="o.value">{{ o.label }}</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="回复学员" prop="reply">
          <el-input
            v-model="handleForm.reply"
            type="textarea"
            :rows="4"
            maxlength="1000"
            show-word-limit
            placeholder="回复将展示在学员端「我的纠错」中，如：已核实并修正答案，感谢反馈"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="cancelHandle">取 消</el-button>
          <el-button type="primary" :loading="handleDialog.loading" @click="submitHandle">确 定</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="QuizFeedback" lang="ts">
import { handleFeedback, listFeedback } from '@/api/quiz/feedback';
import type { QuestionFeedbackHandleForm, QuestionFeedbackQuery, QuestionFeedbackVO } from '@/api/quiz/feedback/types';
import {
  FEEDBACK_HANDLE_OPTIONS,
  FEEDBACK_TYPE_OPTIONS,
  feedbackStatusLabel,
  feedbackStatusTagType,
  feedbackTypeLabel
} from '@/api/quiz/feedback/types';
import { listQuestionBank } from '@/api/quiz/questionBank';
import type { QuestionBankVO } from '@/api/quiz/questionBank/types';
import { useLoading } from '@/hooks/async/useLoading';
import { useSearchReset } from '@/hooks/form/useSearchReset';
import { useSearchToggle } from '@/hooks/form/useSearchToggle';
import modal from '@/plugins/modal';
import { parseTime } from '@/utils/ruoyi';

const feedbackList = ref<QuestionFeedbackVO[]>([]);
const bankOptions = ref<QuestionBankVO[]>([]);
const { loading, withLoading } = useLoading(true);
const { showSearch } = useSearchToggle();
const total = ref(0);

const queryFormRef = ref<ElFormInstance>();
const queryParams = ref<QuestionFeedbackQuery>({
  pageNum: 1,
  pageSize: 10,
  status: undefined,
  type: undefined,
  bankId: undefined,
  userId: undefined
});

/** 查询纠错工单列表 */
const getList = async () => {
  await withLoading(async () => {
    const res = await listFeedback(queryParams.value);
    feedbackList.value = res.data?.rows || [];
    total.value = res.data?.total || 0;
  });
};
/** 查询题库下拉（按题库筛选） */
const getBankOptions = async () => {
  const res = await listQuestionBank({ pageNum: 1, pageSize: 200 });
  bankOptions.value = res.data?.rows || [];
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

/** 处理工单弹窗 */
const handleFormRef = ref<ElFormInstance>();
const handleDialog = reactive<{
  visible: boolean;
  loading: boolean;
  record: QuestionFeedbackVO | null;
}>({ visible: false, loading: false, record: null });
const handleForm = ref<QuestionFeedbackHandleForm>({ id: '', status: 'ACCEPTED', reply: '' });
const handleRules = {
  status: [{ required: true, message: '请选择处理结果', trigger: 'change' }]
};

const openHandle = (row: QuestionFeedbackVO) => {
  handleDialog.record = row;
  handleForm.value = { id: row.id, status: 'ACCEPTED', reply: row.reply || '' };
  handleDialog.visible = true;
};
const cancelHandle = () => {
  handleDialog.visible = false;
};
/** 提交处理结果（更新状态与回复） */
const submitHandle = async () => {
  await handleFormRef.value?.validate();
  handleDialog.loading = true;
  try {
    await handleFeedback(handleForm.value);
    modal.msgSuccess('处理完成');
    handleDialog.visible = false;
    getList();
  } finally {
    handleDialog.loading = false;
  }
};

onMounted(() => {
  getList();
  getBankOptions();
});
</script>

<style lang="scss" scoped>
@use '@/assets/styles/components/page-shell' as pageShell;

@include pageShell.table-crud-page;

.handle-form {
  margin-top: 16px;
}
</style>
