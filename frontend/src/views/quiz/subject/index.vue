<template>
  <div class="p-2 app-container quiz-subject-page">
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
        <el-form-item label="所属工种" prop="workTypeId">
          <el-select v-model="queryParams.workTypeId" placeholder="全部工种" clearable filterable style="width: 200px">
            <el-option v-for="wt in workTypeOptions" :key="wt.id" :label="wt.name" :value="wt.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="科目名称" prop="name">
          <el-input v-model="queryParams.name" placeholder="请输入科目名称" clearable @keyup.enter="handleQuery" />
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
            <span class="panel-kicker">Subject Dataset</span>
            <h3>科目列表</h3>
            <p>共 {{ total }} 个科目。科目下挂题库（理论科目）或课程（实操科目）。</p>
          </div>
          <div class="toolbar-actions">
            <el-button v-hasPermi="['quiz:subject:add']" type="primary" plain icon="Plus" @click="handleAdd">
              新增
            </el-button>
            <el-button
              v-hasPermi="['quiz:subject:remove']"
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

      <el-table v-loading="loading" border class="data-table" :data="subjectList" @selection-change="handleSelectionChange">
        <el-table-column type="selection" width="50" align="center" />
        <el-table-column label="科目名称" align="left" prop="name" min-width="170" :show-overflow-tooltip="true" />
        <el-table-column label="所属工种" align="center" width="140" :show-overflow-tooltip="true">
          <template #default="scope">
            <span>{{ workTypeNameMap[scope.row.workTypeId] || scope.row.workTypeId }}</span>
          </template>
        </el-table-column>
        <el-table-column label="科目编码" align="center" prop="code" width="130" :show-overflow-tooltip="true">
          <template #default="scope">
            <span>{{ scope.row.code || '—' }}</span>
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
              <el-button v-hasPermi="['quiz:subject:edit']" link type="primary" icon="Edit" @click="handleUpdate(scope.row)"></el-button>
            </el-tooltip>
            <el-tooltip :content="scope.row.status === 'ENABLED' ? '停用' : '启用'" placement="top">
              <el-button
                v-hasPermi="['quiz:subject:edit']"
                link
                :type="scope.row.status === 'ENABLED' ? 'danger' : 'success'"
                :icon="scope.row.status === 'ENABLED' ? 'CircleClose' : 'CircleCheck'"
                @click="handleToggleStatus(scope.row)"
              ></el-button>
            </el-tooltip>
            <el-tooltip content="删除" placement="top">
              <el-button v-hasPermi="['quiz:subject:remove']" link type="danger" icon="Delete" @click="handleDelete(scope.row)"></el-button>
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

    <!-- 添加或修改科目对话框 -->
    <el-dialog
      v-model="dialog.visible"
      :title="dialog.title"
      width="560px"
      append-to-body
      destroy-on-close
      @closed="handleDialogClosed"
    >
      <el-form ref="subjectFormRef" :model="form" :rules="rules" label-width="90px">
        <el-row>
          <el-col :span="12">
            <el-form-item label="所属工种" prop="workTypeId">
              <el-select v-model="form.workTypeId" placeholder="请选择工种" filterable style="width: 100%">
                <el-option v-for="wt in workTypeOptions" :key="wt.id" :label="wt.name" :value="wt.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="科目名称" prop="name">
              <el-input v-model="form.name" placeholder="如：安全生产理论知识" maxlength="64" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="科目编码" prop="code">
              <el-input v-model="form.code" placeholder="选填" maxlength="32" />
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

<script setup name="QuizSubject" lang="ts">
import { addSubject, changeSubjectStatus, delSubject, getSubject, listSubject, updateSubject } from '@/api/quiz/subject';
import type { SubjectForm, SubjectQuery, SubjectVO } from '@/api/quiz/subject/types';
import { listWorkType } from '@/api/quiz/workType';
import type { WorkTypeVO } from '@/api/quiz/workType/types';
import { useLoading } from '@/hooks/async/useLoading';
import { useFormDialog } from '@/hooks/dialog/useFormDialog';
import { useSearchReset } from '@/hooks/form/useSearchReset';
import { useSearchToggle } from '@/hooks/form/useSearchToggle';
import modal from '@/plugins/modal';
import { parseTime } from '@/utils/ruoyi';

