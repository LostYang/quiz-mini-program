<template>
  <div class="p-2 app-container quiz-question-page">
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
        <el-form-item label="所属题库" prop="bankId">
          <el-select v-model="queryParams.bankId" placeholder="全部题库" clearable filterable style="width: 200px">
            <el-option v-for="b in bankOptions" :key="b.id" :label="b.name" :value="b.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="题型" prop="type">
          <el-select v-model="queryParams.type" placeholder="全部题型" clearable style="width: 120px">
            <el-option v-for="t in QUESTION_TYPE_OPTIONS" :key="t.value" :label="t.label" :value="t.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="难度" prop="difficulty">
          <el-select v-model="queryParams.difficulty" placeholder="全部难度" clearable style="width: 120px">
            <el-option v-for="d in QUESTION_DIFFICULTY_OPTIONS" :key="d.value" :label="d.label" :value="d.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-select v-model="queryParams.status" placeholder="全部" clearable style="width: 120px">
            <el-option label="草稿" value="DRAFT" />
            <el-option label="已发布" value="PUBLISHED" />
            <el-option label="已下架" value="OFF" />
          </el-select>
        </el-form-item>
        <el-form-item label="题干关键词" prop="stem">
          <el-input v-model="queryParams.stem" placeholder="请输入题干关键词" clearable @keyup.enter="handleQuery" />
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
            <span class="panel-kicker">Question Dataset</span>
            <h3>题目列表</h3>
            <p>共 {{ total }} 道题。已发布题目内容变更会自动升版留痕（FR-AQ06）。</p>
          </div>
          <div class="toolbar-actions">
            <el-button v-hasPermi="['quiz:question:add']" type="primary" plain icon="Plus" @click="handleAdd">
              新增
            </el-button>
            <el-button
              v-hasPermi="['quiz:question:remove']"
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

      <el-table v-loading="loading" border class="data-table" :data="questionList" @selection-change="handleSelectionChange">
        <el-table-column type="selection" width="50" align="center" />
        <el-table-column label="ID" align="center" prop="id" width="150" :show-overflow-tooltip="true" />
        <el-table-column label="题干" align="left" prop="stem" min-width="280" :show-overflow-tooltip="true" />
        <el-table-column label="题型" align="center" width="80">
          <template #default="scope">
            <el-tag :type="typeTagType(scope.row.type)">{{ questionTypeLabel(scope.row.type) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="难度" align="center" width="80">
          <template #default="scope">
            <el-tag :type="difficultyTagType(scope.row.difficulty)" effect="plain">
              {{ questionDifficultyLabel(scope.row.difficulty) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="所属题库" align="center" width="150" :show-overflow-tooltip="true">
          <template #default="scope">
            <span>{{ bankNameMap[scope.row.bankId] || scope.row.bankId }}</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" align="center" width="90">
          <template #default="scope">
            <el-tag :type="statusTagType(scope.row.status)">{{ statusLabel(scope.row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="版本" align="center" prop="version" width="70">
          <template #default="scope">
            <span>v{{ scope.row.version }}</span>
          </template>
        </el-table-column>
        <el-table-column label="创建时间" align="center" prop="createdAt" width="160">
          <template #default="scope">
            <span>{{ parseTime(scope.row.createdAt, '{y}-{m}-{d} {h}:{i}') }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" align="center" width="220" class-name="small-padding fixed-width">
          <template #default="scope">
            <el-tooltip content="预览" placement="top">
              <el-button v-hasPermi="['quiz:question:query']" link type="primary" icon="View" @click="handlePreview(scope.row)"></el-button>
            </el-tooltip>
            <el-tooltip content="修改" placement="top">
              <el-button v-hasPermi="['quiz:question:edit']" link type="primary" icon="Edit" @click="handleUpdate(scope.row)"></el-button>
            </el-tooltip>
            <el-dropdown v-hasPermi="['quiz:question:edit']" trigger="click" @command="(cmd) => handleStatusCommand(cmd, scope.row)">
              <el-tooltip content="状态操作" placement="top">
                <el-button link type="primary" icon="DArrowRight"></el-button>
              </el-tooltip>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item v-if="scope.row.status !== 'PUBLISHED'" command="PUBLISHED">
                    发布
                  </el-dropdown-item>
                  <el-dropdown-item v-if="scope.row.status === 'PUBLISHED'" command="OFF">
                    下架
                  </el-dropdown-item>
                  <el-dropdown-item v-if="scope.row.status !== 'DRAFT'" command="DRAFT">
                    回草稿
                  </el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
            <el-tooltip content="删除" placement="top">
              <el-button v-hasPermi="['quiz:question:remove']" link type="danger" icon="Delete" @click="handleDelete(scope.row)"></el-button>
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

    <!-- 添加或修改题目对话框 -->
    <el-dialog
      v-model="dialog.visible"
      :title="dialog.title"
      width="760px"
      append-to-body
      destroy-on-close
      @closed="handleDialogClosed"
    >
      <el-form ref="questionFormRef" :model="form" :rules="rules" label-width="100px">
        <el-row>
          <el-col :span="12">
            <el-form-item label="所属题库" prop="bankId">
              <el-select v-model="form.bankId" placeholder="请选择题库" filterable style="width: 100%">
                <el-option v-for="b in bankOptions" :key="b.id" :label="b.name" :value="b.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="章节" prop="chapterId">
              <el-select v-model="form.chapterId" placeholder="不归属章节" clearable filterable style="width: 100%">
                <el-option v-for="c in chapterOptions" :key="c.id" :label="c.label" :value="c.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="题型" prop="type">
              <el-radio-group v-model="form.type">
                <el-radio-button v-for="t in QUESTION_TYPE_OPTIONS" :key="t.value" :value="t.value">
                  {{ t.label }}
                </el-radio-button>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="难度" prop="difficulty">
              <el-select v-model="form.difficulty" style="width: 100%">
                <el-option v-for="d in QUESTION_DIFFICULTY_OPTIONS" :key="d.value" :label="d.label" :value="d.value" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="题干" prop="stem">
              <el-input
                v-model="form.stem"
                type="textarea"
                :rows="3"
                placeholder="请输入题干（支持富文本 HTML，含图片地址）"
                maxlength="2000"
                show-word-limit
              />
              <url-image-upload v-model="stemImageList" :limit="6" />
            </el-form-item>
          </el-col>

          <!-- 判断题：答案二选一 -->
          <el-col v-if="form.type === 'JUDGE'" :span="24">
            <el-form-item label="正确答案" required>
              <el-radio-group v-model="judgeAnswer">
                <el-radio value="R">对</el-radio>
                <el-radio value="W">错</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>

          <!-- 选择/案例题：选项编辑器 -->
          <el-col v-if="form.type === 'SINGLE' || form.type === 'MULTI' || form.type === 'CASE'" :span="24">
            <el-form-item label="选项" required>
              <div class="option-editor">
                <div v-for="(opt, index) in optionList" :key="index" class="option-row">
                  <span class="option-key">{{ opt.key }}</span>
                  <el-input v-model="opt.content" :placeholder="`选项 ${opt.key} 内容`" maxlength="500" />
                  <el-checkbox v-model="opt.isCorrect">正确</el-checkbox>
                  <el-button link type="danger" icon="Delete" :disabled="optionList.length <= 2" @click="removeOption(index)" />
                  <div class="option-image">
                    <span class="option-image-label">图片</span>
                    <url-image-upload v-model="opt.imageList" :limit="1" :size="56" />
                  </div>
                </div>
                <el-button
                  plain
                  icon="Plus"
                  size="small"
                  :disabled="optionList.length >= 8"
                  @click="addOption"
                >
                  添加选项
                </el-button>
                <div class="option-tip">
                  {{ form.type === 'SINGLE' ? '单选题需勾选恰好 1 个正确选项' : '需勾选至少 1 个正确选项' }}
                </div>
              </div>
            </el-form-item>
          </el-col>

          <!-- 简答题：参考答案 -->
          <el-col v-if="form.type === 'SHORT_ANSWER'" :span="24">
            <el-form-item label="参考答案" required>
              <div class="option-editor">
                <div v-for="(ans, index) in shortAnswerList" :key="index" class="option-row">
                  <span class="option-key">{{ index + 1 }}</span>
                  <el-input v-model="shortAnswerList[index]" placeholder="输入一条参考答案（判卷比对用）" maxlength="500" />
                  <el-button link type="danger" icon="Delete" :disabled="shortAnswerList.length <= 1" @click="shortAnswerList.splice(index, 1)" />
                </div>
                <el-button plain icon="Plus" size="small" @click="shortAnswerList.push('')">
                  添加答案
                </el-button>
                <div class="option-tip">学员作答与任一参考答案一致即判对（FR-AQ03 简答题评分）</div>
              </div>
            </el-form-item>
          </el-col>

          <el-col :span="24">
            <el-form-item label="解析" prop="analysis">
              <el-input
                v-model="form.analysis"
                type="textarea"
                :rows="3"
                placeholder="请输入答案解析（学员刷题可见）"
                maxlength="2000"
              />
              <url-image-upload v-model="analysisImageList" :limit="6" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="状态" prop="status">
              <el-radio-group v-model="form.status">
                <el-radio value="DRAFT">草稿</el-radio>
                <el-radio value="PUBLISHED">发布</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="来源" prop="source">
              <el-input v-model="form.source" placeholder="如：自建 / 2026大纲" maxlength="128" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="大纲版本" prop="syllabusVersion">
              <el-input v-model="form.syllabusVersion" placeholder="如 V2026.1" maxlength="32" />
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

    <!-- 题目预览对话框 -->
    <el-dialog v-model="previewDialog.visible" title="题目预览" width="640px" append-to-body>
      <div v-if="previewDialog.question" class="question-preview">
        <div class="preview-meta">
          <el-tag :type="typeTagType(previewDialog.question.type)">{{ questionTypeLabel(previewDialog.question.type) }}</el-tag>
          <el-tag :type="difficultyTagType(previewDialog.question.difficulty)" effect="plain">
            {{ questionDifficultyLabel(previewDialog.question.difficulty) }}
          </el-tag>
          <el-tag :type="statusTagType(previewDialog.question.status)">{{ statusLabel(previewDialog.question.status) }}</el-tag>
          <span class="preview-extra">v{{ previewDialog.question.version }}</span>
        </div>
        <div class="preview-stem">{{ previewDialog.question.stem }}</div>
        <div v-if="previewStemImages.length" class="preview-images">
          <el-image
            v-for="(url, i) in previewStemImages"
            :key="url + i"
            :src="url"
            fit="cover"
            :preview-src-list="previewStemImages"
            :initial-index="i"
            preview-teleported
          />
        </div>
        <div v-if="previewOptions.length" class="preview-options">
          <div v-for="opt in previewOptions" :key="opt.key" class="preview-option" :class="{ 'is-correct': opt.isCorrect }">
            <span>{{ opt.key }}. {{ opt.content }}</span>
            <el-image
              v-if="opt.image"
              :src="opt.image"
              fit="cover"
              :preview-src-list="[opt.image]"
              preview-teleported
              class="preview-option-image"
            />
            <el-icon v-if="opt.isCorrect" class="correct-icon"><CircleCheck /></el-icon>
          </div>
        </div>
        <div v-else-if="previewDialog.question.type === 'JUDGE'" class="preview-options">
          <div class="preview-option" :class="{ 'is-correct': previewAnswerKeys.includes('R') }">对</div>
          <div class="preview-option" :class="{ 'is-correct': previewAnswerKeys.includes('W') }">错</div>
        </div>
        <div class="preview-answer">
          <span class="preview-label">正确答案：</span>
          <span>{{ previewAnswerText }}</span>
        </div>
        <div v-if="previewDialog.question.analysis || previewAnalysisImages.length" class="preview-analysis">
          <span class="preview-label">解析：</span>
          <span>{{ previewDialog.question.analysis }}</span>
          <div v-if="previewAnalysisImages.length" class="preview-images">
            <el-image
              v-for="(url, i) in previewAnalysisImages"
              :key="url + i"
              :src="url"
              fit="cover"
              :preview-src-list="previewAnalysisImages"
              :initial-index="i"
              preview-teleported
            />
          </div>
        </div>
        <div v-if="previewDialog.question.source || previewDialog.question.syllabusVersion" class="preview-extra-row">
          <span v-if="previewDialog.question.source">来源：{{ previewDialog.question.source }}</span>
          <span v-if="previewDialog.question.syllabusVersion">大纲版本：{{ previewDialog.question.syllabusVersion }}</span>
        </div>
      </div>
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="previewDialog.visible = false">关 闭</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="QuizQuestion" lang="ts">
import { addQuestion, changeQuestionStatus, delQuestion, getQuestion, listQuestion, updateQuestion } from '@/api/quiz/question';
import {
  QUESTION_DIFFICULTY_OPTIONS,
  QUESTION_TYPE_OPTIONS,
  questionDifficultyLabel,
  questionTypeLabel,
  type QuestionForm,
  type QuestionQuery,
  type QuestionVO
} from '@/api/quiz/question/types';
import { listQuestionBank } from '@/api/quiz/questionBank';
import { listChapters } from '@/api/quiz/questionBank';
import type { ChapterVO, QuestionBankVO } from '@/api/quiz/questionBank/types';
import type { QuestionOption } from '@/api/quiz/question/types';
import { useLoading } from '@/hooks/async/useLoading';
import { useFormDialog } from '@/hooks/dialog/useFormDialog';
import { useSearchReset } from '@/hooks/form/useSearchReset';
import { useSearchToggle } from '@/hooks/form/useSearchToggle';
import modal from '@/plugins/modal';
import { parseTime } from '@/utils/ruoyi';
import UrlImageUpload from '@/components/UrlImageUpload/index.vue';

const questionList = ref<QuestionVO[]>([]);
const bankOptions = ref<QuestionBankVO[]>([]);
/** 题库 id → 名称映射 */
const bankNameMap = computed(() => {
  const map: Record<string | number, string> = {};
  bankOptions.value.forEach((b) => {
    map[b.id] = b.name;
  });
  return map;
});
/** 章节拍平选项（跟随表单题库加载） */
const chapterOptions = ref<{ id: string | number; label: string }[]>([]);
const { loading, withLoading } = useLoading(true);
const { showSearch } = useSearchToggle();
const total = ref(0);
const ids = ref<(string | number)[]>([]);

const queryFormRef = ref<ElFormInstance>();
const questionFormRef = ref<ElFormInstance>();

/** 表单结构化编辑状态（提交时序列化为 optionsJson / answerJson） */
interface OptionEdit {
  key: string;
  content: string;
  isCorrect: boolean;
  /** 选项图片（0/1 张，序列化时取首个 URL，FR-C08） */
  imageList: string[];
}
const optionList = ref<OptionEdit[]>([]);
const judgeAnswer = ref('');
const shortAnswerList = ref<string[]>([]);
/** 题干/解析图片 URL 列表（提交时序列化为 JSON 字符串，FR-C08） */
const stemImageList = ref<string[]>([]);
const analysisImageList = ref<string[]>([]);

const initFormData: QuestionForm = {
  id: undefined,
  bankId: undefined,
  chapterId: undefined,
  type: 'SINGLE',
  stem: '',
  optionsJson: undefined,
  answerJson: undefined,
  analysis: '',
  difficulty: 'MEDIUM',
  source: '',
  syllabusVersion: '',
  status: 'DRAFT'
};
const data = reactive<PageData<QuestionForm, QuestionQuery>>({
  form: { ...initFormData },
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    bankId: undefined,
    type: '',
    difficulty: '',
    status: '',
    stem: ''
  },
  rules: {
    bankId: [{ required: true, message: '所属题库不能为空', trigger: 'change' }],
    type: [{ required: true, message: '题型不能为空', trigger: 'change' }],
    stem: [{ required: true, message: '题干不能为空', trigger: 'blur' }],
    difficulty: [{ required: true, message: '难度不能为空', trigger: 'change' }]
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
  formRef: questionFormRef,
  initialFormData: initFormData
});

/** 预览对话框 */
const previewDialog = ref<{ visible: boolean; question?: QuestionVO }>({ visible: false });
const previewStemImages = computed(() => {
  const q = previewDialog.value.question;
  return q?.stemImages ? (safeParseArray(q.stemImages) as string[]) : [];
});
const previewAnalysisImages = computed(() => {
  const q = previewDialog.value.question;
  return q?.analysisImages ? (safeParseArray(q.analysisImages) as string[]) : [];
});
const previewOptions = computed(() => {
  const q = previewDialog.value.question;
  if (!q?.optionsJson) return [];
  try {
    return JSON.parse(q.optionsJson) as QuestionOption[];
  } catch {
    return [];
  }
});
const previewAnswerKeys = computed(() => {
  const q = previewDialog.value.question;
  if (!q?.answerJson) return [];
  try {
    return JSON.parse(q.answerJson) as string[];
  } catch {
    return [];
  }
});
const previewAnswerText = computed(() => {
  if (previewDialog.value.question?.type === 'JUDGE') {
    return previewAnswerKeys.value.includes('R') ? '对' : previewAnswerKeys.value.includes('W') ? '错' : '—';
  }
  if (previewDialog.value.question?.type === 'SHORT_ANSWER') {
    return previewAnswerKeys.value.join('；') || '—';
  }
  return previewAnswerKeys.value.join('') || '—';
});

/** 表格 tag 类型映射 */
const typeTagType = (type: string) =>
  ({ JUDGE: 'info', SINGLE: 'primary', MULTI: 'warning', CASE: 'danger', SHORT_ANSWER: 'success' } as Record<string, string>)[type] || 'info';
const difficultyTagType = (d: string) => ({ EASY: 'success', MEDIUM: 'primary', HARD: 'danger' } as Record<string, string>)[d] || 'info';
const statusTagType = (s: string) => ({ DRAFT: 'info', PUBLISHED: 'success', OFF: 'danger' } as Record<string, string>)[s] || 'info';
const statusLabel = (s: string) => ({ DRAFT: '草稿', PUBLISHED: '已发布', OFF: '已下架' } as Record<string, string>)[s] || s;

/** 查询题目列表 */
const getList = async () => {
  await withLoading(async () => {
    const res = await listQuestion(queryParams.value);
    questionList.value = res.data?.rows || [];
    total.value = res.data?.total || 0;
  });
};
/** 查询题库下拉（含下架） */
const getBankOptions = async () => {
  const res = await listQuestionBank({ pageNum: 1, pageSize: 500 });
  bankOptions.value = res.data?.rows || [];
};
/** 加载题库章节（拍平为路径名） */
const loadChapters = async (bankId?: string | number) => {
  chapterOptions.value = [];
  if (!bankId) return;
  const { data } = await listChapters(bankId);
  const flat: { id: string | number; label: string }[] = [];
  const walk = (nodes: ChapterVO[], prefix: string) => {
    (nodes || []).forEach((n) => {
      flat.push({ id: n.id, label: prefix ? `${prefix} / ${n.name}` : n.name });
      if (n.children?.length) walk(n.children, n.name);
    });
  };
  walk(data || [], '');
  chapterOptions.value = flat;
};
/** 表单题库变化：重置章节并重新加载 */
watch(
  () => form.value.bankId,
  (val) => {
    form.value.chapterId = undefined;
    loadChapters(val);
  }
);
/** 题型切换：重置对应编辑器（回显赋值期间跳过） */
const isRestoring = ref(false);
watch(
  () => form.value.type,
  (type) => {
    if (isRestoring.value) return;
    if (type === 'JUDGE') {
      optionList.value = [];
      shortAnswerList.value = [];
    } else if (type === 'SHORT_ANSWER') {
      optionList.value = [];
      judgeAnswer.value = '';
      if (!shortAnswerList.value.length) shortAnswerList.value = [''];
    } else {
      judgeAnswer.value = '';
      shortAnswerList.value = [];
      if (!optionList.value.length) optionList.value = buildDefaultOptions();
    }
  }
);
/** 默认 4 个空选项 */
const buildDefaultOptions = (): OptionEdit[] => {
  return ['A', 'B', 'C', 'D'].map((key) => ({ key, content: '', isCorrect: false, imageList: [] }));
};
/** 重排选项 key */
const reIndexOptions = () => {
  optionList.value.forEach((opt, index) => {
    opt.key = String.fromCharCode(65 + index);
  });
};
const addOption = () => {
  optionList.value.push({ key: '', content: '', isCorrect: false, imageList: [] });
  reIndexOptions();
};
const removeOption = (index: number) => {
  optionList.value.splice(index, 1);
  reIndexOptions();
};

/** 多选框选中数据 */
const handleSelectionChange = (selection: QuestionVO[]) => {
  ids.value = selection.map((item) => item.id);
};
/** 取消按钮 */
const cancel = () => {
  closeDialog();
};
/** 对话框关闭后重置 */
const handleDialogClosed = () => {
  reset();
  optionList.value = [];
  judgeAnswer.value = '';
  shortAnswerList.value = [];
  stemImageList.value = [];
  analysisImageList.value = [];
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
  reset();
  optionList.value = buildDefaultOptions();
  judgeAnswer.value = '';
  shortAnswerList.value = [];
  stemImageList.value = [];
  analysisImageList.value = [];
  form.value.type = 'SINGLE';
  openDialog('新增题目');
};
/** 修改按钮操作：回显结构化编辑器 */
const handleUpdate = async (row: QuestionVO) => {
  reset();
  const { data: detail } = await getQuestion(row.id);
  isRestoring.value = true;
  Object.assign(form.value, detail);
  optionList.value = [];
  judgeAnswer.value = '';
  shortAnswerList.value = [];
  const answerKeys = detail.answerJson ? safeParseArray(detail.answerJson) : [];
  const options = detail.optionsJson ? (safeParseArray(detail.optionsJson) as unknown as QuestionOption[]) : [];
  if (detail.type === 'JUDGE') {
    judgeAnswer.value = answerKeys[0] || '';
  } else if (detail.type === 'SHORT_ANSWER') {
    shortAnswerList.value = (answerKeys as string[]).length ? (answerKeys as string[]) : [''];
  } else {
    optionList.value = options.map((o) => ({
      key: o.key,
      content: o.content,
      isCorrect: answerKeys.includes(o.key),
      imageList: o.image ? [o.image] : []
    }));
  }
  stemImageList.value = detail.stemImages ? (safeParseArray(detail.stemImages) as string[]) : [];
  analysisImageList.value = detail.analysisImages ? (safeParseArray(detail.analysisImages) as string[]) : [];
  nextTick(() => {
    isRestoring.value = false;
  });
  dialog.value = { visible: true, title: '修改题目' };
};
/** 安全解析 JSON 数组 */
const safeParseArray = (json: string): unknown[] => {
  try {
    const parsed = JSON.parse(json);
    return Array.isArray(parsed) ? parsed : [];
  } catch {
    return [];
  }
};
/** 题型附加校验，返回错误消息（空串表示通过） */
const validateExtra = (): string => {
  const type = form.value.type;
  if (type === 'JUDGE') {
    return judgeAnswer.value ? '' : '请选择判断题正确答案';
  }
  if (type === 'SHORT_ANSWER') {
    const answers = shortAnswerList.value.map((a) => a.trim()).filter(Boolean);
    return answers.length ? '' : '请至少填写一条参考答案';
  }
  // 选择/案例题
  if (optionList.value.length < 2) {
    return '选项至少需要 2 个';
  }
  if (optionList.value.some((o) => !o.content.trim())) {
    return '存在空白选项，请补全或删除';
  }
  const correctCount = optionList.value.filter((o) => o.isCorrect).length;
  if (type === 'SINGLE' && correctCount !== 1) {
    return '单选题需勾选恰好 1 个正确选项';
  }
  if (type !== 'SINGLE' && correctCount < 1) {
    return '请至少勾选 1 个正确选项';
  }
  return '';
};
/** 序列化结构化编辑器到表单 */
const serializeEditor = () => {
  const type = form.value.type;
  form.value.stemImages = stemImageList.value.length ? JSON.stringify(stemImageList.value) : undefined;
  form.value.analysisImages = analysisImageList.value.length ? JSON.stringify(analysisImageList.value) : undefined;
  if (type === 'JUDGE') {
    form.value.optionsJson = undefined;
    form.value.answerJson = JSON.stringify([judgeAnswer.value]);
  } else if (type === 'SHORT_ANSWER') {
    form.value.optionsJson = undefined;
    form.value.answerJson = JSON.stringify(shortAnswerList.value.map((a) => a.trim()).filter(Boolean));
  } else {
    const sorted = optionList.value.map((o, index) => ({
      key: o.key,
      content: o.content.trim(),
      isCorrect: o.isCorrect,
      sort: index + 1,
      image: o.imageList[0] || null
    }));
    form.value.optionsJson = JSON.stringify(sorted);
    form.value.answerJson = JSON.stringify(sorted.filter((o) => o.isCorrect).map((o) => o.key));
  }
};
/** 提交按钮 */
const submitForm = () => {
  questionFormRef.value?.validate(async (valid: boolean) => {
    if (!valid) return;
    const extraError = validateExtra();
    if (extraError) {
      modal.msgError(extraError);
      return;
    }
    serializeEditor();
    form.value.id ? await updateQuestion(form.value) : await addQuestion(form.value);
    modal.msgSuccess('操作成功');
    closeDialog();
    await getList();
  });
};
/** 状态操作（发布/下架/回草稿） */
const handleStatusCommand = async (status: string, row: QuestionVO) => {
  const action = statusLabel(status);
  await modal.confirm(`确认将题目（ID ${row.id}）置为「${action}」？`);
  await changeQuestionStatus(row.id, status as 'DRAFT' | 'PUBLISHED' | 'OFF');
  modal.msgSuccess(`${action}成功`);
  await getList();
};
/** 预览 */
const handlePreview = (row: QuestionVO) => {
  previewDialog.value = { visible: true, question: row };
};
/** 删除按钮操作（行内单个删除或勾选批量删除） */
const handleDelete = async (row?: QuestionVO) => {
  const deleteIds = row ? [row.id] : ids.value;
  const tip = row ? `确认删除题目（ID ${row.id}）？` : `确认删除选中的 ${deleteIds.length} 道题目？`;
  await modal.confirm(`${tip}删除后学员端将立即不可见，且不可恢复。`);
  await delQuestion(deleteIds);
  modal.msgSuccess('删除成功');
  await getList();
};

onMounted(() => {
  getList();
  getBankOptions();
});
</script>

<style lang="scss" scoped>
@use '@/assets/styles/components/page-shell' as pageShell;

@include pageShell.table-crud-page;

.option-editor {
  width: 100%;

  .option-row {
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    gap: 8px;
    margin-bottom: 8px;

    .option-key {
      width: 24px;
      text-align: center;
      font-weight: 600;
      flex-shrink: 0;
    }

    .option-image {
      flex-basis: 100%;
      display: flex;
      align-items: center;
      gap: 8px;
      padding-left: 32px;

      .option-image-label {
        font-size: 12px;
        color: var(--el-text-color-secondary);
        flex-shrink: 0;
      }
    }
  }

  .option-tip {
    color: var(--el-text-color-secondary);
    font-size: 12px;
    margin-top: 4px;
  }
}

.question-preview {
  .preview-meta {
    display: flex;
    align-items: center;
    gap: 8px;
    margin-bottom: 12px;

    .preview-extra {
      color: var(--el-text-color-secondary);
      font-size: 12px;
    }
  }

  .preview-stem {
    font-size: 15px;
    line-height: 1.7;
    margin-bottom: 12px;
    white-space: pre-wrap;
  }

  .preview-images {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
    margin-bottom: 12px;

    .el-image {
      width: 72px;
      height: 72px;
      border-radius: 4px;
      border: 1px solid var(--el-border-color-lighter);
    }
  }

  .preview-option-image {
    width: 48px;
    height: 48px;
    border-radius: 4px;
    border: 1px solid var(--el-border-color-lighter);
    flex-shrink: 0;
  }

  .preview-options {
    margin-bottom: 12px;

    .preview-option {
      display: flex;
      align-items: center;
      justify-content: space-between;
      padding: 8px 12px;
      border-radius: 4px;
      margin-bottom: 6px;
      background: var(--el-fill-color-light);

      &.is-correct {
        background: var(--el-color-success-light-9);
        color: var(--el-color-success);
        font-weight: 600;
      }

      .correct-icon {
        color: var(--el-color-success);
      }
    }
  }

  .preview-answer,
  .preview-analysis {
    margin-bottom: 10px;
    line-height: 1.7;

    .preview-label {
      font-weight: 600;
      color: var(--el-text-color-primary);
    }
  }

  .preview-extra-row {
    display: flex;
    gap: 16px;
    color: var(--el-text-color-secondary);
    font-size: 12px;
  }
}
</style>
