<template>
  <div class="p-2 app-container quiz-question-import-page">
    <!-- 操作说明 -->
    <el-card shadow="hover" class="table-panel">
      <template #header>
        <div class="toolbar-shell">
          <div class="table-heading">
            <span class="panel-kicker">Excel Tools</span>
            <h3>题目 Excel 导入导出</h3>
            <p>FR-AQ02：批量导入仅支持判断/单选/多选三型；逐行校验，合法行入库，非法行整行跳过并汇总原因。</p>
          </div>
          <div class="toolbar-actions">
            <el-button type="primary" plain icon="Download" @click="handleTemplate">下载导入模板</el-button>
            <el-button v-hasPermi="['quiz:question:import']" type="success" plain icon="Upload" @click="importDialog.visible = true">
              批量导入
            </el-button>
            <el-button v-hasPermi="['quiz:question:export']" type="warning" plain icon="Promotion" @click="handleExport">
              按条件导出
            </el-button>
          </div>
        </div>
      </template>

      <el-alert type="info" :closable="false" class="format-alert">
        <template #title>
          Excel 列格式要求（模板已内置表头，请勿修改列名与顺序）
        </template>
        <el-descriptions :column="3" border size="small" class="format-desc">
          <el-descriptions-item label="题库ID">必填，数字，需为已存在题库</el-descriptions-item>
          <el-descriptions-item label="章节名称">可空，按题库+名称匹配，未匹配置空</el-descriptions-item>
          <el-descriptions-item label="题型">判断 / 单选 / 多选</el-descriptions-item>
          <el-descriptions-item label="题干">必填</el-descriptions-item>
          <el-descriptions-item label="选项">
            格式 A.选项内容;B.选项内容（判断题留空）
          </el-descriptions-item>
          <el-descriptions-item label="正确答案">单选如 A，多选如 AB，判断题填 对 / 错</el-descriptions-item>
          <el-descriptions-item label="解析">可空</el-descriptions-item>
          <el-descriptions-item label="难度">简单 / 中等 / 困难，默认中等</el-descriptions-item>
          <el-descriptions-item label="来源">可空</el-descriptions-item>
        </el-descriptions>
      </el-alert>

      <div class="import-tips">
        <p>导入的题目初始为「已发布」状态，题库冗余题目数自动累加；单次建议不超过 1000 行。</p>
      </div>
    </el-card>

    <!-- 导出筛选条件 -->
    <el-card shadow="hover" class="search-panel">
      <template #header>
        <div class="panel-heading">
          <div>
            <span class="panel-kicker">Export Filters</span>
            <h3>导出筛选条件（可选）</h3>
          </div>
        </div>
      </template>
      <el-form :inline="true" class="query-form">
        <el-form-item label="所属题库">
          <el-select v-model="exportFilters.bankId" placeholder="全部题库" clearable filterable style="width: 220px">
            <el-option v-for="b in bankOptions" :key="b.id" :label="b.name" :value="b.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="题型">
          <el-select v-model="exportFilters.type" placeholder="全部题型" clearable style="width: 120px">
            <el-option label="判断" value="JUDGE" />
            <el-option label="单选" value="SINGLE" />
            <el-option label="多选" value="MULTI" />
            <el-option label="案例" value="CASE" />
            <el-option label="简答" value="SHORT_ANSWER" />
          </el-select>
        </el-form-item>
        <el-form-item label="难度">
          <el-select v-model="exportFilters.difficulty" placeholder="全部难度" clearable style="width: 120px">
            <el-option label="简单" value="EASY" />
            <el-option label="中等" value="MEDIUM" />
            <el-option label="困难" value="HARD" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="exportFilters.status" placeholder="全部" clearable style="width: 120px">
            <el-option label="草稿" value="DRAFT" />
            <el-option label="已发布" value="PUBLISHED" />
            <el-option label="已下架" value="OFF" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button v-hasPermi="['quiz:question:export']" type="warning" icon="Promotion" @click="handleExport">
            导出 Excel
          </el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 上传对话框 -->
    <el-dialog v-model="importDialog.visible" title="题目批量导入" width="400px" append-to-body>
      <el-upload
        ref="uploadRef"
        class="upload-demo"
        drag
        multiple
        :action="upload.url"
        :headers="upload.headers"
        :limit="1"
        :on-success="handleUploadSuccess"
        :on-error="handleUploadError"
        :auto-upload="false"
        accept=".xlsx, .xls"
      >
        <el-icon class="el-icon--upload"><upload-filled /></el-icon>
        <div class="el-upload__text">将 Excel 文件拖到此处，或<em>点击上传</em></div>
        <template #tip>
          <div class="el-upload__tip text-center">
            仅允许导入 xls、xlsx 格式文件。
            <el-link type="primary" :underline="false" style="font-size: 12px; vertical-align: baseline" @click="handleTemplate">
              下载模板
            </el-link>
          </div>
        </template>
      </el-upload>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" :loading="importDialog.uploading" @click="submitFile">确 定</el-button>
          <el-button @click="importDialog.visible = false">取 消</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="QuizQuestionImport" lang="ts">
