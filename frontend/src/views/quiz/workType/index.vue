<template>
  <div class="p-2 app-container quiz-work-type-page">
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
        <el-form-item label="所属项目" prop="projectId">
          <el-select v-model="queryParams.projectId" placeholder="全部项目" clearable filterable style="width: 180px">
            <el-option v-for="p in projectOptions" :key="p.id" :label="p.name" :value="p.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="工种名称" prop="name">
          <el-input v-model="queryParams.name" placeholder="请输入工种名称" clearable @keyup.enter="handleQuery" />
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-select v-model="queryParams.status" placeholder="全部" clearable style="width: 140px">
            <el-option label="启用" value="ENABLED" />
            <el-option label="停用" value="DISABLED" />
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
            <span class="panel-kicker">Work Type Dataset</span>
            <h3>工种列表</h3>
            <p>共 {{ total }} 个工种。工种下挂科目与课程，删除前需清空下级数据。</p>
          </div>
          <div class="toolbar-actions">
            <el-button v-hasPermi="['quiz:workType:add']" type="primary" plain icon="Plus" @click="handleAdd">
              新增
            </el-button>
            <el-button
              v-hasPermi="['quiz:workType:remove']"
              type="danger"
              plain
              icon="Delete"
              :disabled="ids.length === 0"
              @click="handleDelete()"
            >
              删除
            </el-button>
            <right-toolbar v-model:show-search="showSearch" :search="false" @query-table="getList"></right-toolbar>
          </div>
        </div>
      </template>

      <el-table v-loading="loading" border class="data-table" :data="workTypeList" @selection-change="handleSelectionChange">
        <el-table-column type="selection" width="50" align="center" />
        <el-table-column label="工种名称" align="left" prop="name" min-width="150" :show-overflow-tooltip="true" />
        <el-table-column label="所属项目" align="center" width="130" :show-overflow-tooltip="true">
          <template #default="scope">
            <span>{{ projectNameMap[scope.row.projectId] || scope.row.projectName || '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="工种编码" align="center" prop="code" width="130" :show-overflow-tooltip="true" />
        <el-table-column label="简介" align="left" prop="description" min-width="200" :show-overflow-tooltip="true">
          <template #default="scope">
            <span>{{ scope.row.description || '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="排序" align="center" prop="sort" width="70" />
        <el-table-column label="状态" align="center" prop="status" width="90">
          <template #default="scope">
            <el-tag :type="scope.row.status === 'ENABLED' ? 'success' : 'info'">
              {{ scope.row.status === 'ENABLED' ? '启用' : '停用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="创建时间" align="center" prop="createdAt" width="160">
          <template #default="scope">
            <span>{{ parseTime(scope.row.createdAt, '{y}-{m}-{d} {h}:{i}') }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" align="center" width="190" class-name="small-padding fixed-width">
          <template #default="scope">
            <el-tooltip content="修改" placement="top">
              <el-button v-hasPermi="['quiz:workType:edit']" link type="primary" icon="Edit" @click="handleUpdate(scope.row)"></el-button>
            </el-tooltip>
            <el-tooltip :content="scope.row.status === 'ENABLED' ? '停用' : '启用'" placement="top">
              <el-button
                v-hasPermi="['quiz:workType:edit']"
                link
                :type="scope.row.status === 'ENABLED' ? 'danger' : 'success'"
                :icon="scope.row.status === 'ENABLED' ? 'CircleClose' : 'CircleCheck'"
                @click="handleToggleStatus(scope.row)"
              ></el-button>
            </el-tooltip>
            <el-tooltip content="删除" placement="top">
              <el-button v-hasPermi="['quiz:workType:remove']" link type="danger" icon="Delete" @click="handleDelete(scope.row)"></el-button>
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

    <!-- 添加或修改工种对话框 -->
    <el-dialog
      v-model="dialog.visible"
      :title="dialog.title"
      width="600px"
      append-to-body
      destroy-on-close
      @closed="handleDialogClosed"
    >
      <el-form ref="workTypeFormRef" :model="form" :rules="rules" label-width="90px">
        <el-row>
          <el-col :span="12">
            <el-form-item label="所属项目" prop="projectId">
              <el-select v-model="form.projectId" placeholder="请选择培训项目" filterable style="width: 100%">
                <el-option v-for="p in projectOptions" :key="p.id" :label="p.name" :value="p.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="工种名称" prop="name">
              <el-input v-model="form.name" placeholder="如：低压电工" maxlength="64" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="工种编码" prop="code">
              <el-input v-model="form.code" placeholder="如 low-voltage-01" maxlength="32" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="排序" prop="sort">
              <el-input-number v-model="form.sort" :min="0" :max="9999" controls-position="right" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="状态" prop="status">
              <el-radio-group v-model="form.status">
                <el-radio value="ENABLED">启用</el-radio>
                <el-radio value="DISABLED">停用</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="简介" prop="description">
              <el-input v-model="form.description" type="textarea" :rows="3" placeholder="请输入工种简介" maxlength="500" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="submitForm">确 定</el-button>
          <el-button @click="cancel">取 消</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="QuizWorkType" lang="ts">
import { addWorkType, changeWorkTypeStatus, delWorkType, getWorkType, listWorkType, updateWorkType } from '@/api/quiz/workType';
import type { WorkTypeForm, WorkTypeQuery, WorkTypeVO } from '@/api/quiz/workType/types';
import { listTrainingProject } from '@/api/quiz/trainingProject';
import type { TrainingProjectVO } from '@/api/quiz/trainingProject/types';
import { useLoading } from '@/hooks/async/useLoading';
import { useFormDialog } from '@/hooks/dialog/useFormDialog';
import { useSearchReset } from '@/hooks/form/useSearchReset';
import { useSearchToggle } from '@/hooks/form/useSearchToggle';
import modal from '@/plugins/modal';
import { parseTime } from '@/utils/ruoyi';

const workTypeList = ref<WorkTypeVO[]>([]);
const projectOptions = ref<TrainingProjectVO[]>([]);
/** 项目 id → 名称映射（表格展示兜底） */
const projectNameMap = computed(() => {
  const map: Record<string | number, string> = {};
  projectOptions.value.forEach((p) => {
    map[p.id] = p.name;
  });
  return map;
});
const { loading, withLoading } = useLoading(true);
const { showSearch } = useSearchToggle();
const total = ref(0);
const ids = ref<(string | number)[]>([]);

const queryFormRef = ref<ElFormInstance>();
const workTypeFormRef = ref<ElFormInstance>();

const initFormData: WorkTypeForm = {
  id: undefined,
  projectId: undefined,
  name: '',
  code: '',
  description: '',
  sort: 0,
  status: 'ENABLED'
};
const data = reactive<PageData<WorkTypeForm, WorkTypeQuery>>({
  form: { ...initFormData },
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    projectId: undefined,
    name: '',
    status: ''
  },
  rules: {
    projectId: [{ required: true, message: '所属项目不能为空', trigger: 'change' }],
    name: [{ required: true, message: '工种名称不能为空', trigger: 'blur' }],
    code: [{ required: true, message: '工种编码不能为空', trigger: 'blur' }]
  }
});

const { queryParams, form, rules } = toRefs(data);
const {
  dialog,
  resetForm: reset,
  openDialog,
  closeDialog
} = useFormDialog({
  form,
  formRef: workTypeFormRef,
  initialFormData: initFormData
});

/** 查询工种列表 */
const getList = async () => {
  await withLoading(async () => {
    const res = await listWorkType(queryParams.value);
    workTypeList.value = res.data?.rows || [];
    total.value = res.data?.total || 0;
  });
};
/** 查询培训项目下拉（含停用，编辑旧数据用） */
const getProjectOptions = async () => {
  const res = await listTrainingProject({ pageNum: 1, pageSize: 200 });
  projectOptions.value = res.data?.rows || [];
};
/** 多选框选中数据 */
const handleSelectionChange = (selection: WorkTypeVO[]) => {
  ids.value = selection.map((item) => item.id);
};
/** 取消按钮 */
const cancel = () => {
  closeDialog();
};
/** 对话框关闭后重置 */
const handleDialogClosed = () => {
  reset();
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
/** 新增按钮操作 */
const handleAdd = () => {
  openDialog('新增工种');
};
/** 修改按钮操作 */
const handleUpdate = async (row: WorkTypeVO) => {
  reset();
  const { data: detail } = await getWorkType(row.id);
  Object.assign(form.value, detail);
  dialog.value = { visible: true, title: '修改工种' };
};
/** 启用/停用 */
const handleToggleStatus = async (row: WorkTypeVO) => {
  const next = row.status === 'ENABLED' ? 'DISABLED' : 'ENABLED';
  const action = next === 'ENABLED' ? '启用' : '停用';
  await modal.confirm(`确认将工种「${row.name}」${action}？`);
  await changeWorkTypeStatus(row.id, next);
  modal.msgSuccess(`${action}成功`);
  await getList();
};
/** 删除按钮操作（行内单个删除或勾选批量删除） */
const handleDelete = async (row?: WorkTypeVO) => {
  const deleteIds = row ? [row.id] : ids.value;
  const tip = row ? `确认删除工种「${row.name}」？` : `确认删除选中的 ${deleteIds.length} 个工种？`;
  await modal.confirm(`${tip}工种下存在科目或课程时将拒绝删除。`);
  await delWorkType(deleteIds);
  modal.msgSuccess('删除成功');
  await getList();
};
/** 提交按钮 */
const submitForm = () => {
  workTypeFormRef.value?.validate(async (valid: boolean) => {
    if (valid) {
      form.value.id ? await updateWorkType(form.value) : await addWorkType(form.value);
      modal.msgSuccess('操作成功');
      closeDialog();
      await getList();
    }
  });
};

onMounted(() => {
  getList();
  getProjectOptions();
});
</script>

<style lang="scss" scoped>
@use '@/assets/styles/components/page-shell' as pageShell;

@include pageShell.table-crud-page;
</style>
