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
import org.dromara.quiz.domain.Agreement;
import org.dromara.quiz.domain.Announcement;
import org.dromara.quiz.domain.Banner;
import org.dromara.quiz.domain.Course;
import org.dromara.quiz.domain.CustomerService;
import org.dromara.quiz.domain.DailyChallenge;
import org.dromara.quiz.domain.bo.AgreementBo;
import org.dromara.quiz.domain.bo.AnnouncementBo;
import org.dromara.quiz.domain.bo.BannerBo;
import org.dromara.quiz.domain.bo.CustomerServiceBo;
import org.dromara.quiz.domain.bo.DailyChallengeBo;
import org.dromara.quiz.domain.vo.AgreementVo;
import org.dromara.quiz.domain.vo.AnnouncementVo;
import org.dromara.quiz.domain.vo.BannerVo;
import org.dromara.quiz.domain.vo.CustomerServiceVo;
import org.dromara.quiz.domain.vo.DailyChallengeVo;
import org.dromara.quiz.mapper.AgreementMapper;
import org.dromara.quiz.mapper.AnnouncementMapper;
import org.dromara.quiz.mapper.BannerMapper;
import org.dromara.quiz.mapper.CourseMapper;
import org.dromara.quiz.mapper.CustomerServiceMapper;
import org.dromara.quiz.mapper.DailyChallengeMapper;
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

import java.time.LocalDate;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 运营内容管理（管理端：Banner/公告/每日一练/协议/客服信息）
 *
 * @author quiz
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/quiz/operation")
public class OperationController extends BaseController {

    private final BannerMapper bannerMapper;
    private final AnnouncementMapper announcementMapper;
    private final DailyChallengeMapper dailyChallengeMapper;
    private final CourseMapper courseMapper;
    private final AgreementMapper agreementMapper;
    private final CustomerServiceMapper customerServiceMapper;

    // ==================== Banner ====================

    /**
     * Banner 列表（不分页，按排序号升序）
     *
     * @param status 状态过滤（可空）
     */
    @SaCheckPermission("quiz:operation:list")
    @GetMapping("/banner/list")
    public R<List<BannerVo>> bannerList(@RequestParam(required = false) String status) {
        List<BannerVo> list = bannerMapper.selectVoList(Wrappers.lambdaQuery(Banner.class)
            .eq(StrUtil.isNotBlank(status), Banner::getStatus, status)
            .orderByAsc(Banner::getSort)
            .orderByAsc(Banner::getId));
        return R.ok(list);
    }

    /**
     * 新增 Banner（状态默认上线）
     */
    @SaCheckPermission("quiz:operation:add")
    @Log(title = "Banner管理", businessType = BusinessType.INSERT)
    @PostMapping("/banner")
    public R<Void> addBanner(@Validated @RequestBody BannerBo bo) {
        Banner banner = MapstructUtils.convert(bo, Banner.class);
        banner.setStatus(StrUtil.blankToDefault(bo.getStatus(), "ON"));
        bannerMapper.insert(banner);
        return R.ok();
    }

    /**
     * 修改 Banner
     */
    @SaCheckPermission("quiz:operation:edit")
    @Log(title = "Banner管理", businessType = BusinessType.UPDATE)
    @PutMapping("/banner")
    public R<Void> editBanner(@Validated @RequestBody BannerBo bo) {
        if (bo.getId() == null) {
            return R.fail("Banner id 不能为空");
        }
        bannerMapper.updateById(MapstructUtils.convert(bo, Banner.class));
        return R.ok();
    }

    /**
     * 删除 Banner
     */
    @SaCheckPermission("quiz:operation:remove")
    @Log(title = "Banner管理", businessType = BusinessType.DELETE)
    @DeleteMapping("/banner/{ids}")
    public R<Void> removeBanner(@PathVariable Long[] ids) {
        bannerMapper.deleteByIds(Arrays.asList(ids));
        return R.ok();
    }

