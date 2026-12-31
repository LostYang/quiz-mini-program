package org.dromara.quiz.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.domain.R;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.web.core.BaseController;
import org.dromara.quiz.domain.Course;
import org.dromara.quiz.domain.CourseVideo;
import org.dromara.quiz.domain.CourseVideoChapter;
import org.dromara.quiz.domain.VideoTask;
import org.dromara.quiz.domain.bo.CourseVideoBo;
import org.dromara.quiz.domain.bo.CourseVideoChapterBo;
import org.dromara.quiz.domain.bo.VideoTaskBo;
import org.dromara.quiz.domain.vo.CourseVideoChapterVo;
import org.dromara.quiz.domain.vo.CourseVideoVo;
import org.dromara.quiz.domain.vo.VideoTaskVo;
import org.dromara.quiz.mapper.CourseMapper;
import org.dromara.quiz.mapper.CourseVideoChapterMapper;
import org.dromara.quiz.mapper.CourseVideoMapper;
import org.dromara.quiz.mapper.VideoTaskMapper;
import org.dromara.quiz.service.VideoStorageService;
import org.dromara.quiz.service.VideoTranscodeService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.Arrays;
import java.util.List;

/**
 * 视频课程管理（管理端，章节 + 课时两级资源）
 * <p>
 * 课时新增/修改/删除后均会回写课程表的冗余统计（videoCount / totalDuration）。
 *
 * @author quiz
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/quiz/video")
public class VideoController extends BaseController {

    private final CourseVideoChapterMapper chapterMapper;
    private final CourseVideoMapper videoMapper;
    private final CourseMapper courseMapper;
    private final VideoTaskMapper taskMapper;
    private final VideoStorageService videoStorageService;
    private final VideoTranscodeService videoTranscodeService;

    /**
     * 章节列表（不分页，按课程查询）
     */
    @SaCheckPermission("quiz:video:list")
    @GetMapping("/chapter/list")
    public R<List<CourseVideoChapterVo>> chapterList(@RequestParam(required = false) Long courseId) {
        List<CourseVideoChapterVo> list = chapterMapper.selectVoList(
            Wrappers.lambdaQuery(CourseVideoChapter.class)
                .eq(courseId != null, CourseVideoChapter::getCourseId, courseId)
                .orderByAsc(CourseVideoChapter::getSort));
        return R.ok(list);
    }

    /**
     * 新增章节（状态默认 ON）
     */
    @SaCheckPermission("quiz:video:add")
    @Log(title = "视频章节管理", businessType = BusinessType.INSERT)
    @PostMapping("/chapter")
    public R<Void> addChapter(@Validated @RequestBody CourseVideoChapterBo bo) {
        CourseVideoChapter chapter = MapstructUtils.convert(bo, CourseVideoChapter.class);
        chapter.setStatus("ON");
        chapterMapper.insert(chapter);
        return R.ok();
    }

    /**
     * 修改章节
     */
    @SaCheckPermission("quiz:video:edit")
    @Log(title = "视频章节管理", businessType = BusinessType.UPDATE)
    @PutMapping("/chapter")
    public R<Void> editChapter(@Validated @RequestBody CourseVideoChapterBo bo) {
        if (bo.getId() == null) {
            return R.fail("章节 id 不能为空");
        }
        chapterMapper.updateById(MapstructUtils.convert(bo, CourseVideoChapter.class));
        return R.ok();
    }

    /**
     * 删除章节（章节下存在课时则拒绝）
     */
    @SaCheckPermission("quiz:video:remove")
    @Log(title = "视频章节管理", businessType = BusinessType.DELETE)
    @DeleteMapping("/chapter/{id}")
    public R<Void> removeChapter(@PathVariable Long id) {
        if (videoMapper.selectCount(Wrappers.lambdaQuery(CourseVideo.class)
            .eq(CourseVideo::getChapterId, id)) > 0) {
            return R.fail("章节下存在课时，无法删除");
        }
        chapterMapper.deleteById(id);
        taskMapper.delete(Wrappers.lambdaQuery(VideoTask.class).eq(VideoTask::getChapterId, id));
        return R.ok();
    }

    // ==================== 章节任务点（FR-V10/V11） ====================

    /**
     * 章节任务点列表（按章节查询，sort 升序）
     */
    @SaCheckPermission("quiz:video:list")
    @GetMapping("/task/list")
    public R<List<VideoTaskVo>> taskList(@RequestParam Long chapterId) {
        List<VideoTaskVo> list = taskMapper.selectVoList(Wrappers.lambdaQuery(VideoTask.class)
            .eq(VideoTask::getChapterId, chapterId)
            .orderByAsc(VideoTask::getSort));
        return R.ok(list);
    }

    /**
     * 保存章节任务点（整章覆盖：删除旧配置后按提交顺序重建；课程须为顺序解锁模式才有意义）
     */
    @SaCheckPermission("quiz:video:edit")
    @Log(title = "章节任务点", businessType = BusinessType.UPDATE)
    @PutMapping("/task/{chapterId}")
    public R<Void> saveTasks(@PathVariable Long chapterId, @Validated @RequestBody List<VideoTaskBo> tasks) {
        CourseVideoChapter chapter = chapterMapper.selectById(chapterId);
        if (chapter == null) {
            return R.fail("章节不存在");
        }
        taskMapper.delete(Wrappers.lambdaQuery(VideoTask.class).eq(VideoTask::getChapterId, chapterId));
        int sort = 0;
        for (VideoTaskBo bo : tasks) {
            VideoTask task = MapstructUtils.convert(bo, VideoTask.class);
            task.setId(null);
            task.setChapterId(chapterId);
            task.setSort(sort++);
            taskMapper.insert(task);
        }
        return R.ok();
    }

    /**
     * 课时分页查询
     */
    @SaCheckPermission("quiz:video:list")
    @GetMapping("/list")
    public R<PageResult<CourseVideoVo>> list(CourseVideoBo bo,
                                             @RequestParam(required = false) String transcodeStatus,
                                             PageQuery pageQuery) {
        LambdaQueryWrapper<CourseVideo> lqw = Wrappers.lambdaQuery(CourseVideo.class)
            .eq(bo.getCourseId() != null, CourseVideo::getCourseId, bo.getCourseId())
            .eq(bo.getChapterId() != null, CourseVideo::getChapterId, bo.getChapterId())
            .like(StrUtil.isNotBlank(bo.getTitle()), CourseVideo::getTitle, bo.getTitle())
            .eq(StrUtil.isNotBlank(bo.getStatus()), CourseVideo::getStatus, bo.getStatus())
            .eq(StrUtil.isNotBlank(transcodeStatus), CourseVideo::getTranscodeStatus, transcodeStatus)
            .orderByAsc(CourseVideo::getSort)
            .orderByDesc(CourseVideo::getId);
        Page<CourseVideoVo> page = videoMapper.selectVoPage(pageQuery.build(), lqw);
        return R.ok(PageResult.build(page.getRecords(), page.getTotal()));
    }

    /**
     * 课时详情
     */
    @SaCheckPermission("quiz:video:query")
    @GetMapping("/{id}")
    public R<CourseVideoVo> detail(@PathVariable Long id) {
        return R.ok(videoMapper.selectVoById(id));
    }

    /**
     * 管理端预览播放地址：外链直出；MinIO 私有桶对象返回短时签名 URL
     */
    @SaCheckPermission("quiz:video:list")
    @GetMapping("/{id}/preview-url")
    public R<String> previewUrl(@PathVariable Long id) {
        CourseVideo video = videoMapper.selectById(id);
        if (video == null) {
            return R.fail("课时不存在");
        }
        String source = StrUtil.isNotBlank(video.getFileUrl()) ? video.getFileUrl() : video.getHlsUrl();
        if (StrUtil.isBlank(source)) {
            return R.fail("该课时尚未上传视频");
        }
        if (source.startsWith("http://") || source.startsWith("https://")) {
            return R.ok("获取成功", source);
        }
        return R.ok("获取成功", videoStorageService.presignPlayUrl(source));
    }

    /**
     * 新增课时（转码状态默认 PENDING、版本默认 1、状态默认 ON）
     */
    @SaCheckPermission("quiz:video:add")
    @Log(title = "视频课时管理", businessType = BusinessType.INSERT)
    @PostMapping
    public R<Void> add(@Validated @RequestBody CourseVideoBo bo) {
        CourseVideo video = MapstructUtils.convert(bo, CourseVideo.class);
        video.setTranscodeStatus("PENDING");
        video.setVersion(1);
        video.setStatus(StrUtil.blankToDefault(bo.getStatus(), "ON"));
        videoMapper.insert(video);
        recalcCourseStats(video.getCourseId());
        return R.ok();
    }

    /**
     * 修改课时（转码状态与版本不允许直接修改；视频地址变更时版本+1 并重置为待转码）
     */
    @SaCheckPermission("quiz:video:edit")
    @Log(title = "视频课时管理", businessType = BusinessType.UPDATE)
    @PutMapping
    public R<Void> edit(@Validated @RequestBody CourseVideoBo bo) {
        if (bo.getId() == null) {
            return R.fail("课时 id 不能为空");
        }
        CourseVideo old = videoMapper.selectById(bo.getId());
        if (old == null) {
            return R.fail("课时不存在");
        }
        CourseVideo video = MapstructUtils.convert(bo, CourseVideo.class);
        if (bo.getFileUrl() != null && !bo.getFileUrl().equals(old.getFileUrl())) {
            video.setVersion(old.getVersion() + 1);
            video.setTranscodeStatus("PENDING");
        }
        // 显式上架动作校验（FR-AV13：未转码完成不可发布；替换新视频必然处于待转码态）
        if ("ON".equals(bo.getStatus()) && !"ON".equals(old.getStatus())) {
            String effectiveUrl = bo.getFileUrl() != null ? bo.getFileUrl() : old.getFileUrl();
            String blocked = publishBlockReason(effectiveUrl, old.getTranscodeStatus());
            if (blocked != null) {
                return R.fail(blocked);
            }
        }
        videoMapper.updateById(video);
        // 课程变更时新旧课程均需重算统计
        recalcCourseStats(old.getCourseId());
        if (!bo.getCourseId().equals(old.getCourseId())) {
            recalcCourseStats(bo.getCourseId());
        }
        return R.ok();
    }

    /**
     * 课时上架/下架
     *
     * @param status ON 上架 / OFF 下架
     */
    @SaCheckPermission("quiz:video:edit")
    @Log(title = "视频课时管理", businessType = BusinessType.UPDATE)
    @PutMapping("/{id}/status/{status}")
    public R<Void> changeStatus(@PathVariable Long id, @PathVariable String status) {
        if (!"ON".equals(status) && !"OFF".equals(status)) {
            return R.fail("非法状态值");
        }
        // FR-AV13：上传至私有桶的视频未转码完成不可上架（外链与无视频课时不受限）
        if ("ON".equals(status)) {
            CourseVideo video = videoMapper.selectById(id);
            if (video == null) {
                return R.fail("课时不存在");
            }
            String blocked = publishBlockReason(video.getFileUrl(), video.getTranscodeStatus());
            if (blocked != null) {
                return R.fail(blocked);
            }
        }
        videoMapper.update(Wrappers.lambdaUpdate(CourseVideo.class)
            .set(CourseVideo::getStatus, status)
            .eq(CourseVideo::getId, id));
        return R.ok();
    }

    /**
     * 设置/取消试看课时
     *
     * @param flag 1 试看 / 0 非试看
     */
    @SaCheckPermission("quiz:video:edit")
    @Log(title = "视频课时管理", businessType = BusinessType.UPDATE)
    @PutMapping("/{id}/trial/{flag}")
    public R<Void> changeTrial(@PathVariable Long id, @PathVariable Integer flag) {
        if (flag != 0 && flag != 1) {
            return R.fail("非法试看标记");
        }
        videoMapper.update(Wrappers.lambdaUpdate(CourseVideo.class)
            .set(CourseVideo::getFreeTrial, flag)
            .eq(CourseVideo::getId, id));
        return R.ok();
    }

    /**
     * 删除课时（批量，删除后回写课程统计）
     */
    @SaCheckPermission("quiz:video:remove")
    @Log(title = "视频课时管理", businessType = BusinessType.DELETE)
    @DeleteMapping("/remove/{ids}")
    public R<Void> remove(@PathVariable Long[] ids) {
        List<Long> idList = Arrays.asList(ids);
        // 先收集旧记录用于删除后统计回写
        List<CourseVideo> oldList = videoMapper.selectByIds(idList);
        videoMapper.deleteByIds(idList);
        oldList.stream()
            .map(CourseVideo::getCourseId)
            .distinct()
            .forEach(this::recalcCourseStats);
        return R.ok();
    }

    /**
     * 上传视频文件到 MinIO 私有桶，返回 objectKey（写入课时 file_url）
     * <p>
     * 前端流程：先调本接口上传 → 拿到 objectKey → 新增/修改课时时提交 fileUrl=objectKey。
     * 桶为私有，学员播放必须经 /api/videos/{id}/play-auth 签名（FR-V15/V16）。
     */
    @SaCheckPermission("quiz:video:add")
    @Log(title = "视频课时管理", businessType = BusinessType.INSERT)
    @PostMapping("/upload")
    public R<String> upload(@RequestParam("file") MultipartFile file) {
        // 用两参重载：单参 R.ok(String) 会把 objectKey 当作 msg 序列化（Java 重载优先非泛型方法）
        return R.ok("上传成功", videoStorageService.upload(file));
    }

    /**
     * 重试转码（FR-AV13）：FAILED 课时重置为待转码，由转码任务下轮重新执行；
     * 失败原因可在课时列表查看（transcodeError）
     */
    @SaCheckPermission("quiz:video:edit")
    @Log(title = "视频转码", businessType = BusinessType.UPDATE)
    @PostMapping("/{id}/transcode/retry")
    public R<Void> retryTranscode(@PathVariable Long id) {
        videoTranscodeService.retry(id);
        return R.ok();
    }

    /**
     * 上架拦截原因（FR-AV13 未转码完成不可发布）；null 表示可上架
     */
    private String publishBlockReason(String fileUrl, String transcodeStatus) {
        if (StrUtil.isBlank(fileUrl) || fileUrl.startsWith("http://") || fileUrl.startsWith("https://")) {
            return null;
        }
        if (!"SUCCESS".equals(transcodeStatus)) {
            String statusText;
            switch (StrUtil.nullToDefault(transcodeStatus, "PENDING")) {
                case "PROCESSING" -> statusText = "转码中";
                case "FAILED" -> statusText = "转码失败，请在列表查看失败原因并重试";
                default -> statusText = "待转码";
            }
            return "视频" + statusText + "，暂不可上架";
        }
        return null;
    }

    /**
     * 回写课程视频统计（课时数与总时长，单机构数据量小，内存求和）
     */
    private void recalcCourseStats(Long courseId) {
        List<CourseVideo> videos = videoMapper.selectList(
            Wrappers.lambdaQuery(CourseVideo.class)
                .eq(CourseVideo::getCourseId, courseId));
        int videoCount = videos.size();
        int totalDuration = videos.stream()
            .mapToInt(v -> v.getDuration() == null ? 0 : v.getDuration())
            .sum();
        courseMapper.update(Wrappers.lambdaUpdate(Course.class)
            .set(Course::getVideoCount, videoCount)
            .set(Course::getTotalDuration, totalDuration)
            .eq(Course::getId, courseId));
    }
}
