<template>
  <div class="p-2 app-container quiz-video-page">
    <el-card shadow="hover" class="table-panel">
      <template #header>
        <div class="toolbar-shell">
          <div class="table-heading">
            <span class="panel-kicker">Quiz Module</span>
            <h3>视频课程管理</h3>
            <p>章节 / 课时 / 试看 / 上下架；上传至 MinIO 私有桶自动转码 720P HLS，未转码完成不可上架（FR-AV01~AV07 / AV13）</p>
          </div>
        </div>
      </template>

      <!-- 课程与章节选择 -->
      <el-form :inline="true" class="filter-bar">
        <el-form-item label="课程">
          <el-select v-model="query.courseId" filterable placeholder="选择课程" style="width: 280px" @change="handleCourseChange">
            <el-option v-for="c in courseOptions" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="章节">
          <el-select v-model="query.chapterId" clearable placeholder="全部章节" style="width: 220px" @change="loadVideos">
            <el-option v-for="ch in chapterOptions" :key="ch.id" :label="ch.name" :value="ch.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="转码状态">
          <el-select v-model="query.transcodeStatus" clearable placeholder="全部" style="width: 140px" @change="loadVideos">
            <el-option label="待转码" value="PENDING" />
            <el-option label="转码中" value="PROCESSING" />
            <el-option label="已转码" value="SUCCESS" />
            <el-option label="转码失败" value="FAILED" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button v-hasPermi="['quiz:video:add']" :disabled="!query.courseId" @click="chapterVisible = true">新增章节</el-button>
          <el-button v-hasPermi="['quiz:video:add']" type="primary" :disabled="!query.courseId" @click="openForm()">新增课时</el-button>
          <el-button v-hasPermi="['quiz:video:edit']" :disabled="!query.courseId || !chapterOptions.length" @click="openTaskDialog">任务点配置</el-button>
        </el-form-item>
      </el-form>

      <!-- 课时表格 -->
      <el-table v-loading="loading" :data="videoList" border>
        <el-table-column prop="title" label="课时标题" min-width="200" show-overflow-tooltip />
        <el-table-column label="所属章节" min-width="150">
          <template #default="{ row }">{{ chapterName(row.chapterId) }}</template>
        </el-table-column>
        <el-table-column label="时长" width="90" align="center">
          <template #default="{ row }">{{ formatDuration(row.duration) }}</template>
        </el-table-column>
        <el-table-column label="试看" width="90" align="center">
          <template #default="{ row }">
            <el-switch
              :model-value="row.freeTrial === 1"
              @change="(v: boolean) => toggleTrial(row, v)"
            />
          </template>
        </el-table-column>
        <el-table-column label="转码" width="110" align="center">
          <template #default="{ row }">
            <el-tooltip
              :disabled="row.transcodeStatus !== 'FAILED' || !row.transcodeError"
              :content="row.transcodeError"
              placement="top"
            >
              <el-tag :type="transcodeTagType(row.transcodeStatus)" size="small">{{ transcodeText(row.transcodeStatus) }}</el-tag>
            </el-tooltip>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="row.status === 'ON' ? 'success' : 'info'">{{ row.status === 'ON' ? '上架' : '下架' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="视频" min-width="180" show-overflow-tooltip>
          <template #default="{ row }">
            <span v-if="row.fileUrl" class="file-key">{{ row.fileUrl }}</span>
            <el-tag v-else type="warning" size="small">未上传</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="310" fixed="right">
          <template #default="{ row }">
            <el-button
              v-hasPermi="['quiz:video:list']"
              link
              type="primary"
              :disabled="!row.fileUrl && !row.hlsUrl"
              @click="handlePreview(row)"
            >
              播放
            </el-button>
            <el-button v-hasPermi="['quiz:video:edit']" link type="primary" @click="openForm(row)">编辑</el-button>
            <el-button v-hasPermi="['quiz:video:edit']" link :type="row.status === 'ON' ? 'warning' : 'success'" @click="toggleStatus(row)">
              {{ row.status === 'ON' ? '下架' : '上架' }}
            </el-button>
            <el-button
              v-if="row.transcodeStatus === 'FAILED' || row.transcodeStatus === 'PENDING'"
              v-hasPermi="['quiz:video:edit']"
              link
              type="warning"
              @click="handleRetryTranscode(row)"
            >
              重试转码
            </el-button>
            <el-button v-hasPermi="['quiz:video:remove']" link type="danger" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
        <template #empty>
          <el-empty :image-size="100" :description="query.courseId ? '暂无课时，点击「新增课时」上传视频' : '请先选择课程'" />
        </template>
      </el-table>
    </el-card>

    <!-- 新增章节 -->
    <el-dialog v-model="chapterVisible" title="新增章节" width="420px">
      <el-form label-width="80px">
        <el-form-item label="章节名称" required>
          <el-input v-model="chapterForm.name" maxlength="128" placeholder="如：第一章 安全用电基础" />
        </el-form-item>
        <el-form-item label="排序号">
          <el-input-number v-model="chapterForm.sort" :min="0" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="chapterVisible = false">取消</el-button>
        <el-button type="primary" @click="submitChapter">确定</el-button>
      </template>
    </el-dialog>

    <!-- 章节任务点配置（FR-V10/V11） -->
    <el-dialog v-model="taskVisible" title="章节任务点配置" width="680px" @closed="taskList = []">
      <el-alert
        type="info"
        :closable="false"
        show-icon
        title="任务点用于「顺序解锁」课程的章节解锁判定：学员完成本章全部任务点后本章才算完成，下一章随之解锁；未配置任务点的章节视为已完成。"
      />
      <el-form label-width="80px" class="task-form">
        <el-form-item label="章节" required>
          <el-select v-model="taskChapterId" style="width: 100%" @change="loadTasks">
            <el-option v-for="ch in chapterOptions" :key="ch.id" :label="ch.name" :value="ch.id" />
          </el-select>
        </el-form-item>
      </el-form>
      <el-table :data="taskList" border>
        <el-table-column label="任务类型" width="240">
          <template #default="{ row }">
            <el-select v-model="row.type" @change="handleTaskTypeChange(row)">
              <el-option label="视频观看（看完本章全部课时）" value="VIDEO" />
              <el-option label="章节练习（做满 N 道题）" value="PRACTICE" />
              <el-option label="模拟考试（通过 N 次）" value="EXAM" />
            </el-select>
          </template>
        </el-table-column>
        <el-table-column label="目标值" width="150" align="center">
          <template #default="{ row }">
            <el-input-number
              v-model="row.targetValue"
              :min="1"
              :max="10000"
              :disabled="row.type === 'VIDEO'"
              controls-position="right"
              style="width: 100%"
            />
          </template>
        </el-table-column>
        <el-table-column label="说明">
          <template #default="{ row }">
            <span class="task-desc">{{ taskDesc(row.type) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="80" align="center">
          <template #default="{ $index }">
            <el-button link type="danger" @click="taskList.splice($index, 1)">删除</el-button>
          </template>
        </el-table-column>
        <template #empty>
          <el-empty :image-size="60" description="本章暂无任务点，点击下方按钮添加" />
        </template>
      </el-table>
      <div class="task-add-row">
        <el-button plain icon="Plus" :disabled="!taskChapterId" @click="addTaskRow">添加任务点</el-button>
      </div>
      <template #footer>
        <el-button @click="taskVisible = false">取消</el-button>
        <el-button type="primary" :loading="taskSaving" :disabled="!taskChapterId" @click="submitTasks">保存</el-button>
      </template>
    </el-dialog>

    <!-- 视频预览 -->
    <el-dialog v-model="previewVisible" :title="previewTitle" width="760px" destroy-on-close @closed="previewUrl = ''">
      <div v-loading="previewLoading" class="preview-box">
        <video v-if="previewUrl" :src="previewUrl" controls autoplay class="preview-player"></video>
      </div>
    </el-dialog>

    <!-- 课时编辑（含 MinIO 上传） -->
    <el-dialog v-model="formVisible" :title="form.id ? '编辑课时' : '新增课时'" width="560px">
      <el-form label-width="90px">
        <el-form-item label="课时标题" required>
          <el-input v-model="form.title" maxlength="128" />
        </el-form-item>
        <el-form-item label="所属章节" required>
          <el-select v-model="form.chapterId" style="width: 100%">
            <el-option v-for="ch in chapterOptions" :key="ch.id" :label="ch.name" :value="ch.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="时长（秒）">
          <el-input-number v-model="form.duration" :min="0" />
        </el-form-item>
        <el-form-item label="排序号">
          <el-input-number v-model="form.sort" :min="0" />
        </el-form-item>
        <el-form-item label="免费试看">
          <el-switch v-model="form.freeTrial" :active-value="1" :inactive-value="0" />
        </el-form-item>
        <el-form-item label="视频文件">
          <div class="upload-box">
            <el-upload :http-request="handleUpload" :show-file-list="false" accept=".mp4,.mov">
              <el-button :loading="uploading" type="primary" plain>{{ uploading ? '上传中…' : '上传视频' }}</el-button>
            </el-upload>
            <div v-if="form.fileUrl" class="file-key uploaded">已绑定：{{ form.fileUrl }}</div>
            <div v-else class="upload-tip">支持 mp4 / mov，上传至 MinIO 私有桶，播放需签名鉴权</div>
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="formVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitForm">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="QuizVideo" lang="ts">
// 视频课程管理：章节 + 课时 + MinIO 上传（后端 /quiz/video/**）
import { onMounted, onUnmounted, reactive, ref } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import { listCourse } from '@/api/quiz/course';
import type { CourseVO } from '@/api/quiz/course/types';
import {
  addChapter, addVideo, changeVideoStatus, changeVideoTrial, delVideos,
  getVideoPreviewUrl, listChapter, listTask, listVideo, retryTranscode, saveTask, updateVideo, uploadVideo
} from '@/api/quiz/video';
import type { ChapterForm, ChapterVO, TaskForm, TaskVO, VideoForm, VideoVO } from '@/api/quiz/video/types';

const courseOptions = ref<CourseVO[]>([]);
const chapterOptions = ref<ChapterVO[]>([]);
const videoList = ref<VideoVO[]>([]);
const loading = ref(false);

const query = reactive<{ courseId?: string; chapterId?: string; transcodeStatus?: string }>({
  courseId: undefined,
  chapterId: undefined,
  transcodeStatus: undefined
});

const chapterVisible = ref(false);
const chapterForm = reactive<ChapterForm>({ courseId: '', name: '', sort: 0 });

const formVisible = ref(false);
const saving = ref(false);
const uploading = ref(false);
const form = reactive<VideoForm>({ courseId: '', chapterId: '', title: '', duration: 0, fileUrl: '', freeTrial: 0, sort: 0 });

// 视频预览
const previewVisible = ref(false);
const previewLoading = ref(false);
const previewUrl = ref('');
const previewTitle = ref('视频预览');

async function handlePreview(row: VideoVO) {
  previewTitle.value = row.title || '视频预览';
  previewUrl.value = '';
  previewVisible.value = true;
  previewLoading.value = true;
  try {
    const res = await getVideoPreviewUrl(row.id);
    if (!res.data) {
      ElMessage.warning('该课时尚未上传视频');
      previewVisible.value = false;
      return;
    }
    previewUrl.value = res.data;
  } catch (e) {
    previewVisible.value = false;
  } finally {
    previewLoading.value = false;
  }
}

// 章节任务点配置（FR-V10/V11）
const taskVisible = ref(false);
const taskChapterId = ref<string>();
const taskList = ref<TaskForm[]>([]);
const taskSaving = ref(false);

onMounted(async () => {
  const res = await listCourse({ pageNum: 1, pageSize: 100 });
  courseOptions.value = res.data?.rows || [];
  if (courseOptions.value.length) {
    query.courseId = courseOptions.value[0].id;
    await handleCourseChange();
  }
});

async function handleCourseChange() {
  query.chapterId = undefined;
  await Promise.all([loadChapters(), loadVideos()]);
}

async function loadChapters() {
  if (!query.courseId) return;
  const res = await listChapter(query.courseId);
  chapterOptions.value = res.data || [];
}

async function loadVideos() {
  if (!query.courseId) {
    videoList.value = [];
    return;
  }
  loading.value = true;
  try {
    const res = await listVideo({
      courseId: query.courseId,
      chapterId: query.chapterId,
      transcodeStatus: query.transcodeStatus,
      pageNum: 1,
      pageSize: 100
    });
    videoList.value = res.data?.rows || [];
    scheduleTranscodePolling();
  } finally {
    loading.value = false;
  }
}

// ---------- 转码状态自动刷新 ----------
// 列表存在待转码/转码中的课时时每 10 秒轮询一次，全部终态（成功/失败）后停止
let transcodeTimer: ReturnType<typeof setInterval> | undefined;

function scheduleTranscodePolling() {
  const inFlight = videoList.value.some((v) => v.transcodeStatus === 'PENDING' || v.transcodeStatus === 'PROCESSING');
  if (!inFlight) {
    stopTranscodePolling();
    return;
  }
  if (!transcodeTimer) {
    transcodeTimer = setInterval(async () => {
      // 轮询静默刷新：不触发表格 loading，弹窗/筛选操作期间跳过
      if (saving.value || uploading.value) return;
      const res = await listVideo({
        courseId: query.courseId,
        chapterId: query.chapterId,
        transcodeStatus: query.transcodeStatus,
        pageNum: 1,
        pageSize: 100
      });
      const rows = res.data?.rows || [];
      const stillInFlight = rows.some((v) => v.transcodeStatus === 'PENDING' || v.transcodeStatus === 'PROCESSING');
      const changed = JSON.stringify(rows.map((r: VideoVO) => [r.id, r.transcodeStatus, r.duration])) !==
        JSON.stringify(videoList.value.map((r) => [r.id, r.transcodeStatus, r.duration]));
      videoList.value = rows;
      if (!stillInFlight) {
        stopTranscodePolling();
      }
      if (changed && !stillInFlight) {
        ElMessage.success('转码已全部完成');
      }
    }, 10000);
  }
}

function stopTranscodePolling() {
  if (transcodeTimer) {
    clearInterval(transcodeTimer);
    transcodeTimer = undefined;
  }
}

onUnmounted(stopTranscodePolling);

function chapterName(chapterId: string) {
  return chapterOptions.value.find((c) => c.id === chapterId)?.name || '-';
}

function formatDuration(sec: number) {
  if (!sec) return '0分钟';
  return `${Math.floor(sec / 60)}分${sec % 60}秒`;
}

async function submitChapter() {
  if (!chapterForm.name) {
    ElMessage.warning('请填写章节名称');
    return;
  }
  chapterForm.courseId = query.courseId!;
  await addChapter(chapterForm);
  ElMessage.success('章节已创建');
  chapterVisible.value = false;
  chapterForm.name = '';
  chapterForm.sort = 0;
  await loadChapters();
}

function openForm(row?: VideoVO) {
  Object.assign(form, row
    ? { id: row.id, courseId: row.courseId, chapterId: row.chapterId, title: row.title, duration: row.duration, fileUrl: row.fileUrl, freeTrial: row.freeTrial, sort: row.sort, status: row.status }
    : { id: undefined, courseId: query.courseId, chapterId: query.chapterId || chapterOptions.value[0]?.id, title: '', duration: 0, fileUrl: '', freeTrial: 0, sort: 0, status: 'ON' });
  formVisible.value = true;
}

async function handleUpload({ file }: { file: File }) {
  uploading.value = true;
  try {
    const res = await uploadVideo(file);
    form.fileUrl = res.data;
    // 上传后浏览器自动探测视频时长并填充（保存时可修改；后端转码成功时会兜底回填）
    const duration = await readVideoDuration(file);
    if (duration > 0) {
      form.duration = Math.round(duration);
      ElMessage.success(`视频已上传至 MinIO，已识别时长 ${formatDuration(form.duration)}`);
    } else {
      ElMessage.success('视频已上传至 MinIO（时长将由转码完成后自动识别）');
    }
  } finally {
    uploading.value = false;
  }
}

/** 通过 video 元素读取视频元数据时长（秒），失败返回 0 */
function readVideoDuration(file: File): Promise<number> {
  return new Promise((resolve) => {
    const url = URL.createObjectURL(file);
    const video = document.createElement('video');
    video.preload = 'metadata';
    video.onloadedmetadata = () => {
      URL.revokeObjectURL(url);
      resolve(Number.isFinite(video.duration) ? video.duration : 0);
    };
    video.onerror = () => {
      URL.revokeObjectURL(url);
      resolve(0);
    };
    video.src = url;
  });
}

async function submitForm() {
  if (!form.title || !form.chapterId) {
    ElMessage.warning('请填写标题并选择章节');
    return;
  }
  saving.value = true;
  try {
    if (form.id) {
      await updateVideo(form);
    } else {
      await addVideo(form);
    }
    ElMessage.success('已保存');
    formVisible.value = false;
    await loadVideos();
  } finally {
    saving.value = false;
  }
}

async function toggleStatus(row: VideoVO) {
  await changeVideoStatus(row.id, row.status === 'ON' ? 'OFF' : 'ON');
  await loadVideos();
}

// ---------- 转码状态（FR-AV02/AV13） ----------

const transcodeStatusText: Record<string, string> = {
  PENDING: '待转码',
  PROCESSING: '转码中',
  SUCCESS: '已转码',
  FAILED: '失败'
};
const transcodeStatusTag: Record<string, string> = {
  PENDING: 'warning',
  PROCESSING: 'primary',
  SUCCESS: 'success',
  FAILED: 'danger'
};

function transcodeText(status?: string) {
  return transcodeStatusText[status || ''] || '-';
}

function transcodeTagType(status?: string) {
  return transcodeStatusTag[status || ''] || 'info';
}

/** 重试转码：FAILED / 长时间 PENDING（执行器停用）的课时重新入队，无需重传视频 */
async function handleRetryTranscode(row: VideoVO) {
  await ElMessageBox.confirm(`确认将课时「${row.title}」重新排队转码？`, '重试转码', { type: 'warning' });
  await retryTranscode(row.id);
  ElMessage.success('已重新排队，约 1 分钟内自动转码');
  await loadVideos();
}

// ---------- 章节任务点（FR-V10/V11） ----------

const taskTypeDesc: Record<string, string> = {
  VIDEO: '学员看完本章全部上架课时（单课观看 ≥90% 记完成），无需填写目标值',
  PRACTICE: '课程内去重做满 N 道题（含答错），即算完成本任务',
  EXAM: '课程关联模拟考试通过次数达到 N 次，即算完成本任务'
};

function taskDesc(type: string) {
  return taskTypeDesc[type] || '';
}

function openTaskDialog() {
  taskChapterId.value = query.chapterId || chapterOptions.value[0]?.id;
  taskVisible.value = true;
  loadTasks();
}

async function loadTasks() {
  if (!taskChapterId.value) return;
  taskList.value = [];
  const res = await listTask(taskChapterId.value);
  taskList.value = (res.data || []).map((t: TaskVO) => ({ type: t.type, targetValue: t.targetValue }));
}

function addTaskRow() {
  taskList.value.push({ type: 'VIDEO', targetValue: 1 });
}

function handleTaskTypeChange(row: TaskForm) {
  if (row.type === 'VIDEO') {
    row.targetValue = 1;
  } else if (row.type === 'EXAM') {
    row.targetValue = 1;
  } else {
    row.targetValue = 30;
  }
}

async function submitTasks() {
  if (!taskChapterId.value) return;
  const types = taskList.value.map((t) => t.type);
  if (new Set(types).size !== types.length) {
    ElMessage.warning('同一任务类型重复配置，请合并或删除');
    return;
  }
  taskSaving.value = true;
  try {
    await saveTask(taskChapterId.value, taskList.value);
    ElMessage.success('任务点已保存');
    taskVisible.value = false;
  } finally {
    taskSaving.value = false;
  }
}

async function toggleTrial(row: VideoVO, value: boolean) {
  await changeVideoTrial(row.id, value ? 1 : 0);
  await loadVideos();
}

async function handleDelete(row: VideoVO) {
  await ElMessageBox.confirm(`确认删除课时「${row.title}」？`, '提示', { type: 'warning' });
  await delVideos(row.id);
  ElMessage.success('已删除');
  await loadVideos();
}
</script>

<style lang="scss" scoped>
@use '@/assets/styles/components/page-shell' as pageShell;

@include pageShell.table-crud-page;

.filter-bar {
  margin-bottom: 12px;
}

.task-form {
  margin-top: 12px;
}

.task-desc {
  font-size: 12px;
  color: #909399;
}

.task-add-row {
  margin-top: 8px;
}

.file-key {
  font-size: 12px;
  color: #909399;
  word-break: break-all;
}

.preview-box {
  min-height: 240px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #000;
  border-radius: 6px;
  overflow: hidden;
}

.preview-player {
  width: 100%;
  max-height: 480px;
  display: block;
  background: #000;
}

.upload-box {
  display: flex;
  flex-direction: column;
  gap: 8px;

  .uploaded {
    color: #67c23a;
  }

  .upload-tip {
    font-size: 12px;
    color: #909399;
  }
}
</style>