    /**
     * Banner 上线/下线
     *
     * @param status ON 上线 / OFF 下线
     */
    @SaCheckPermission("quiz:operation:edit")
    @Log(title = "Banner管理", businessType = BusinessType.UPDATE)
    @PutMapping("/banner/{id}/status/{status}")
    public R<Void> changeBannerStatus(@PathVariable Long id, @PathVariable String status) {
        if (!"ON".equals(status) && !"OFF".equals(status)) {
            return R.fail("非法状态值");
        }
        bannerMapper.update(null, Wrappers.lambdaUpdate(Banner.class)
            .set(Banner::getStatus, status)
            .eq(Banner::getId, id));
        return R.ok();
    }

    // ==================== 公告 ====================

    /**
     * 公告分页查询（标题模糊、状态精确）
     */
    @SaCheckPermission("quiz:operation:list")
    @GetMapping("/announcement/list")
    public R<PageResult<AnnouncementVo>> announcementList(AnnouncementVo vo, PageQuery pageQuery) {
        LambdaQueryWrapper<Announcement> lqw = Wrappers.lambdaQuery(Announcement.class)
            .like(StrUtil.isNotBlank(vo.getTitle()), Announcement::getTitle, vo.getTitle())
            .eq(StrUtil.isNotBlank(vo.getStatus()), Announcement::getStatus, vo.getStatus())
            .orderByDesc(Announcement::getId);
        Page<AnnouncementVo> page = announcementMapper.selectVoPage(pageQuery.build(), lqw);
        return R.ok(PageResult.build(page.getRecords(), page.getTotal()));
    }

    /**
     * 公告详情
     */
    @SaCheckPermission("quiz:operation:query")
    @GetMapping("/announcement/{id}")
    public R<AnnouncementVo> announcementDetail(@PathVariable Long id) {
        return R.ok(announcementMapper.selectVoById(id));
    }

    /**
     * 新增公告（状态默认上线）
     */
    @SaCheckPermission("quiz:operation:add")
    @Log(title = "公告管理", businessType = BusinessType.INSERT)
    @PostMapping("/announcement")
    public R<Void> addAnnouncement(@Validated @RequestBody AnnouncementBo bo) {
        Announcement announcement = MapstructUtils.convert(bo, Announcement.class);
        announcement.setStatus(StrUtil.blankToDefault(bo.getStatus(), "ON"));
        announcementMapper.insert(announcement);
        return R.ok();
    }

    /**
     * 修改公告
     */
    @SaCheckPermission("quiz:operation:edit")
    @Log(title = "公告管理", businessType = BusinessType.UPDATE)
    @PutMapping("/announcement")
    public R<Void> editAnnouncement(@Validated @RequestBody AnnouncementBo bo) {
        if (bo.getId() == null) {
            return R.fail("公告 id 不能为空");
        }
        announcementMapper.updateById(MapstructUtils.convert(bo, Announcement.class));
        return R.ok();
    }

    /**
     * 删除公告
     */
    @SaCheckPermission("quiz:operation:remove")
    @Log(title = "公告管理", businessType = BusinessType.DELETE)
    @DeleteMapping("/announcement/{ids}")
    public R<Void> removeAnnouncement(@PathVariable Long[] ids) {
        announcementMapper.deleteByIds(Arrays.asList(ids));
        return R.ok();
    }

    /**
     * 公告上线/下线
     *
     * @param status ON 上线 / OFF 下线
     */
    @SaCheckPermission("quiz:operation:edit")
    @Log(title = "公告管理", businessType = BusinessType.UPDATE)
    @PutMapping("/announcement/{id}/status/{status}")
    public R<Void> changeAnnouncementStatus(@PathVariable Long id, @PathVariable String status) {
        if (!"ON".equals(status) && !"OFF".equals(status)) {
            return R.fail("非法状态值");
        }
        announcementMapper.update(null, Wrappers.lambdaUpdate(Announcement.class)
            .set(Announcement::getStatus, status)
            .eq(Announcement::getId, id));
        return R.ok();
    }

    // ==================== 每日一练 ====================