const subjectList = ref<SubjectVO[]>([]);
const workTypeOptions = ref<WorkTypeVO[]>([]);
/** 工种 id → 名称映射（表格展示用） */
const workTypeNameMap = computed(() => {
  const map: Record<string | number, string> = {};
  workTypeOptions.value.forEach((wt) => {
    map[wt.id] = wt.name;
  });
  return map;
});
const { loading, withLoading } = useLoading(true);
const { showSearch } = useSearchToggle();
const total = ref(0);
const ids = ref<(string | number)[]>([]);

const queryFormRef = ref<ElFormInstance>();
const subjectFormRef = ref<ElFormInstance>();

const initFormData: SubjectForm = {
  id: undefined,
  workTypeId: undefined,
  name: '',
  code: '',
  sort: 0,
  status: 'ENABLED'
};
const data = reactive<PageData<SubjectForm, SubjectQuery>>({
  form: { ...initFormData },
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    workTypeId: undefined,
    name: '',
    status: ''
  },
  rules: {
    workTypeId: [{ required: true, message: '所属工种不能为空', trigger: 'change' }],
    name: [{ required: true, message: '科目名称不能为空', trigger: 'blur' }]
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
  formRef: subjectFormRef,
  initialFormData: initFormData
});

/** 查询科目列表 */
const getList = async () => {
  await withLoading(async () => {
    const res = await listSubject(queryParams.value);
    subjectList.value = res.data?.rows || [];
    total.value = res.data?.total || 0;
  });
};
/** 查询工种下拉（含停用，编辑旧数据用） */
const getWorkTypeOptions = async () => {
  const res = await listWorkType({ pageNum: 1, pageSize: 500 });
  workTypeOptions.value = res.data?.rows || [];
};
/** 多选框选中数据 */
const handleSelectionChange = (selection: SubjectVO[]) => {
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
  openDialog('新增科目');
};
/** 修改按钮操作 */
const handleUpdate = async (row: SubjectVO) => {
  reset();
  const { data: detail } = await getSubject(row.id);
  Object.assign(form.value, detail);
  dialog.value = { visible: true, title: '修改科目' };
};
/** 启用/停用 */
const handleToggleStatus = async (row: SubjectVO) => {
  const next = row.status === 'ENABLED' ? 'DISABLED' : 'ENABLED';
  const action = next === 'ENABLED' ? '启用' : '停用';
  await modal.confirm(`确认将科目「${row.name}」${action}？`);
  await changeSubjectStatus(row.id, next);
  modal.msgSuccess(`${action}成功`);
  await getList();
};
/** 删除按钮操作（行内单个删除或勾选批量删除） */
const handleDelete = async (row?: SubjectVO) => {
  const deleteIds = row ? [row.id] : ids.value;
  const tip = row ? `确认删除科目「${row.name}」？` : `确认删除选中的 ${deleteIds.length} 个科目？`;
  await modal.confirm(`${tip}科目下存在题库时将拒绝删除。`);
  await delSubject(deleteIds);
  modal.msgSuccess('删除成功');
  await getList();
};
/** 提交按钮 */
const submitForm = () => {
  subjectFormRef.value?.validate(async (valid: boolean) => {
    if (valid) {
      form.value.id ? await updateSubject(form.value) : await addSubject(form.value);
      modal.msgSuccess('操作成功');
      closeDialog();
      await getList();
    }
  });
};

onMounted(() => {
  getList();
  getWorkTypeOptions();
});
</script>

<style lang="scss" scoped>
@use '@/assets/styles/components/page-shell' as pageShell;

@include pageShell.table-crud-page;
</style>