import { listQuestionBank } from '@/api/quiz/questionBank';
import type { QuestionBankVO } from '@/api/quiz/questionBank/types';
import { download as requestDownload, globalHeaders } from '@/utils/request';
import modal from '@/plugins/modal';
import { reactive, ref } from 'vue';

const bankOptions = ref<QuestionBankVO[]>([]);
const uploadRef = ref<ElUploadInstance>();

const importDialog = reactive({
  visible: false,
  uploading: false
});
const upload = reactive({
  url: import.meta.env.VITE_APP_BASE_API + '/quiz/question/import/importData',
  headers: globalHeaders()
});
/** 导出筛选条件 */
const exportFilters = reactive({
  bankId: undefined as string | number | undefined,
  type: '',
  difficulty: '',
  status: ''
});

/** 文件上传成功处理 */
const handleUploadSuccess = (res: any) => {
  importDialog.uploading = false;
  uploadRef.value?.clearFiles();
  if (res.code === 200) {
    modal.alert(res.data || '导入完成');
  } else {
    modal.msgError(res.msg || '导入失败');
  }
};
/** 文件上传失败处理 */
const handleUploadError = () => {
  importDialog.uploading = false;
  modal.msgError('导入失败，请稍后重试');
};
/** 提交上传文件 */
const submitFile = () => {
  const uploadInstance = uploadRef.value as any;
  if (!uploadInstance) return;
  const files = uploadInstance.uploadFiles || [];
  if (files.length === 0) {
    modal.msgWarning('请先选择要导入的 Excel 文件');
    return;
  }
  importDialog.uploading = true;
  uploadRef.value?.submit();
};
/** 下载模板 */
const handleTemplate = () => {
  requestDownload('quiz/question/import/template', {}, `题目导入模板_${new Date().getTime()}.xlsx`);
};
/** 按条件导出 */
const handleExport = () => {
  const { bankId, type, difficulty, status } = exportFilters;
  requestDownload('quiz/question/import/export', { bankId, type, difficulty, status }, `题库_${new Date().getTime()}.xlsx`);
};

onMounted(() => {
  // 全量题库（核对题库 ID 用）
  listQuestionBank({ pageNum: 1, pageSize: 500 }).then((res) => {
    bankOptions.value = res.data?.rows || [];
  });
});
</script>

<style lang="scss" scoped>
@use '@/assets/styles/components/page-shell' as pageShell;

@include pageShell.table-crud-page;

.format-alert {
  margin-bottom: 12px;
}

.format-desc {
  margin-top: 12px;
}

.import-tips {
  color: var(--el-text-color-secondary);
  font-size: 12px;
  margin-top: 12px;

  p {
    margin: 0;
  }
}
</style>