    /**
     * 每日一练分页查询（课程精确 + 日期范围，填充课程名称）
     *
     * @param beginTime 日期范围起（可空）
     * @param endTime   日期范围止（可空）
     */
    @SaCheckPermission("quiz:operation:list")
    @GetMapping("/daily/list")
    public R<PageResult<DailyChallengeVo>> dailyList(DailyChallengeVo vo,
                                                     @RequestParam(required = false) LocalDate beginTime,
                                                     @RequestParam(required = false) LocalDate endTime,
                                                     PageQuery pageQuery) {
        LambdaQueryWrapper<DailyChallenge> lqw = Wrappers.lambdaQuery(DailyChallenge.class)
            .eq(vo.getCourseId() != null, DailyChallenge::getCourseId, vo.getCourseId())
            .ge(beginTime != null, DailyChallenge::getChallengeDate, beginTime)
            .le(endTime != null, DailyChallenge::getChallengeDate, endTime)
            .orderByDesc(DailyChallenge::getChallengeDate);
        Page<DailyChallengeVo> page = dailyChallengeMapper.selectVoPage(pageQuery.build(), lqw);
        fillCourseName(page.getRecords());
        return R.ok(PageResult.build(page.getRecords(), page.getTotal()));
    }

    /**
     * 新增每日一练（日期+课程唯一，课程存在性校验，题目列表为 JSON 数组字符串）
     */
    @SaCheckPermission("quiz:operation:add")
    @Log(title = "每日一练", businessType = BusinessType.INSERT)
    @PostMapping("/daily")
    public R<Void> addDaily(@Validated @RequestBody DailyChallengeBo bo) {
        Long count = dailyChallengeMapper.selectCount(Wrappers.lambdaQuery(DailyChallenge.class)
            .eq(DailyChallenge::getChallengeDate, bo.getChallengeDate())
            .eq(DailyChallenge::getCourseId, bo.getCourseId()));
        if (count != null && count > 0) {
            return R.fail("该日期该课程的每日一练已存在");
        }
        if (courseMapper.selectById(bo.getCourseId()) == null) {
            return R.fail("课程不存在");
        }
        String questionIds = bo.getQuestionIds().trim();
        if (!questionIds.startsWith("[") || !questionIds.endsWith("]")) {
            return R.fail("题目列表必须为 JSON 数组字符串，如 [1,2,3]");
        }
        DailyChallenge challenge = MapstructUtils.convert(bo, DailyChallenge.class);
        challenge.setQuestionIds(questionIds);
        dailyChallengeMapper.insert(challenge);
        return R.ok();
    }

    /**
     * 删除每日一练
     */
    @SaCheckPermission("quiz:operation:remove")
    @Log(title = "每日一练", businessType = BusinessType.DELETE)
    @DeleteMapping("/daily/{ids}")
    public R<Void> removeDaily(@PathVariable Long[] ids) {
        dailyChallengeMapper.deleteByIds(Arrays.asList(ids));
        return R.ok();
    }

    // ==================== 协议（FR-AC06） ====================

    /**
     * 协议列表（不分页，类型固定五种，按 id 升序）
     *
     * @param status 状态过滤（可空）
     */
    @SaCheckPermission("quiz:operation:list")
    @GetMapping("/agreement/list")
    public R<List<AgreementVo>> agreementList(@RequestParam(required = false) String status) {
        List<AgreementVo> list = agreementMapper.selectVoList(Wrappers.lambdaQuery(Agreement.class)
            .eq(StrUtil.isNotBlank(status), Agreement::getStatus, status)
            .orderByAsc(Agreement::getId));
        return R.ok(list);
    }

    /**
     * 协议详情
     */
    @SaCheckPermission("quiz:operation:query")
    @GetMapping("/agreement/{id}")
    public R<AgreementVo> agreementDetail(@PathVariable Long id) {
        return R.ok(agreementMapper.selectVoById(id));
    }

    /**
     * 新增协议（类型唯一校验，状态默认上线）
     */
    @SaCheckPermission("quiz:operation:add")
    @Log(title = "协议管理", businessType = BusinessType.INSERT)
    @PostMapping("/agreement")
    public R<Void> addAgreement(@Validated @RequestBody AgreementBo bo) {
        Long count = agreementMapper.selectCount(Wrappers.lambdaQuery(Agreement.class)
            .eq(Agreement::getType, bo.getType()));
        if (count != null && count > 0) {
            return R.fail("该类型协议已存在，请直接编辑现有协议");
        }
        Agreement agreement = MapstructUtils.convert(bo, Agreement.class);
        agreement.setStatus(StrUtil.blankToDefault(bo.getStatus(), "ON"));
        agreementMapper.insert(agreement);
        return R.ok();
    }

