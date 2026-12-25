<template>
  <div class="p-2 app-container quiz-redeem-batch-page">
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
        <el-form-item label="批次名称" prop="name">
          <el-input v-model="queryParams.name" placeholder="请输入批次名称" clearable @keyup.enter="handleQuery" />
        </el-form-item>
        <el-form-item label="绑定课程" prop="courseId">
          <el-select v-model="queryParams.courseId" placeholder="全部课程" clearable filterable>
            <el-option v-for="c in courseOptions" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="批次状态" prop="status">
          <el-select v-model="queryParams.status" placeholder="全部" clearable>
            <el-option label="进行中" value="ACTIVE" />
            <el-option label="已停用" value="DISABLED" />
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
            <span class="panel-kicker">Redeem Batch Dataset</span>
            <h3>兑换码批次</h3>
            <p>共 {{ total }} 个批次。明文码仅在生成时展示一次，请及时导出保存。</p>
          </div>
          <div class="toolbar-actions">
            <el-button v-hasPermi="['quiz:redeem:add']" type="primary" plain icon="Plus" @click="handleCreate">
              创建批次
            </el-button>
            <right-toolbar v-model:show-search="showSearch" :search="false" @query-table="getList"></right-toolbar>
          </div>
        </div>
      </template>

      <el-table v-loading="loading" border class="data-table" :data="batchList">
        <el-table-column label="批次号" align="center" prop="batchNo" width="170" />
        <el-table-column label="批次名称" align="left" prop="name" min-width="150" :show-overflow-tooltip="true" />
        <el-table-column label="绑定课程" align="left" prop="courseName" min-width="150" :show-overflow-tooltip="true" />
        <el-table-column label="兑换进度" align="center" width="130">
          <template #default="scope">
            <el-progress
              :percentage="progressOf(scope.row)"
              :stroke-width="14"
              :format="() => `${scope.row.redeemedCount || 0}/${scope.row.totalCount}`"
            />
          </template>
        </el-table-column>
        <el-table-column label="有效期" align="center" width="200">
          <template #default="scope">
            <span class="date-range-text">
              {{ parseTime(scope.row.validFrom, '{y}-{m}-{d}') || '不限' }}
              ~
              {{ parseTime(scope.row.validUntil, '{y}-{m}-{d}') || '不限' }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="发放渠道" align="center" prop="channel" width="120" :show-overflow-tooltip="true">
          <template #default="scope">
            <span>{{ scope.row.channel || '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" align="center" prop="status" width="90">
          <template #default="scope">
            <el-tag :type="scope.row.status === 'ACTIVE' ? 'success' : 'danger'">
              {{ scope.row.status === 'ACTIVE' ? '进行中' : '已停用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="创建时间" align="center" prop="createdAt" width="160">
          <template #default="scope">
            <span>{{ parseTime(scope.row.createdAt, '{y}-{m}-{d} {h}:{i}') }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" align="center" width="200" class-name="small-padding fixed-width">
          <template #default="scope">
            <el-tooltip content="查看码明细" placement="top">
              <el-button link type="primary" icon="Tickets" @click="handleViewCodes(scope.row)"></el-button>
            </el-tooltip>
            <el-tooltip content="停用批次" placement="top">
              <el-button
                v-if="scope.row.status === 'ACTIVE'"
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

    <!-- 创建批次对话框 -->
    <el-dialog
      v-model="createDialog.visible"
      title="创建兑换码批次"
      width="620px"
      append-to-body
      destroy-on-close
    >
      <el-alert
        type="warning"
        :closable="false"
        show-icon
        title="明文码仅在生成完成后展示一次，数据库仅存哈希，无法补查。请立即导出并妥善保存。"
        class="create-alert"
      />
      <el-form ref="batchFormRef" :model="form" :rules="rules" label-width="100px">
        <el-row>
          <el-col :span="24">
            <el-form-item label="批次名称" prop="name">
              <el-input v-model="form.name" placeholder="如：低压电工 12 月线下团报" maxlength="128" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="绑定课程" prop="courseId">
              <el-select v-model="form.courseId" placeholder="请选择课程（一个批次绑定一门课程）" filterable style="width: 100%">
                <el-option v-for="c in courseOptions" :key="c.id" :label="c.name" :value="c.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="生成数量" prop="totalCount">
              <el-input-number v-model="form.totalCount" :min="1" :max="5000" controls-position="right" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="码前缀" prop="prefix">
              <el-input v-model="form.prefix" placeholder="选填，≤8 位" maxlength="8" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="生效时间" prop="validFrom">
              <el-date-picker v-model="form.validFrom" type="datetime" placeholder="不填即立即生效" value-format="YYYY-MM-DD HH:mm:ss" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="失效时间" prop="validUntil">
              <el-date-picker v-model="form.validUntil" type="datetime" placeholder="不填即长期有效" value-format="YYYY-MM-DD HH:mm:ss" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="发放渠道" prop="channel">
              <el-input v-model="form.channel" placeholder="如：线下招生、企业团报、赠课（选填）" maxlength="64" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" :loading="creating" @click="submitCreate">生成兑换码</el-button>
          <el-button @click="createDialog.visible = false">取 消</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- 明文码一次性展示对话框 -->
    <el-dialog
      v-model="plainDialog.visible"
      title="兑换码已生成（仅此一次展示）"
      width="640px"
      append-to-body
      :close-on-click-modal="false"
    >
      <el-alert type="success" :closable="false" show-icon :title="`批次 ${plainBatchNo} 共生成 ${plainCodes.length} 枚兑换码`" class="create-alert" />
      <el-table :data="plainCodes" border max-height="360" class="plain-table">
        <el-table-column label="序号" type="index" width="60" align="center" />
        <el-table-column label="兑换码" prop="code" align="center">
          <template #default="scope">
            <el-text type="primary" class="code-text">{{ scope.row.code }}</el-text>
          </template>
        </el-table-column>
      </el-table>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" icon="Download" @click="handleExportPlain">导出 CSV</el-button>
          <el-button icon="DocumentCopy" @click="handleCopyPlain">复制全部</el-button>
          <el-button type="warning" plain @click="plainDialog.visible = false">我已保存，关闭</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="QuizRedeemBatch" lang="ts">
import { createBatch, disableBatch, listBatch } from '@/api/quiz/redeem';
import type { RedeemCodeBatchForm, RedeemCodeBatchQuery, RedeemCodeBatchVO, RedeemCodePlainVO } from '@/api/quiz/redeem/types';
import { listCourse } from '@/api/quiz/course';
import type { CourseQuery, CourseVO } from '@/api/quiz/course/types';
import { useLoading } from '@/hooks/async/useLoading';
import { useSearchReset } from '@/hooks/form/useSearchReset';
import { useSearchToggle } from '@/hooks/form/useSearchToggle';
import modal from '@/plugins/modal';
import { parseTime } from '@/utils/ruoyi';

const router = useRouter();

const batchList = ref<RedeemCodeBatchVO[]>([]);
const courseOptions = ref<CourseVO[]>([]);
const { loading, withLoading } = useLoading(true);
const { showSearch } = useSearchToggle();
const total = ref(0);

const queryFormRef = ref<ElFormInstance>();
const batchFormRef = ref<ElFormInstance>();
const creating = ref(false);

const initFormData: RedeemCodeBatchForm = {
  id: undefined,
  name: '',
  courseId: undefined,
  codeType: 'SINGLE',
  totalCount: 100,
  prefix: '',
  validFrom: '',
  validUntil: '',
  channel: ''
};
const data = reactive<PageData<RedeemCodeBatchForm, RedeemCodeBatchQuery>>({
  form: { ...initFormData },
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    name: '',
    courseId: undefined,
    status: ''
  },
  rules: {
    name: [{ required: true, message: '批次名称不能为空', trigger: 'blur' }],
    courseId: [{ required: true, message: '绑定课程不能为空', trigger: 'change' }],
    totalCount: [{ required: true, message: '生成数量不能为空', trigger: 'blur' }]
  }
});

const { queryParams, form, rules } = toRefs(data);

const createDialog = reactive({ visible: false, title: '创建兑换码批次' });
const plainDialog = reactive({ visible: false });
const plainCodes = ref<RedeemCodePlainVO[]>([]);
const plainBatchNo = ref('');

/** 兑换进度百分比（无总数时显示 0） */
const progressOf = (row: RedeemCodeBatchVO) => {
  if (!row.totalCount) return 0;
  return Math.round(((row.redeemedCount || 0) / row.totalCount) * 100);
};

/** 查询批次列表 */
const getList = async () => {
  await withLoading(async () => {
    const res = await listBatch(queryParams.value);
    batchList.value = res.data?.rows || [];
    total.value = res.data?.total || 0;
  });
};
/** 查询课程下拉（含下架课程，供历史批次筛选） */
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
/** 打开创建对话框 */
const handleCreate = () => {
  Object.assign(form.value, initFormData);
  createDialog.visible = true;
};
/** 提交创建（一次性返回明文码） */
const submitCreate = () => {
  batchFormRef.value?.validate(async (valid: boolean) => {
    if (valid) {
      creating.value = true;
      try {
        const res = await createBatch(form.value);
        plainCodes.value = res.data || [];
        plainBatchNo.value = plainCodes.value[0]?.batchNo || '';
        createDialog.visible = false;
        plainDialog.visible = true;
        await getList();
      } finally {
        creating.value = false;
      }
    }
  });
};
/** 导出明文码 CSV */
const handleExportPlain = () => {
  const header = '批次号,兑换码,生成时间\n';
  const rows = plainCodes.value.map((p) => `${p.batchNo},${p.code},${parseTime(new Date(), '{y}-{m}-{d} {h}:{i}:{s}')}`).join('\n');
  const blob = new Blob(['\uFEFF' + header + rows], { type: 'text/csv;charset=utf-8' });
  const link = document.createElement('a');
  link.href = URL.createObjectURL(blob);
  link.download = `兑换码_${plainBatchNo.value}.csv`;
  link.click();
  URL.revokeObjectURL(link.href);
};
/** 复制全部明文码 */
const handleCopyPlain = async () => {
  const text = plainCodes.value.map((p) => p.code).join('\n');
  await navigator.clipboard.writeText(text);
  modal.msgSuccess(`已复制 ${plainCodes.value.length} 枚兑换码`);
};
/** 停用批次 */
const handleDisable = async (row: RedeemCodeBatchVO) => {
  await modal.confirm(
    `确认停用批次「${row.name}」？停用后其下 ${row.totalCount - (row.redeemedCount || 0)} 枚未使用码立即不可兑换，已兑换记录不受影响。`
  );
  await disableBatch(row.id);
  modal.msgSuccess('批次已停用');
  await getList();
};
/** 跳转码明细（携带批次过滤） */
const handleViewCodes = (row: RedeemCodeBatchVO) => {
  router.push({ path: '/quiz/redeem/code', query: { batchId: String(row.id) } });
};

onMounted(() => {
  getList();
  getCourseOptions();
});
</script>

<style lang="scss" scoped>
@use '@/assets/styles/components/page-shell' as pageShell;

@include pageShell.table-crud-page;

.create-alert {
  margin-bottom: 16px;
}

.plain-table {
  margin-top: 8px;
}

.code-text {
  font-family: 'JetBrains Mono', Consolas, monospace;
  font-weight: 600;
  letter-spacing: 1px;
}

.date-range-text {
  font-size: 12px;
  color: var(--el-text-color-secondary);
}
</style>
