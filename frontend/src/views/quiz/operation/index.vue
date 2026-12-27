<template>
  <div class="p-2 app-container quiz-operation-page">
    <el-card shadow="hover" class="table-panel">
      <template #header>
        <div class="toolbar-shell">
          <div class="table-heading">
            <span class="panel-kicker">Operation Content</span>
            <h3>运营内容管理</h3>
            <p>小程序首页 Banner、公告与每日一练排期配置（需求 7.12）。</p>
          </div>
        </div>
      </template>

      <el-tabs v-model="activeTab" class="operation-tabs">
        <!-- ==================== Banner ==================== -->
        <el-tab-pane label="Banner 管理" name="banner">
          <el-form :inline="true" class="query-form tab-toolbar">
            <el-form-item label="状态">
              <el-select v-model="bannerStatusFilter" placeholder="全部" clearable style="width: 120px" @change="getBannerList">
                <el-option label="上线" value="ON" />
                <el-option label="下线" value="OFF" />
              </el-select>
            </el-form-item>
            <el-form-item>
              <el-button v-hasPermi="['quiz:operation:add']" type="primary" plain icon="Plus" @click="handleBannerAdd">新增</el-button>
              <el-button
                v-hasPermi="['quiz:operation:remove']"
                type="danger"
                plain
                icon="Delete"
                :disabled="bannerIds.length === 0"
                @click="handleBannerDelete()"
              >
                删除
              </el-button>
              <el-button icon="Refresh" @click="getBannerList">刷新</el-button>
            </el-form-item>
          </el-form>

          <el-table v-loading="bannerLoading" border class="data-table" :data="bannerList" @selection-change="handleBannerSelectionChange">
            <el-table-column type="selection" width="50" align="center" />
            <el-table-column label="图片" align="center" width="110">
              <template #default="scope">
                <el-image
                  v-if="scope.row.image"
                  :src="scope.row.image"
                  :preview-src-list="[scope.row.image]"
                  preview-teleported
                  fit="cover"
                  class="banner-thumb"
                />
                <span v-else>—</span>
              </template>
            </el-table-column>
            <el-table-column label="标题" align="left" prop="title" min-width="140" :show-overflow-tooltip="true">
              <template #default="scope">
                <span>{{ scope.row.title || '—' }}</span>
              </template>
            </el-table-column>
            <el-table-column label="跳转" align="left" min-width="180" :show-overflow-tooltip="true">
              <template #default="scope">
                <span>{{ bannerLinkTypeLabel(scope.row.linkType) }}<template v-if="scope.row.linkType !== 'NONE' && scope.row.linkValue">（{{ scope.row.linkValue }}）</template></span>
              </template>
            </el-table-column>
            <el-table-column label="排序" align="center" prop="sort" width="70" />
            <el-table-column label="状态" align="center" prop="status" width="85">
              <template #default="scope">
                <el-tag :type="scope.row.status === 'ON' ? 'success' : 'info'">{{ scope.row.status === 'ON' ? '上线' : '下线' }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="创建时间" align="center" width="160">
              <template #default="scope">
                <span>{{ parseTime(scope.row.createdAt, '{y}-{m}-{d} {h}:{i}') || '—' }}</span>
              </template>
            </el-table-column>
            <el-table-column label="操作" align="center" width="150" class-name="small-padding fixed-width">
              <template #default="scope">
                <el-tooltip content="修改" placement="top">
                  <el-button v-hasPermi="['quiz:operation:edit']" link type="primary" icon="Edit" @click="handleBannerUpdate(scope.row)"></el-button>
                </el-tooltip>
                <el-tooltip :content="scope.row.status === 'ON' ? '下线' : '上线'" placement="top">
                  <el-button
                    v-hasPermi="['quiz:operation:edit']"
                    link
                    :type="scope.row.status === 'ON' ? 'danger' : 'success'"
                    :icon="scope.row.status === 'ON' ? 'CircleClose' : 'CircleCheck'"
                    @click="handleBannerToggle(scope.row)"
                  ></el-button>
                </el-tooltip>
                <el-tooltip content="删除" placement="top">
                  <el-button v-hasPermi="['quiz:operation:remove']" link type="danger" icon="Delete" @click="handleBannerDelete(scope.row)"></el-button>
                </el-tooltip>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <!-- ==================== 公告 ==================== -->
        <el-tab-pane label="公告管理" name="announcement">
          <el-form :inline="true" class="query-form tab-toolbar">
            <el-form-item label="标题">
              <el-input v-model="announcementQuery.title" placeholder="请输入公告标题" clearable style="width: 180px" @keyup.enter="handleAnnouncementQuery" />
            </el-form-item>
            <el-form-item label="状态">
              <el-select v-model="announcementQuery.status" placeholder="全部" clearable style="width: 110px">
                <el-option label="上线" value="ON" />
                <el-option label="下线" value="OFF" />
              </el-select>
            </el-form-item>
            <el-form-item>
              <el-button type="primary" icon="Search" @click="handleAnnouncementQuery">搜索</el-button>
              <el-button icon="Refresh" @click="resetAnnouncementQuery">重置</el-button>
            </el-form-item>
            <el-form-item>
              <el-button v-hasPermi="['quiz:operation:add']" type="primary" plain icon="Plus" @click="handleAnnouncementAdd">新增</el-button>
            </el-form-item>
          </el-form>

          <el-table v-loading="announcementLoading" border class="data-table" :data="announcementList">
            <el-table-column label="ID" align="center" prop="id" width="80" />
            <el-table-column label="标题" align="left" prop="title" min-width="180" :show-overflow-tooltip="true" />
            <el-table-column label="展示时段" align="center" width="300" :show-overflow-tooltip="true">
              <template #default="scope">
                <span>{{ scope.row.startAt || '不限' }} ~ {{ scope.row.endAt || '不限' }}</span>
              </template>
            </el-table-column>
            <el-table-column label="状态" align="center" prop="status" width="85">
              <template #default="scope">
                <el-tag :type="scope.row.status === 'ON' ? 'success' : 'info'">{{ scope.row.status === 'ON' ? '上线' : '下线' }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="创建时间" align="center" width="160">
              <template #default="scope">
                <span>{{ parseTime(scope.row.createdAt, '{y}-{m}-{d} {h}:{i}') || '—' }}</span>
              </template>
            </el-table-column>
            <el-table-column label="操作" align="center" width="150" class-name="small-padding fixed-width">
              <template #default="scope">
                <el-tooltip content="修改" placement="top">
                  <el-button v-hasPermi="['quiz:operation:edit']" link type="primary" icon="Edit" @click="handleAnnouncementUpdate(scope.row)"></el-button>
                </el-tooltip>
                <el-tooltip :content="scope.row.status === 'ON' ? '下线' : '上线'" placement="top">
                  <el-button
                    v-hasPermi="['quiz:operation:edit']"
                    link
                    :type="scope.row.status === 'ON' ? 'danger' : 'success'"
                    :icon="scope.row.status === 'ON' ? 'CircleClose' : 'CircleCheck'"
                    @click="handleAnnouncementToggle(scope.row)"
                  ></el-button>
                </el-tooltip>
                <el-tooltip content="删除" placement="top">
                  <el-button v-hasPermi="['quiz:operation:remove']" link type="danger" icon="Delete" @click="handleAnnouncementDelete(scope.row)"></el-button>
                </el-tooltip>
              </template>
            </el-table-column>
          </el-table>

          <pagination
            v-show="announcementTotal > 0"
            v-model:page="announcementQuery.pageNum"
            v-model:limit="announcementQuery.pageSize"
            :total="announcementTotal"
            @pagination="getAnnouncementList"
          />
        </el-tab-pane>

        <!-- ==================== 每日一练 ==================== -->
        <el-tab-pane label="每日一练" name="daily">
          <el-form :inline="true" class="query-form tab-toolbar">
            <el-form-item label="课程">
              <el-select v-model="dailyQuery.courseId" placeholder="全部课程" clearable filterable style="width: 200px">
                <el-option v-for="c in courseOptions" :key="c.id" :label="c.name" :value="c.id" />
              </el-select>
            </el-form-item>
            <el-form-item label="日期">
              <el-date-picker
                v-model="dailyDateRange"
                type="daterange"
                value-format="YYYY-MM-DD"
                range-separator="至"
                start-placeholder="开始日期"
                end-placeholder="结束日期"
                style="width: 240px"
                @change="handleDailyQuery"
              />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" icon="Search" @click="handleDailyQuery">搜索</el-button>
              <el-button icon="Refresh" @click="resetDailyQuery">重置</el-button>
            </el-form-item>
            <el-form-item>
              <el-button v-hasPermi="['quiz:operation:add']" type="primary" plain icon="Plus" @click="handleDailyAdd">新增</el-button>
            </el-form-item>
          </el-form>

          <el-table v-loading="dailyLoading" border class="data-table" :data="dailyList">
            <el-table-column label="日期" align="center" prop="challengeDate" width="120" />
            <el-table-column label="课程" align="left" prop="courseName" min-width="160" :show-overflow-tooltip="true">
              <template #default="scope">
                <span>{{ scope.row.courseName || '—' }}</span>
              </template>
            </el-table-column>
            <el-table-column label="题数" align="center" width="70">
              <template #default="scope">
                <span>{{ parseQuestionIds(scope.row.questionIds).length }}</span>
              </template>
            </el-table-column>
            <el-table-column label="题目ID列表" align="left" min-width="200" :show-overflow-tooltip="true">
              <template #default="scope">
                <span>{{ parseQuestionIds(scope.row.questionIds).join('、') || '—' }}</span>
              </template>
            </el-table-column>
            <el-table-column label="创建时间" align="center" width="160">
              <template #default="scope">
                <span>{{ parseTime(scope.row.createdAt, '{y}-{m}-{d} {h}:{i}') || '—' }}</span>
              </template>
            </el-table-column>
            <el-table-column label="操作" align="center" width="90" class-name="small-padding fixed-width">
              <template #default="scope">
                <el-tooltip content="删除" placement="top">
                  <el-button v-hasPermi="['quiz:operation:remove']" link type="danger" icon="Delete" @click="handleDailyDelete(scope.row)"></el-button>
                </el-tooltip>
              </template>
            </el-table-column>
          </el-table>

          <pagination
            v-show="dailyTotal > 0"
            v-model:page="dailyQuery.pageNum"
            v-model:limit="dailyQuery.pageSize"
            :total="dailyTotal"
            @pagination="getDailyList"
          />
        </el-tab-pane>

        <!-- ==================== 协议管理 ==================== -->
        <el-tab-pane label="协议管理" name="agreement">
          <el-form :inline="true" class="query-form tab-toolbar">
            <el-form-item label="状态">
              <el-select v-model="agreementStatusFilter" placeholder="全部" clearable style="width: 120px" @change="getAgreementList">
                <el-option label="上线" value="ON" />
                <el-option label="下线" value="OFF" />
              </el-select>
            </el-form-item>
            <el-form-item>
              <el-button v-hasPermi="['quiz:operation:add']" type="primary" plain icon="Plus" @click="handleAgreementAdd">新增</el-button>
              <el-button icon="Refresh" @click="getAgreementList">刷新</el-button>
            </el-form-item>
          </el-form>

          <el-table v-loading="agreementLoading" border class="data-table" :data="agreementList">
            <el-table-column label="协议类型" align="center" width="130">
              <template #default="scope">
                <el-tag type="primary">{{ agreementTypeLabel(scope.row.type) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="标题" align="left" prop="title" min-width="180" :show-overflow-tooltip="true" />
            <el-table-column label="状态" align="center" prop="status" width="85">
              <template #default="scope">
                <el-tag :type="scope.row.status === 'ON' ? 'success' : 'info'">{{ scope.row.status === 'ON' ? '上线' : '下线' }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="更新时间" align="center" width="160">
              <template #default="scope">
                <span>{{ parseTime(scope.row.updatedAt, '{y}-{m}-{d} {h}:{i}') || '—' }}</span>
              </template>
            </el-table-column>
            <el-table-column label="操作" align="center" width="150" class-name="small-padding fixed-width">
              <template #default="scope">
                <el-tooltip content="修改" placement="top">
                  <el-button v-hasPermi="['quiz:operation:edit']" link type="primary" icon="Edit" @click="handleAgreementUpdate(scope.row)"></el-button>
                </el-tooltip>
                <el-tooltip :content="scope.row.status === 'ON' ? '下线' : '上线'" placement="top">
                  <el-button
                    v-hasPermi="['quiz:operation:edit']"
                    link
                    :type="scope.row.status === 'ON' ? 'danger' : 'success'"
                    :icon="scope.row.status === 'ON' ? 'CircleClose' : 'CircleCheck'"
                    @click="handleAgreementToggle(scope.row)"
                  ></el-button>
                </el-tooltip>
                <el-tooltip content="删除" placement="top">
                  <el-button v-hasPermi="['quiz:operation:remove']" link type="danger" icon="Delete" @click="handleAgreementDelete(scope.row)"></el-button>
                </el-tooltip>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <!-- ==================== 客服信息 ==================== -->
        <el-tab-pane label="客服信息" name="customerService" lazy>
          <el-form ref="serviceFormRef" v-loading="serviceLoading" :model="serviceForm" label-width="110px" class="service-form">
            <el-form-item label="客服电话">
              <el-input v-model="serviceForm.phone" placeholder="如 400-000-0000（选填）" maxlength="32" style="width: 320px" />
            </el-form-item>
            <el-form-item label="客服微信号">
              <el-input v-model="serviceForm.wechatId" placeholder="学员可复制添加（选填）" maxlength="64" style="width: 320px" />
            </el-form-item>
            <el-form-item label="服务时间">
              <el-input v-model="serviceForm.workTime" placeholder="如 工作日 9:00-18:00（选填）" maxlength="128" style="width: 320px" />
            </el-form-item>
            <el-form-item label="二维码图片">
              <el-input v-model="serviceForm.qrCode" placeholder="客服二维码图片 URL（选填）" maxlength="500" style="width: 320px" />
              <el-image v-if="serviceForm.qrCode" :src="serviceForm.qrCode" :preview-src-list="[serviceForm.qrCode]" preview-teleported fit="cover" class="banner-thumb service-thumb" />
            </el-form-item>
            <el-form-item label="展示状态">
              <el-radio-group v-model="serviceForm.status">
                <el-radio value="ON">展示</el-radio>
                <el-radio value="OFF">隐藏</el-radio>
              </el-radio-group>
            </el-form-item>
            <el-form-item>
              <el-button v-hasPermi="['quiz:operation:edit']" type="primary" :loading="serviceSaving" @click="submitServiceForm">保存</el-button>
              <span class="service-tip">小程序「我的-联系客服」页展示；隐藏后小程序不展示客服卡片。</span>
            </el-form-item>
          </el-form>
        </el-tab-pane>
      </el-tabs>
    </el-card>

    <!-- Banner 表单对话框 -->
    <el-dialog v-model="bannerDialog.visible" :title="bannerDialog.title" width="560px" append-to-body destroy-on-close @closed="resetBannerForm">
      <el-form ref="bannerFormRef" :model="bannerForm" :rules="bannerRules" label-width="90px">
        <el-form-item label="图片地址" prop="image">
          <el-input v-model="bannerForm.image" placeholder="请输入图片 URL（OSS 地址）" maxlength="500" />
        </el-form-item>
        <el-form-item label="图片预览">
          <el-image v-if="bannerForm.image" :src="bannerForm.image" fit="cover" class="banner-thumb banner-form-thumb" />
          <span v-else class="banner-thumb-placeholder">暂无图片</span>
        </el-form-item>
        <el-form-item label="标题" prop="title">
          <el-input v-model="bannerForm.title" placeholder="如：新课上线（选填）" maxlength="64" />
        </el-form-item>
        <el-form-item label="跳转类型" prop="linkType">
          <el-radio-group v-model="bannerForm.linkType">
            <el-radio v-for="t in BANNER_LINK_TYPE_OPTIONS" :key="t.value" :value="t.value">{{ t.label }}</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item v-if="bannerForm.linkType !== 'NONE'" label="跳转目标" prop="linkValue">
          <el-input v-model="bannerForm.linkValue" placeholder="课程 id 或公告 id" maxlength="128" />
        </el-form-item>
        <el-form-item label="排序号" prop="sort">
          <el-input-number v-model="bannerForm.sort" :min="0" :max="9999" controls-position="right" />
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-radio-group v-model="bannerForm.status">
            <el-radio value="ON">上线</el-radio>
            <el-radio value="OFF">下线</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="submitBannerForm">确 定</el-button>
          <el-button @click="bannerDialog.visible = false">取 消</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- 公告表单对话框 -->
    <el-dialog v-model="announcementDialog.visible" :title="announcementDialog.title" width="720px" append-to-body destroy-on-close top="8vh" @closed="resetAnnouncementForm">
      <el-form ref="announcementFormRef" :model="announcementForm" :rules="announcementRules" label-width="100px">
        <el-form-item label="公告标题" prop="title">
          <el-input v-model="announcementForm.title" placeholder="请输入公告标题" maxlength="128" />
        </el-form-item>
        <el-form-item label="公告内容" prop="content">
          <editor v-model="announcementForm.content" :min-height="192" />
        </el-form-item>
        <el-form-item label="开始展示" prop="startAt">
          <el-date-picker v-model="announcementForm.startAt" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" placeholder="不填则不限" style="width: 220px" />
        </el-form-item>
        <el-form-item label="结束展示" prop="endAt">
          <el-date-picker v-model="announcementForm.endAt" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" placeholder="不填则不限" style="width: 220px" />
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-radio-group v-model="announcementForm.status">
            <el-radio value="ON">上线</el-radio>
            <el-radio value="OFF">下线</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="submitAnnouncementForm">确 定</el-button>
          <el-button @click="announcementDialog.visible = false">取 消</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- 每日一练表单对话框 -->
    <el-dialog v-model="dailyDialog.visible" title="新增每日一练" width="560px" append-to-body destroy-on-close @closed="resetDailyForm">
      <el-form ref="dailyFormRef" :model="dailyForm" :rules="dailyRules" label-width="90px">
        <el-form-item label="练习日期" prop="challengeDate">
          <el-date-picker v-model="dailyForm.challengeDate" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 220px" />
        </el-form-item>
        <el-form-item label="课程" prop="courseId">
          <el-select v-model="dailyForm.courseId" placeholder="请选择课程" filterable style="width: 100%">
            <el-option v-for="c in courseOptions" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="题目列表" required>
          <div class="question-ids-editor">
            <div v-for="(qid, index) in dailyQuestionIds" :key="index" class="qid-row">
              <el-input v-model="dailyQuestionIds[index]" placeholder="题目 ID" style="width: 220px" />
              <el-button link type="danger" icon="Delete" :disabled="dailyQuestionIds.length <= 1" @click="dailyQuestionIds.splice(index, 1)"></el-button>
            </div>
            <el-button type="primary" plain icon="Plus" size="small" @click="dailyQuestionIds.push('')">添加题目</el-button>
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" :loading="dailyDialog.loading" @click="submitDailyForm">确 定</el-button>
          <el-button @click="dailyDialog.visible = false">取 消</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- 协议表单对话框 -->
    <el-dialog v-model="agreementDialog.visible" :title="agreementDialog.title" width="720px" append-to-body destroy-on-close top="8vh" @closed="resetAgreementForm">
      <el-form ref="agreementFormRef" :model="agreementForm" :rules="agreementRules" label-width="100px">
        <el-form-item label="协议类型" prop="type">
          <el-select v-if="!agreementForm.id" v-model="agreementForm.type" placeholder="请选择协议类型" style="width: 260px">
            <el-option v-for="t in availableAgreementTypes" :key="t.value" :label="t.label" :value="t.value" />
          </el-select>
          <el-tag v-else type="primary">{{ agreementTypeLabel(agreementForm.type) }}</el-tag>
        </el-form-item>
        <el-form-item label="协议标题" prop="title">
          <el-input v-model="agreementForm.title" placeholder="如：用户服务协议" maxlength="128" />
        </el-form-item>
        <el-form-item label="协议内容" prop="content">
          <editor v-model="agreementForm.content" :min-height="192" />
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-radio-group v-model="agreementForm.status">
            <el-radio value="ON">上线</el-radio>
            <el-radio value="OFF">下线</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="submitAgreementForm">确 定</el-button>
          <el-button @click="agreementDialog.visible = false">取 消</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="QuizOperation" lang="ts">
import {
  addAgreement,
  addAnnouncement,
  addBanner,
  addDailyChallenge,
  changeAgreementStatus,
  changeAnnouncementStatus,
  changeBannerStatus,
  delAgreement,
  delAnnouncement,
  delBanner,
  delDailyChallenge,
  getAgreement,
  getAnnouncement,
  getCustomerService,
  listAgreement,
  listAnnouncement,
  listBanner,
  listDailyChallenge,
  saveCustomerService,
  updateAgreement,
  updateAnnouncement,
  updateBanner
} from '@/api/quiz/operation';
import type {
  AgreementForm,
  AgreementVO,
  AnnouncementForm,
  AnnouncementQuery,
  AnnouncementVO,
  BannerForm,
  BannerVO,
  CustomerServiceForm,
  DailyChallengeQuery,
  DailyChallengeVO
} from '@/api/quiz/operation/types';
import { AGREEMENT_TYPE_OPTIONS, BANNER_LINK_TYPE_OPTIONS, agreementTypeLabel, bannerLinkTypeLabel, parseQuestionIds } from '@/api/quiz/operation/types';
import { listCourse } from '@/api/quiz/course';
import type { CourseVO } from '@/api/quiz/course/types';
import { useLoading } from '@/hooks/async/useLoading';
import modal from '@/plugins/modal';
import { parseTime } from '@/utils/ruoyi';

const activeTab = ref('banner');
const courseOptions = ref<CourseVO[]>([]);

/** ==================== Banner ==================== */
const bannerList = ref<BannerVO[]>([]);
const bannerIds = ref<(string | number)[]>([]);
const bannerStatusFilter = ref<string>('');
const { loading: bannerLoading, withLoading: withBannerLoading } = useLoading(false);

const bannerFormRef = ref<ElFormInstance>();
const initBannerForm: BannerForm = {
  id: undefined,
  image: '',
  linkType: 'NONE',
  linkValue: '',
  title: '',
  sort: 0,
  status: 'ON'
};
const bannerForm = reactive<BannerForm>({ ...initBannerForm });
const bannerRules = {
  image: [{ required: true, message: '图片地址不能为空', trigger: 'blur' }]
};
const bannerDialog = reactive<{ visible: boolean; title: string }>({ visible: false, title: '' });

const getBannerList = async () => {
  await withBannerLoading(async () => {
    const res = await listBanner(bannerStatusFilter.value || undefined);
    bannerList.value = res.data || [];
  });
};
const handleBannerSelectionChange = (selection: BannerVO[]) => {
  bannerIds.value = selection.map((item) => item.id);
};
const resetBannerForm = () => {
  Object.assign(bannerForm, { ...initBannerForm });
};
const handleBannerAdd = () => {
  resetBannerForm();
  bannerDialog.title = '新增 Banner';
  bannerDialog.visible = true;
};
const handleBannerUpdate = (row: BannerVO) => {
  Object.assign(bannerForm, {
    id: row.id,
    image: row.image,
    linkType: row.linkType || 'NONE',
    linkValue: row.linkValue || '',
    title: row.title || '',
    sort: row.sort ?? 0,
    status: row.status || 'ON'
  });
  bannerDialog.title = '修改 Banner';
  bannerDialog.visible = true;
};
const submitBannerForm = () => {
  bannerFormRef.value?.validate(async (valid: boolean) => {
    if (!valid) return;
    const payload = { ...bannerForm, linkValue: bannerForm.linkType === 'NONE' ? '' : bannerForm.linkValue };
    bannerForm.id ? await updateBanner(payload) : await addBanner(payload);
    modal.msgSuccess('操作成功');
    bannerDialog.visible = false;
    await getBannerList();
  });
};
const handleBannerToggle = async (row: BannerVO) => {
  const next = row.status === 'ON' ? 'OFF' : 'ON';
  const action = next === 'ON' ? '上线' : '下线';
  await modal.confirm(`确认将 Banner「${row.title || row.id}」${action}？`);
  await changeBannerStatus(row.id, next);
  modal.msgSuccess(`${action}成功`);
  await getBannerList();
};
const handleBannerDelete = async (row?: BannerVO) => {
  const deleteIds = row ? [row.id] : bannerIds.value;
  await modal.confirm(`确认删除选中的 ${deleteIds.length} 个 Banner？`);
  await delBanner(deleteIds);
  modal.msgSuccess('删除成功');
  await getBannerList();
};

/** ==================== 公告 ==================== */
const announcementList = ref<AnnouncementVO[]>([]);
const announcementTotal = ref(0);
const { loading: announcementLoading, withLoading: withAnnouncementLoading } = useLoading(false);

const announcementFormRef = ref<ElFormInstance>();
const initAnnouncementForm: AnnouncementForm = {
  id: undefined,
  title: '',
  content: '',
  startAt: undefined,
  endAt: undefined,
  status: 'ON'
};
const announcementForm = reactive<AnnouncementForm>({ ...initAnnouncementForm });
const announcementRules = {
  title: [{ required: true, message: '公告标题不能为空', trigger: 'blur' }],
  content: [{ required: true, message: '公告内容不能为空', trigger: 'blur' }]
};
const announcementDialog = reactive<{ visible: boolean; title: string }>({ visible: false, title: '' });

const announcementQuery = ref<AnnouncementQuery>({
  pageNum: 1,
  pageSize: 10,
  title: '',
  status: ''
});

const getAnnouncementList = async () => {
  await withAnnouncementLoading(async () => {
    const res = await listAnnouncement(announcementQuery.value);
    announcementList.value = res.data?.rows || [];
    announcementTotal.value = res.data?.total || 0;
  });
};
const handleAnnouncementQuery = () => {
  announcementQuery.value.pageNum = 1;
  getAnnouncementList();
};
const resetAnnouncementQuery = () => {
  announcementQuery.value = { pageNum: 1, pageSize: 10, title: '', status: '' };
  getAnnouncementList();
};
const resetAnnouncementForm = () => {
  Object.assign(announcementForm, { ...initAnnouncementForm });
};
const handleAnnouncementAdd = () => {
  resetAnnouncementForm();
  announcementDialog.title = '新增公告';
  announcementDialog.visible = true;
};
const handleAnnouncementUpdate = async (row: AnnouncementVO) => {
  const { data: detail } = await getAnnouncement(row.id);
  Object.assign(announcementForm, {
    id: row.id,
    title: detail?.title || row.title,
    content: detail?.content || '',
    startAt: detail?.startAt || undefined,
    endAt: detail?.endAt || undefined,
    status: detail?.status || row.status || 'ON'
  });
  announcementDialog.title = '修改公告';
  announcementDialog.visible = true;
};
const submitAnnouncementForm = () => {
  announcementFormRef.value?.validate(async (valid: boolean) => {
    if (!valid) return;
    announcementForm.id ? await updateAnnouncement({ ...announcementForm }) : await addAnnouncement({ ...announcementForm });
    modal.msgSuccess('操作成功');
    announcementDialog.visible = false;
    await getAnnouncementList();
  });
};
const handleAnnouncementToggle = async (row: AnnouncementVO) => {
  const next = row.status === 'ON' ? 'OFF' : 'ON';
  const action = next === 'ON' ? '上线' : '下线';
  await modal.confirm(`确认将公告「${row.title}」${action}？`);
  await changeAnnouncementStatus(row.id, next);
  modal.msgSuccess(`${action}成功`);
  await getAnnouncementList();
};
const handleAnnouncementDelete = async (row: AnnouncementVO) => {
  await modal.confirm(`确认删除公告「${row.title}」？`);
  await delAnnouncement(row.id);
  modal.msgSuccess('删除成功');
  await getAnnouncementList();
};

/** ==================== 每日一练 ==================== */
const dailyList = ref<DailyChallengeVO[]>([]);
const dailyTotal = ref(0);
const { loading: dailyLoading, withLoading: withDailyLoading } = useLoading(false);
const dailyDateRange = ref<[string, string] | null>(null);

const dailyFormRef = ref<ElFormInstance>();
const dailyDialog = reactive<{ visible: boolean; loading: boolean }>({ visible: false, loading: false });
const dailyForm = reactive<{ challengeDate?: string; courseId: string | number | undefined }>({
  challengeDate: undefined,
  courseId: undefined
});
const dailyRules = {
  challengeDate: [{ required: true, message: '练习日期不能为空', trigger: 'change' }],
  courseId: [{ required: true, message: '课程不能为空', trigger: 'change' }]
};
const dailyQuestionIds = ref<string[]>(['']);

const dailyQuery = ref<DailyChallengeQuery>({
  pageNum: 1,
  pageSize: 10,
  courseId: undefined,
  beginTime: undefined,
  endTime: undefined
});

const getDailyList = async () => {
  await withDailyLoading(async () => {
    const res = await listDailyChallenge(dailyQuery.value);
    dailyList.value = res.data?.rows || [];
    dailyTotal.value = res.data?.total || 0;
  });
};
const handleDailyQuery = () => {
  dailyQuery.value.pageNum = 1;
  dailyQuery.value.beginTime = dailyDateRange.value?.[0];
  dailyQuery.value.endTime = dailyDateRange.value?.[1];
  getDailyList();
};
const resetDailyQuery = () => {
  dailyDateRange.value = null;
  dailyQuery.value = { pageNum: 1, pageSize: 10, courseId: undefined, beginTime: undefined, endTime: undefined };
  getDailyList();
};
const resetDailyForm = () => {
  dailyForm.challengeDate = undefined;
  dailyForm.courseId = undefined;
  dailyQuestionIds.value = [''];
};
const handleDailyAdd = () => {
  resetDailyForm();
  dailyDialog.visible = true;
};
const submitDailyForm = () => {
  dailyFormRef.value?.validate(async (valid: boolean) => {
    if (!valid) return;
    const qids = dailyQuestionIds.value.map((q) => q.trim()).filter((q) => q !== '');
    if (qids.length === 0) {
      modal.msgError('请至少填写一个题目 ID');
      return;
    }
    dailyDialog.loading = true;
    try {
      await addDailyChallenge({
        challengeDate: dailyForm.challengeDate as string,
        courseId: dailyForm.courseId as string | number,
        questionIds: JSON.stringify(qids)
      });
      modal.msgSuccess('新增成功');
      dailyDialog.visible = false;
      await getDailyList();
    } finally {
      dailyDialog.loading = false;
    }
  });
};
const handleDailyDelete = async (row: DailyChallengeVO) => {
  await modal.confirm(`确认删除 ${row.challengeDate}「${row.courseName || '课程'}」的每日一练？`);
  await delDailyChallenge(row.id);
  modal.msgSuccess('删除成功');
  await getDailyList();
};

/** ==================== 协议管理（FR-AC06） ==================== */
const agreementList = ref<AgreementVO[]>([]);
const agreementStatusFilter = ref<string>('');
const { loading: agreementLoading, withLoading: withAgreementLoading } = useLoading(false);

const agreementFormRef = ref<ElFormInstance>();
const initAgreementForm: AgreementForm = {
  id: undefined,
  type: undefined,
  title: '',
  content: '',
  status: 'ON'
};
const agreementForm = reactive<AgreementForm>({ ...initAgreementForm });
const agreementRules = {
  type: [{ required: true, message: '协议类型不能为空', trigger: 'change' }],
  title: [{ required: true, message: '协议标题不能为空', trigger: 'blur' }],
  content: [{ required: true, message: '协议内容不能为空', trigger: 'blur' }]
};
const agreementDialog = reactive<{ visible: boolean; title: string }>({ visible: false, title: '' });

/** 新增时只展示未占用的协议类型 */
const availableAgreementTypes = computed(() => {
  const used = new Set(agreementList.value.map((a) => a.type));
  return AGREEMENT_TYPE_OPTIONS.filter((t) => !used.has(t.value));
});

const getAgreementList = async () => {
  await withAgreementLoading(async () => {
    const res = await listAgreement(agreementStatusFilter.value || undefined);
    agreementList.value = res.data || [];
  });
};
const resetAgreementForm = () => {
  Object.assign(agreementForm, { ...initAgreementForm });
};
const handleAgreementAdd = () => {
  resetAgreementForm();
  agreementDialog.title = '新增协议';
  agreementDialog.visible = true;
};
const handleAgreementUpdate = async (row: AgreementVO) => {
  const { data: detail } = await getAgreement(row.id);
  Object.assign(agreementForm, {
    id: row.id,
    type: detail?.type || row.type,
    title: detail?.title || row.title,
    content: detail?.content || '',
    status: detail?.status || row.status || 'ON'
  });
  agreementDialog.title = '修改协议';
  agreementDialog.visible = true;
};
const submitAgreementForm = () => {
  agreementFormRef.value?.validate(async (valid: boolean) => {
    if (!valid) return;
    agreementForm.id ? await updateAgreement({ ...agreementForm }) : await addAgreement({ ...agreementForm });
    modal.msgSuccess('操作成功');
    agreementDialog.visible = false;
    await getAgreementList();
  });
};
const handleAgreementToggle = async (row: AgreementVO) => {
  const next = row.status === 'ON' ? 'OFF' : 'ON';
  const action = next === 'ON' ? '上线' : '下线';
  await modal.confirm(`确认将「${row.title}」${action}？${next === 'OFF' ? '下线后小程序对应入口将不再展示该协议。' : ''}`);
  await changeAgreementStatus(row.id, next);
  modal.msgSuccess(`${action}成功`);
  await getAgreementList();
};
const handleAgreementDelete = async (row: AgreementVO) => {
  await modal.confirm(`确认删除协议「${row.title}」？删除后小程序对应入口将提示协议暂未配置。`);
  await delAgreement(row.id);
  modal.msgSuccess('删除成功');
  await getAgreementList();
};

/** ==================== 客服信息（FR-AC05） ==================== */
const serviceFormRef = ref<ElFormInstance>();
const serviceForm = reactive<CustomerServiceForm>({
  phone: '',
  wechatId: '',
  workTime: '',
  qrCode: '',
  status: 'ON'
});
const { loading: serviceLoading, withLoading: withServiceLoading } = useLoading(false);
const serviceSaving = ref(false);

const getServiceInfo = async () => {
  await withServiceLoading(async () => {
    const res = await getCustomerService();
    const data = res.data;
    Object.assign(serviceForm, {
      phone: data?.phone || '',
      wechatId: data?.wechatId || '',
      workTime: data?.workTime || '',
      qrCode: data?.qrCode || '',
      status: data?.status || 'ON'
    });
  });
};
const submitServiceForm = async () => {
  serviceSaving.value = true;
  try {
    await saveCustomerService({ ...serviceForm });
    modal.msgSuccess('保存成功');
    await getServiceInfo();
  } finally {
    serviceSaving.value = false;
  }
};

/** ==================== 初始化 ==================== */
onMounted(() => {
  getBannerList();
  listCourse({ pageNum: 1, pageSize: 500 }).then((res) => {
    courseOptions.value = res.data?.rows || [];
  });
});

watch(activeTab, (tab) => {
  if (tab === 'announcement' && announcementList.value.length === 0 && announcementTotal.value === 0) {
    getAnnouncementList();
  } else if (tab === 'daily' && dailyList.value.length === 0 && dailyTotal.value === 0) {
    getDailyList();
  } else if (tab === 'agreement' && agreementList.value.length === 0) {
    getAgreementList();
  } else if (tab === 'customerService') {
    getServiceInfo();
  }
});
</script>

<style lang="scss" scoped>
@use '@/assets/styles/components/page-shell' as pageShell;

@include pageShell.table-crud-page;

.operation-tabs {
  .tab-toolbar {
    margin-bottom: 4px;
  }
}

.banner-thumb {
  width: 80px;
  height: 45px;
  border-radius: 4px;
  display: block;
}

.banner-form-thumb {
  width: 160px;
  height: 90px;
}

.banner-thumb-placeholder {
  font-size: 12px;
  color: var(--el-text-color-secondary);
}

.question-ids-editor {
  .qid-row {
    display: flex;
    align-items: center;
    gap: 8px;
    margin-bottom: 8px;
  }
}

.service-form {
  max-width: 560px;
  padding-top: 4px;
}

.service-thumb {
  margin-left: 12px;
}

.service-tip {
  margin-left: 12px;
  color: var(--el-text-color-secondary);
  font-size: 12px;
}
</style>
