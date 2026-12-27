<template>
  <div class="p-2 app-container quiz-exam-blueprint-page">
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
        <el-form-item label="所属课程" prop="courseId">
          <el-select v-model="queryParams.courseId" placeholder="全部课程" clearable filterable style="width: 200px">
            <el-option v-for="c in courseOptions" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="蓝图名称" prop="name">
          <el-input v-model="queryParams.name" placeholder="请输入蓝图名称" clearable @keyup.enter="handleQuery" />
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-select v-model="queryParams.status" placeholder="全部" clearable style="width: 120px">
            <el-option label="启用" value="ON" />
            <el-option label="停用" value="OFF" />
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
            <span class="panel-kicker">Exam Blueprint Dataset</span>
            <h3>考试蓝图列表</h3>
            <p>共 {{ total }} 个蓝图。规则分值合计须等于总分；修改自动升版留痕。</p>
          </div>
          <div class="toolbar-actions">
            <el-button v-hasPermi="['quiz:examBlueprint:add']" type="primary" plain icon="Plus" @click="handleAdd">
              新增
            </el-button>
            <el-button
              v-hasPermi="['quiz:examBlueprint:remove']"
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

      <el-table v-loading="loading" border class="data-table" :data="blueprintList" @selection-change="handleSelectionChange">
        <el-table-column type="selection" width="50" align="center" />
        <el-table-column label="蓝图名称" align="left" prop="name" min-width="150" :show-overflow-tooltip="true" />
        <el-table-column label="所属课程" align="left" prop="courseName" min-width="140" :show-overflow-tooltip="true">
          <template #default="scope">
            <span>{{ scope.row.courseName || '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="时长(分)" align="center" prop="duration" width="85" />
        <el-table-column label="总分/及格线" align="center" width="110">
          <template #default="scope">
            <span>{{ scope.row.totalScore }} / {{ scope.row.passScore }}</span>
          </template>
        </el-table-column>
        <el-table-column label="组卷规则" align="left" min-width="220" :show-overflow-tooltip="true">
          <template #default="scope">
            <span>{{ blueprintRulesSummary(scope.row.rulesJson) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="版本" align="center" prop="version" width="70">
          <template #default="scope">
            <span>v{{ scope.row.version }}</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" align="center" prop="status" width="85">
          <template #default="scope">
            <el-tag :type="scope.row.status === 'ON' ? 'success' : 'info'">{{ scope.row.status === 'ON' ? '启用' : '停用' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="创建时间" align="center" prop="createdAt" width="160">
          <template #default="scope">
            <span>{{ parseTime(scope.row.createdAt, '{y}-{m}-{d} {h}:{i}') || '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" align="center" width="210" class-name="small-padding fixed-width">
          <template #default="scope">
            <el-tooltip content="修改" placement="top">
              <el-button v-hasPermi="['quiz:examBlueprint:edit']" link type="primary" icon="Edit" @click="handleUpdate(scope.row)"></el-button>
            </el-tooltip>
            <el-tooltip content="组卷预览" placement="top">
              <el-button v-hasPermi="['quiz:examBlueprint:query']" link type="warning" icon="View" @click="handlePreview(scope.row)"></el-button>
            </el-tooltip>
            <el-tooltip :content="scope.row.status === 'ON' ? '停用' : '启用'" placement="top">
              <el-button
                v-hasPermi="['quiz:examBlueprint:edit']"
                link
                :type="scope.row.status === 'ON' ? 'danger' : 'success'"
                :icon="scope.row.status === 'ON' ? 'CircleClose' : 'CircleCheck'"
                @click="handleToggleStatus(scope.row)"
              ></el-button>
            </el-tooltip>
            <el-tooltip content="删除" placement="top">
              <el-button v-hasPermi="['quiz:examBlueprint:remove']" link type="danger" icon="Delete" @click="handleDelete(scope.row)"></el-button>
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

    <!-- 添加或修改蓝图对话框 -->
    <el-dialog
      v-model="dialog.visible"
      :title="dialog.title"
      width="760px"
      append-to-body
      destroy-on-close
      @closed="handleDialogClosed"
    >
      <el-form ref="blueprintFormRef" :model="form" :rules="rules" label-width="100px">
        <el-row>
          <el-col :span="12">
            <el-form-item label="所属课程" prop="courseId">
              <el-select v-model="form.courseId" placeholder="请选择课程" filterable style="width: 100%">
                <el-option v-for="c in courseOptions" :key="c.id" :label="c.name" :value="c.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="关联工种" prop="workTypeId">
              <el-select v-model="form.workTypeId" placeholder="可选" clearable filterable style="width: 100%">
                <el-option v-for="w in workTypeOptions" :key="w.id" :label="w.name" :value="w.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="蓝图名称" prop="name">
              <el-input v-model="form.name" placeholder="如：低压电工理论模拟考试" maxlength="128" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="考试时长(分)" prop="duration">
              <el-input-number v-model="form.duration" :min="1" :max="600" controls-position="right" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="总分" prop="totalScore">
              <el-input-number v-model="form.totalScore" :min="1" :max="1000" controls-position="right" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="及格线" prop="passScore">
              <el-input-number v-model="form.passScore" :min="1" :max="1000" controls-position="right" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12" v-if="form.id">
            <el-form-item label="状态" prop="status">
              <el-radio-group v-model="form.status">
                <el-radio value="ON">启用</el-radio>
                <el-radio value="OFF">停用</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="组卷规则" required>
              <div class="rules-editor">
                <div v-for="(rule, index) in rulesEditor" :key="index" class="rule-row">
                  <el-select v-model="rule.type" placeholder="题型" style="width: 110px">
                    <el-option v-for="t in BLUEPRINT_QUESTION_TYPE_OPTIONS" :key="t.value" :label="t.label" :value="t.value" />
                  </el-select>
                  <el-input-number v-model="rule.questionCount" :min="1" :max="500" controls-position="right" placeholder="题量" style="width: 110px" />
                  <span class="rule-x">×</span>
                  <el-input-number v-model="rule.scorePerQuestion" :min="1" :max="500" controls-position="right" placeholder="每题分值" style="width: 110px" />
                  <el-button link type="danger" icon="Delete" :disabled="rulesEditor.length <= 1" @click="removeRule(index)"></el-button>
                </div>
                <div class="rule-footer">
                  <el-button type="primary" plain icon="Plus" size="small" @click="addRule">添加规则</el-button>
                  <span class="rule-sum" :class="{ 'is-mismatch': rulesSum !== form.totalScore }">
                    合计：{{ rulesSum }} 分（须等于总分 {{ form.totalScore ?? '—' }}）
                  </span>
                </div>
              </div>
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

    <!-- 组卷预览对话框 -->
    <el-dialog v-model="previewDialog.visible" title="组卷预览（随机抽题示例）" width="760px" append-to-body destroy-on-close>
      <el-alert type="info" :closable="false" show-icon class="preview-tip">
        <template #title>预览为按规则随机抽取的一次组卷结果，实际考试每次开卷均独立随机抽题。</template>
      </el-alert>
      <el-table v-loading="previewDialog.loading" border size="small" :data="previewDialog.list">
        <el-table-column label="题目ID" align="center" prop="questionId" width="150" :show-overflow-tooltip="true" />
        <el-table-column label="题干摘要" align="left" min-width="240" :show-overflow-tooltip="true">
          <template #default="scope">
            <span>{{ scope.row.stemBrief || '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="题型" align="center" width="90">
          <template #default="scope">
            <el-tag :type="blueprintTypeTagType(scope.row.type)" size="small">{{ blueprintTypeLabel(scope.row.type) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="难度" align="center" width="90">
          <template #default="scope">
            <span>{{ scope.row.difficulty === 'EASY' ? '简单' : scope.row.difficulty === 'MEDIUM' ? '中等' : scope.row.difficulty === 'HARD' ? '困难' : '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="分值" align="center" prop="score" width="80" />
      </el-table>
    </el-dialog>
  </div>
</template>

<script setup name="QuizExamBlueprint" lang="ts">
import {
  addExamBlueprint,
  changeExamBlueprintStatus,
  delExamBlueprint,
  getExamBlueprint,
  listExamBlueprint,
  previewExamBlueprint,
  updateExamBlueprint
} from '@/api/quiz/examBlueprint';
import type { ExamBlueprintForm, ExamBlueprintQuery, ExamBlueprintVO, QuestionBriefVO } from '@/api/quiz/examBlueprint/types';
import { BLUEPRINT_QUESTION_TYPE_OPTIONS, blueprintRulesSummary, blueprintTypeLabel, blueprintTypeTagType } from '@/api/quiz/examBlueprint/types';
import type { BlueprintRule } from '@/api/quiz/examBlueprint/types';
import { listCourse } from '@/api/quiz/course';
import type { CourseVO } from '@/api/quiz/course/types';
import { listWorkType } from '@/api/quiz/workType';
import type { WorkTypeVO } from '@/api/quiz/workType/types';
import { useLoading } from '@/hooks/async/useLoading';
import { useFormDialog } from '@/hooks/dialog/useFormDialog';
import { useSearchReset } from '@/hooks/form/useSearchReset';
import { useSearchToggle } from '@/hooks/form/useSearchToggle';
import modal from '@/plugins/modal';
import { parseTime } from '@/utils/ruoyi';

const blueprintList = ref<ExamBlueprintVO[]>([]);
const courseOptions = ref<CourseVO[]>([]);
const workTypeOptions = ref<WorkTypeVO[]>([]);
const { loading, withLoading } = useLoading(true);
const { showSearch } = useSearchToggle();
const total = ref(0);
const ids = ref<(string | number)[]>([]);

const queryFormRef = ref<ElFormInstance>();
const blueprintFormRef = ref<ElFormInstance>();

const initFormData: ExamBlueprintForm = {
  id: undefined,
  courseId: undefined,
  workTypeId: undefined,
  name: '',
  duration: 60,
  totalScore: 100,
  passScore: 60,
  rulesJson: undefined,
  status: 'ON'
};
const data = reactive<PageData<ExamBlueprintForm, ExamBlueprintQuery>>({
  form: { ...initFormData },
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    courseId: undefined,
    name: '',
    status: ''
  },
  rules: {
    courseId: [{ required: true, message: '课程不能为空', trigger: 'change' }],
    name: [{ required: true, message: '蓝图名称不能为空', trigger: 'blur' }],
    duration: [{ required: true, message: '考试时长不能为空', trigger: 'blur' }],
    totalScore: [{ required: true, message: '总分不能为空', trigger: 'blur' }],
    passScore: [{ required: true, message: '及格线不能为空', trigger: 'blur' }]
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
  formRef: blueprintFormRef,
  initialFormData: initFormData
});

/** 组卷规则动态编辑器（提交时序列化为 rulesJson） */
const rulesEditor = ref<BlueprintRule[]>([{ type: 'JUDGE', questionCount: 10, scorePerQuestion: 2 }]);
/** 规则分值合计（须等于总分） */
const rulesSum = computed(() => rulesEditor.value.reduce((sum, r) => sum + (r.questionCount || 0) * (r.scorePerQuestion || 0), 0));
const addRule = () => {
  rulesEditor.value.push({ type: 'SINGLE', questionCount: 10, scorePerQuestion: 2 });
};
const removeRule = (index: number) => {
  rulesEditor.value.splice(index, 1);
};
/** 编辑回显：解析 rulesJson 到规则编辑器 */
const restoreRules = (rulesJson?: string) => {
  rulesEditor.value = [{ type: 'JUDGE', questionCount: 10, scorePerQuestion: 2 }];
  if (rulesJson) {
    try {
      const parsed = JSON.parse(rulesJson) as BlueprintRule[];
      if (Array.isArray(parsed) && parsed.length > 0) {
        rulesEditor.value = parsed.map((r) => ({
          type: r.type,
          questionCount: r.questionCount,
          scorePerQuestion: r.scorePerQuestion
        }));
      }
    } catch {
      // 规则非法时保留默认行
    }
  }
};

/** 查询蓝图列表 */
const getList = async () => {
  await withLoading(async () => {
    const res = await listExamBlueprint(queryParams.value);
    blueprintList.value = res.data?.rows || [];
    total.value = res.data?.total || 0;
  });
};
/** 查询课程/工种下拉（含停用，编辑旧数据用） */
const getOptions = async () => {
  const [courseRes, workTypeRes] = await Promise.all([listCourse({ pageNum: 1, pageSize: 500 }), listWorkType({ pageNum: 1, pageSize: 200 })]);
  courseOptions.value = courseRes.data?.rows || [];
  workTypeOptions.value = workTypeRes.data?.rows || [];
};
/** 多选框选中数据 */
const handleSelectionChange = (selection: ExamBlueprintVO[]) => {
  ids.value = selection.map((item) => item.id);
};
/** 取消按钮 */
const cancel = () => {
  closeDialog();
};
/** 对话框关闭后重置 */
const handleDialogClosed = () => {
  reset();
  restoreRules(undefined);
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
  restoreRules(undefined);
  openDialog('新增考试蓝图');
};
/** 修改按钮操作 */
const handleUpdate = async (row: ExamBlueprintVO) => {
  reset();
  const { data: detail } = await getExamBlueprint(row.id);
  Object.assign(form.value, detail);
  restoreRules(detail?.rulesJson);
  dialog.value = { visible: true, title: '修改考试蓝图' };
};
/** 启用/停用 */
const handleToggleStatus = async (row: ExamBlueprintVO) => {
  const next = row.status === 'ON' ? 'OFF' : 'ON';
  const action = next === 'ON' ? '启用' : '停用';
  await modal.confirm(`确认将蓝图「${row.name}」${action}？`);
  await changeExamBlueprintStatus(row.id, next);
  modal.msgSuccess(`${action}成功`);
  await getList();
};
/** 删除按钮操作（行内单个删除或勾选批量删除） */
const handleDelete = async (row?: ExamBlueprintVO) => {
  const deleteIds = row ? [row.id] : ids.value;
  const tip = row ? `确认删除蓝图「${row.name}」？` : `确认删除选中的 ${deleteIds.length} 个蓝图？`;
  await modal.confirm(`${tip}已产生考试记录的蓝图将被拒绝删除。`);
  await delExamBlueprint(deleteIds);
  modal.msgSuccess('删除成功');
  await getList();
};
/** 提交按钮 */
const submitForm = () => {
  blueprintFormRef.value?.validate(async (valid: boolean) => {
    if (!valid) return;
    if (rulesSum.value !== form.value.totalScore) {
      modal.msgError(`组卷规则分值合计 ${rulesSum.value} 与总分 ${form.value.totalScore} 不一致`);
      return;
    }
    const payload: ExamBlueprintForm = {
      ...form.value,
      rulesJson: JSON.stringify(rulesEditor.value)
    };
    form.value.id ? await updateExamBlueprint(payload) : await addExamBlueprint(payload);
    modal.msgSuccess('操作成功');
    closeDialog();
    await getList();
  });
};

/** 组卷预览 */
const previewDialog = reactive<{ visible: boolean; loading: boolean; list: QuestionBriefVO[] }>({
  visible: false,
  loading: false,
  list: []
});
const handlePreview = async (row: ExamBlueprintVO) => {
  previewDialog.visible = true;
  previewDialog.loading = true;
  previewDialog.list = [];
  try {
    const res = await previewExamBlueprint(row.id);
    previewDialog.list = res.data || [];
  } finally {
    previewDialog.loading = false;
  }
};

onMounted(() => {
  getList();
  getOptions();
});
</script>

<style lang="scss" scoped>
@use '@/assets/styles/components/page-shell' as pageShell;

@include pageShell.table-crud-page;

.rules-editor {
  width: 100%;

  .rule-row {
    display: flex;
    align-items: center;
    gap: 8px;
    margin-bottom: 8px;
  }

  .rule-x {
    color: var(--el-text-color-secondary);
  }

  .rule-footer {
    display: flex;
    align-items: center;
    gap: 12px;
  }

  .rule-sum {
    font-size: 13px;
    color: var(--el-color-success);

    &.is-mismatch {
      color: var(--el-color-danger);
      font-weight: 600;
    }
  }
}

.preview-tip {
  margin-bottom: 12px;
}
</style>
