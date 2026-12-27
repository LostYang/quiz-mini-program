<template>
  <div class="p-2 app-container quiz-question-bank-page">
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
        <el-form-item label="所属工种">
          <el-select v-model="queryWorkTypeId" placeholder="全部工种" clearable filterable style="width: 180px" @change="handleWorkTypeChange">
            <el-option v-for="wt in workTypeOptions" :key="wt.id" :label="wt.name" :value="wt.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="所属科目" prop="subjectId">
          <el-select v-model="queryParams.subjectId" placeholder="全部科目" clearable filterable style="width: 200px">
            <el-option v-for="s in filteredSubjectOptions" :key="s.id" :label="s.name" :value="s.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="题库名称" prop="name">
          <el-input v-model="queryParams.name" placeholder="请输入题库名称" clearable @keyup.enter="handleQuery" />
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-select v-model="queryParams.status" placeholder="全部" clearable style="width: 140px">
            <el-option label="上架" value="ON" />
            <el-option label="下架" value="OFF" />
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
            <span class="panel-kicker">Question Bank Dataset</span>
            <h3>题库列表</h3>
            <p>共 {{ total }} 个题库。上架后学员端可见；下架不影响已授权学员继续刷题。</p>
          </div>
          <div class="toolbar-actions">
            <el-button v-hasPermi="['quiz:questionBank:add']" type="primary" plain icon="Plus" @click="handleAdd">
              新增
            </el-button>
            <el-button
              v-hasPermi="['quiz:questionBank:remove']"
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

      <el-table v-loading="loading" border class="data-table" :data="bankList" @selection-change="handleSelectionChange">
        <el-table-column type="selection" width="50" align="center" />
        <el-table-column label="题库名称" align="left" prop="name" min-width="180" :show-overflow-tooltip="true" />
        <el-table-column label="所属科目" align="center" width="150" :show-overflow-tooltip="true">
          <template #default="scope">
            <span>{{ subjectNameMap[scope.row.subjectId] || scope.row.subjectId }}</span>
          </template>
        </el-table-column>
        <el-table-column label="题目数" align="center" prop="questionCount" width="90" />
        <el-table-column label="简介" align="left" prop="description" min-width="200" :show-overflow-tooltip="true">
          <template #default="scope">
            <span>{{ scope.row.description || '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" align="center" prop="status" width="90">
          <template #default="scope">
            <el-tag :type="scope.row.status === 'ON' ? 'success' : 'danger'">
              {{ scope.row.status === 'ON' ? '上架' : '下架' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="创建时间" align="center" prop="createdAt" width="160">
          <template #default="scope">
            <span>{{ parseTime(scope.row.createdAt, '{y}-{m}-{d} {h}:{i}') }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" align="center" width="230" class-name="small-padding fixed-width">
          <template #default="scope">
            <el-tooltip content="修改" placement="top">
              <el-button v-hasPermi="['quiz:questionBank:edit']" link type="primary" icon="Edit" @click="handleUpdate(scope.row)"></el-button>
            </el-tooltip>
            <el-tooltip :content="scope.row.status === 'ON' ? '下架' : '上架'" placement="top">
              <el-button
                v-hasPermi="['quiz:questionBank:edit']"
                link
                :type="scope.row.status === 'ON' ? 'danger' : 'success'"
                :icon="scope.row.status === 'ON' ? 'CircleClose' : 'CircleCheck'"
                @click="handleToggleStatus(scope.row)"
              ></el-button>
            </el-tooltip>
            <el-tooltip content="章节管理" placement="top">
              <el-button v-hasPermi="['quiz:questionBank:query']" link type="primary" icon="FolderOpened" @click="handleChapters(scope.row)"></el-button>
            </el-tooltip>
            <el-tooltip content="删除" placement="top">
              <el-button v-hasPermi="['quiz:questionBank:remove']" link type="danger" icon="Delete" @click="handleDelete(scope.row)"></el-button>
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

    <!-- 添加或修改题库对话框 -->
    <el-dialog
      v-model="dialog.visible"
      :title="dialog.title"
      width="600px"
      append-to-body
      destroy-on-close
      @closed="handleDialogClosed"
    >
      <el-form ref="bankFormRef" :model="form" :rules="rules" label-width="90px">
        <el-row>
          <el-col :span="12">
            <el-form-item label="所属工种">
              <el-select
                v-model="formWorkTypeId"
                placeholder="先选工种（可跳过）"
                clearable
                filterable
                style="width: 100%"
                @change="form.subjectId = undefined"
              >
                <el-option v-for="wt in workTypeOptions" :key="wt.id" :label="wt.name" :value="wt.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="所属科目" prop="subjectId">
              <el-select v-model="form.subjectId" placeholder="请选择科目" filterable style="width: 100%">
                <el-option v-for="s in filteredSubjectOptions" :key="s.id" :label="s.name" :value="s.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="状态" prop="status">
              <el-radio-group v-model="form.status">
                <el-radio value="ON">上架</el-radio>
                <el-radio value="OFF">下架</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="题库名称" prop="name">
              <el-input v-model="form.name" placeholder="请输入题库名称" maxlength="128" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="封面地址" prop="cover">
              <el-input v-model="form.cover" placeholder="请输入封面图片 URL（OSS 地址）" maxlength="500" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="简介" prop="description">
              <el-input v-model="form.description" type="textarea" :rows="3" placeholder="请输入题库简介" maxlength="500" />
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

    <!-- 章节管理对话框 -->
    <el-dialog v-model="chapterDialog.visible" :title="`章节管理 - ${chapterDialog.bankName}`" width="640px" append-to-body>
      <div class="chapter-toolbar">
        <el-button v-hasPermi="['quiz:questionBank:add']" type="primary" plain icon="Plus" size="small" @click="handleChapterAdd(0)">
          新增根章节
        </el-button>
      </div>
      <el-tree
        v-loading="chapterLoading"
        :data="chapterTree"
        node-key="id"
        default-expand-all
        :expand-on-click-node="false"
      >
        <template #default="{ data }">
          <div class="chapter-node">
            <span class="chapter-name">{{ data.name }}</span>
            <span class="chapter-sort">排序 {{ data.sort }}</span>
            <span class="chapter-actions">
              <el-button v-hasPermi="['quiz:questionBank:add']" link type="primary" size="small" @click.stop="handleChapterAdd(data.id)">
                加子级
              </el-button>
              <el-button v-hasPermi="['quiz:questionBank:edit']" link type="primary" size="small" @click.stop="handleChapterEdit(data)">
                修改
              </el-button>
              <el-button v-hasPermi="['quiz:questionBank:remove']" link type="danger" size="small" @click.stop="handleChapterDelete(data)">
                删除
              </el-button>
            </span>
          </div>
        </template>
      </el-tree>
      <el-empty v-if="!chapterLoading && chapterTree.length === 0" :image-size="80" description="暂无章节，请先新增根章节" />
    </el-dialog>

    <!-- 章节编辑对话框 -->
    <el-dialog
      v-model="chapterFormDialog.visible"
      :title="chapterFormDialog.title"
      width="420px"
      append-to-body
      destroy-on-close
    >
      <el-form ref="chapterFormRef" :model="chapterForm" :rules="chapterRules" label-width="90px">
        <el-form-item label="父章节">
          <span>{{ parentChapterName }}</span>
        </el-form-item>
        <el-form-item label="章节名称" prop="name">
          <el-input v-model="chapterForm.name" placeholder="如：第一章 安全生产法规" maxlength="128" />
        </el-form-item>
        <el-form-item label="排序" prop="sort">
          <el-input-number v-model="chapterForm.sort" :min="0" :max="9999" controls-position="right" style="width: 100%" />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="submitChapterForm">确 定</el-button>
          <el-button @click="chapterFormDialog.visible = false">取 消</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="QuizQuestionBank" lang="ts">
import {
  addChapter,
  addQuestionBank,
  changeQuestionBankStatus,
  delChapter,
  delQuestionBank,
  getQuestionBank,
  listChapters,
  listQuestionBank,
  updateChapter,
  updateQuestionBank
} from '@/api/quiz/questionBank';
import type { ChapterForm, ChapterVO, QuestionBankForm, QuestionBankQuery, QuestionBankVO } from '@/api/quiz/questionBank/types';
import { listSubject } from '@/api/quiz/subject';
import type { SubjectVO } from '@/api/quiz/subject/types';
import { listWorkType } from '@/api/quiz/workType';
import type { WorkTypeVO } from '@/api/quiz/workType/types';
import { useLoading } from '@/hooks/async/useLoading';
import { useFormDialog } from '@/hooks/dialog/useFormDialog';
import { useSearchReset } from '@/hooks/form/useSearchReset';
import { useSearchToggle } from '@/hooks/form/useSearchToggle';
import modal from '@/plugins/modal';
import { parseTime } from '@/utils/ruoyi';

const bankList = ref<QuestionBankVO[]>([]);
const workTypeOptions = ref<WorkTypeVO[]>([]);
const subjectOptions = ref<SubjectVO[]>([]);
/** 查询区工种（仅前端过滤科目下拉用，不参与后端查询） */
const queryWorkTypeId = ref<string | number | undefined>(undefined);
/** 当前编辑表单的工种（辅助科目级联） */
const formWorkTypeId = ref<string | number | undefined>(undefined);
/** 科目 id → 名称映射（表格展示用） */
const subjectNameMap = computed(() => {
  const map: Record<string | number, string> = {};
  subjectOptions.value.forEach((s) => {
    map[s.id] = s.name;
  });
  return map;
});
const { loading, withLoading } = useLoading(true);
const { showSearch } = useSearchToggle();
const total = ref(0);
const ids = ref<(string | number)[]>([]);

const queryFormRef = ref<ElFormInstance>();
const bankFormRef = ref<ElFormInstance>();
const chapterFormRef = ref<ElFormInstance>();

const initFormData: QuestionBankForm = {
  id: undefined,
  subjectId: undefined,
  name: '',
  cover: '',
  description: '',
  status: 'ON'
};
const data = reactive<PageData<QuestionBankForm, QuestionBankQuery>>({
  form: { ...initFormData },
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    subjectId: undefined,
    name: '',
    status: ''
  },
  rules: {
    subjectId: [{ required: true, message: '所属科目不能为空', trigger: 'change' }],
    name: [{ required: true, message: '题库名称不能为空', trigger: 'blur' }]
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
  formRef: bankFormRef,
  initialFormData: initFormData
});

/** 章节管理对话框状态 */
const chapterDialog = ref({ visible: false, bankId: undefined as string | number | undefined, bankName: '' });
/** 按工种过滤后的科目选项（表单/章节对话框打开时用表单工种，否则用查询区工种） */
const filteredSubjectOptions = computed(() => {
  const wtId = chapterDialog.value.visible || dialog.value.visible ? formWorkTypeId.value : queryWorkTypeId.value;
  if (wtId === undefined || wtId === null || wtId === '') return subjectOptions.value;
  return subjectOptions.value.filter((s) => s.workTypeId === wtId);
});
const chapterTree = ref<ChapterVO[]>([]);
const chapterLoading = ref(false);
const chapterFormDialog = ref({ visible: false, title: '' });
const initChapterFormData: ChapterForm = {
  id: undefined,
  bankId: 0,
  parentId: 0,
  name: '',
  sort: 0
};
const chapterForm = reactive<ChapterForm>({ ...initChapterFormData });
const chapterRules = {
  name: [{ required: true, message: '章节名称不能为空', trigger: 'blur' }]
};
/** 父章节名称展示 */
const parentChapterName = computed(() => {
  if (chapterForm.parentId === 0 || chapterForm.parentId === '0') return '（根章节）';
  const node = findChapterNode(chapterTree.value, chapterForm.parentId);
  return node?.name || `#${chapterForm.parentId}`;
});
const findChapterNode = (list: ChapterVO[], id: string | number): ChapterVO | undefined => {
  for (const node of list) {
    if (node.id === id) return node;
    if (node.children?.length) {
      const found = findChapterNode(node.children, id);
      if (found) return found;
    }
  }
  return undefined;
};

/** 查询题库列表 */
const getList = async () => {
  await withLoading(async () => {
    const res = await listQuestionBank(queryParams.value);
    bankList.value = res.data?.rows || [];
    total.value = res.data?.total || 0;
  });
};
/** 查询工种/科目下拉（含停用，编辑旧数据用） */
const getOptions = async () => {
  const [wtRes, subjectRes] = await Promise.all([
    listWorkType({ pageNum: 1, pageSize: 500 }),
    listSubject({ pageNum: 1, pageSize: 500 })
  ]);
  workTypeOptions.value = wtRes.data?.rows || [];
  subjectOptions.value = subjectRes.data?.rows || [];
};
/** 查询区工种切换：清空已选科目 */
const handleWorkTypeChange = () => {
  if (queryParams.value.subjectId && !filteredSubjectOptions.value.some((s) => s.id === queryParams.value.subjectId)) {
    queryParams.value.subjectId = undefined;
  }
};
/** 多选框选中数据 */
const handleSelectionChange = (selection: QuestionBankVO[]) => {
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
    queryWorkTypeId.value = undefined;
    formWorkTypeId.value = undefined;
    handleQuery();
  }
});
/** 新增按钮操作 */
const handleAdd = () => {
  formWorkTypeId.value = queryWorkTypeId.value;
  openDialog('新增题库');
};
/** 修改按钮操作 */
const handleUpdate = async (row: QuestionBankVO) => {
  reset();
  const { data: detail } = await getQuestionBank(row.id);
  Object.assign(form.value, detail);
  const subject = subjectOptions.value.find((s) => s.id === detail.subjectId);
  formWorkTypeId.value = subject?.workTypeId;
  dialog.value = { visible: true, title: '修改题库' };
};
/** 上架/下架 */
const handleToggleStatus = async (row: QuestionBankVO) => {
  const next = row.status === 'ON' ? 'OFF' : 'ON';
  const action = next === 'ON' ? '上架' : '下架';
  await modal.confirm(`确认将题库「${row.name}」${action}？${next === 'OFF' ? '下架后新用户不可见。' : ''}`);
  await changeQuestionBankStatus(row.id, next);
  modal.msgSuccess(`${action}成功`);
  await getList();
};
/** 删除按钮操作（行内单个删除或勾选批量删除） */
const handleDelete = async (row?: QuestionBankVO) => {
  const deleteIds = row ? [row.id] : ids.value;
  const tip = row ? `确认删除题库「${row.name}」？` : `确认删除选中的 ${deleteIds.length} 个题库？`;
  await modal.confirm(`${tip}题库下存在题目时将拒绝删除。`);
  await delQuestionBank(deleteIds);
  modal.msgSuccess('删除成功');
  await getList();
};
/** 提交按钮 */
const submitForm = () => {
  bankFormRef.value?.validate(async (valid: boolean) => {
    if (valid) {
      form.value.id ? await updateQuestionBank(form.value) : await addQuestionBank(form.value);
      modal.msgSuccess('操作成功');
      closeDialog();
      await getList();
    }
  });
};

/** 打开章节管理 */
const handleChapters = async (row: QuestionBankVO) => {
  chapterDialog.value = { visible: true, bankId: row.id, bankName: row.name };
  await getChapterTree();
};
/** 查询章节树 */
const getChapterTree = async () => {
  chapterLoading.value = true;
  try {
    const res = await listChapters(chapterDialog.value.bankId!);
    chapterTree.value = res.data || [];
  } finally {
    chapterLoading.value = false;
  }
};
/** 新增章节（parentId 为 0 即根章节） */
const handleChapterAdd = (parentId: string | number) => {
  Object.assign(chapterForm, { ...initChapterFormData, bankId: chapterDialog.value.bankId, parentId });
  chapterFormRef.value?.clearValidate();
  chapterFormDialog.value = { visible: true, title: '新增章节' };
};
/** 修改章节 */
const handleChapterEdit = (node: ChapterVO) => {
  Object.assign(chapterForm, {
    id: node.id,
    bankId: node.bankId,
    parentId: node.parentId,
    name: node.name,
    sort: node.sort
  });
  chapterFormRef.value?.clearValidate();
  chapterFormDialog.value = { visible: true, title: '修改章节' };
};
/** 删除章节 */
const handleChapterDelete = async (node: ChapterVO) => {
  await modal.confirm(`确认删除章节「${node.name}」？章节下存在子章节或题目时将拒绝删除。`);
  await delChapter(node.id);
  modal.msgSuccess('删除成功');
  await getChapterTree();
};
/** 章节表单提交 */
const submitChapterForm = () => {
  chapterFormRef.value?.validate(async (valid: boolean) => {
    if (valid) {
      chapterForm.id ? await updateChapter({ ...chapterForm }) : await addChapter({ ...chapterForm });
      modal.msgSuccess('操作成功');
      chapterFormDialog.value.visible = false;
      await getChapterTree();
    }
  });
};

onMounted(() => {
  getList();
  getOptions();
});
</script>

<style lang="scss" scoped>
@use '@/assets/styles/components/page-shell' as pageShell;

@include pageShell.table-crud-page;

.chapter-toolbar {
  margin-bottom: 12px;
}

.chapter-node {
  flex: 1;
  display: flex;
  align-items: center;
  gap: 8px;
  min-width: 0;

  .chapter-name {
    flex: 1;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .chapter-sort {
    color: var(--el-text-color-secondary);
    font-size: 12px;
    flex-shrink: 0;
  }

  .chapter-actions {
    flex-shrink: 0;
  }
}
</style>