    /**
     * 修改协议（类型不可变更，按 id 更新标题/内容/状态）
     */
    @SaCheckPermission("quiz:operation:edit")
    @Log(title = "协议管理", businessType = BusinessType.UPDATE)
    @PutMapping("/agreement")
    public R<Void> editAgreement(@Validated @RequestBody AgreementBo bo) {
        if (bo.getId() == null) {
            return R.fail("协议 id 不能为空");
        }
        Agreement exist = agreementMapper.selectById(bo.getId());
        if (exist == null) {
            return R.fail("协议不存在");
        }
        if (StrUtil.isNotBlank(bo.getType()) && !bo.getType().equals(exist.getType())) {
            return R.fail("协议类型不可变更");
        }
        Agreement agreement = MapstructUtils.convert(bo, Agreement.class);
        agreement.setType(exist.getType());
        agreementMapper.updateById(agreement);
        return R.ok();
    }

    /**
     * 删除协议
     */
    @SaCheckPermission("quiz:operation:remove")
    @Log(title = "协议管理", businessType = BusinessType.DELETE)
    @DeleteMapping("/agreement/{ids}")
    public R<Void> removeAgreement(@PathVariable Long[] ids) {
        agreementMapper.deleteByIds(Arrays.asList(ids));
        return R.ok();
    }

    /**
     * 协议上线/下线
     *
     * @param status ON 上线 / OFF 下线
     */
    @SaCheckPermission("quiz:operation:edit")
    @Log(title = "协议管理", businessType = BusinessType.UPDATE)
    @PutMapping("/agreement/{id}/status/{status}")
    public R<Void> changeAgreementStatus(@PathVariable Long id, @PathVariable String status) {
        if (!"ON".equals(status) && !"OFF".equals(status)) {
            return R.fail("非法状态值");
        }
        agreementMapper.update(null, Wrappers.lambdaUpdate(Agreement.class)
            .set(Agreement::getStatus, status)
            .eq(Agreement::getId, id));
        return R.ok();
    }

    // ==================== 客服信息（FR-AC05） ====================

    /**
     * 客服信息详情（单行配置，无记录返回空对象）
     */
    @SaCheckPermission("quiz:operation:query")
    @GetMapping("/customer-service")
    public R<CustomerServiceVo> customerServiceDetail() {
        CustomerServiceVo vo = customerServiceMapper.selectVoOne(
            Wrappers.lambdaQuery(CustomerService.class).orderByAsc(CustomerService::getId).last("limit 1"));
        return R.ok(vo);
    }

    /**
     * 保存客服信息（单行配置 upsert：有记录则更新，无记录则插入）
     */
    @SaCheckPermission("quiz:operation:edit")
    @Log(title = "客服信息", businessType = BusinessType.UPDATE)
    @PutMapping("/customer-service")
    public R<Void> saveCustomerService(@Validated @RequestBody CustomerServiceBo bo) {
        CustomerService entity = MapstructUtils.convert(bo, CustomerService.class);
        CustomerService exist = customerServiceMapper.selectOne(
            Wrappers.lambdaQuery(CustomerService.class).orderByAsc(CustomerService::getId).last("limit 1"));
        if (exist == null) {
            entity.setId(1L);
            entity.setStatus(StrUtil.blankToDefault(bo.getStatus(), "ON"));
            customerServiceMapper.insert(entity);
        } else {
            entity.setId(exist.getId());
            entity.setStatus(StrUtil.blankToDefault(bo.getStatus(), exist.getStatus()));
            customerServiceMapper.updateById(entity);
        }
        return R.ok();
    }

    /**
     * 填充课程名称（单机构数据量小，批量查询内存组装）
     */
    private void fillCourseName(List<DailyChallengeVo> records) {
        if (records == null || records.isEmpty()) {
            return;
        }
        List<Long> courseIds = records.stream().map(DailyChallengeVo::getCourseId).distinct().toList();
        Map<Long, String> courseNameMap = new HashMap<>();
        courseMapper.selectByIds(courseIds).forEach(c -> courseNameMap.put(c.getId(), c.getName()));
        records.forEach(r -> r.setCourseName(courseNameMap.get(r.getCourseId())));
    }
}
