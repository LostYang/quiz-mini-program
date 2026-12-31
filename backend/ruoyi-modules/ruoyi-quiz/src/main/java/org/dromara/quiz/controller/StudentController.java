package org.dromara.quiz.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.hutool.core.util.IdcardUtil;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.digest.BCrypt;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.domain.R;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.web.core.BaseController;
import org.dromara.common.redis.annotation.RepeatSubmit;
import org.dromara.quiz.domain.AppUser;
import org.dromara.quiz.domain.Course;
import org.dromara.quiz.domain.CourseEnrollment;
import org.dromara.quiz.domain.UserProfile;
import org.dromara.quiz.domain.bo.StudentAccountCreateBo;
import org.dromara.quiz.domain.bo.UserProfileBo;
import org.dromara.quiz.domain.vo.AppUserVo;
import org.dromara.quiz.domain.vo.EnrollmentVo;
import org.dromara.quiz.mapper.AppUserMapper;
import org.dromara.quiz.mapper.CourseEnrollmentMapper;
import org.dromara.quiz.mapper.CourseMapper;
import org.dromara.quiz.mapper.UserProfileMapper;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 学员管理（管理端：账号查询/封禁/扩展资料维护）
 *
 * @author quiz
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/quiz/student")
public class StudentController extends BaseController {

    private final AppUserMapper appUserMapper;
    private final UserProfileMapper userProfileMapper;
    private final CourseEnrollmentMapper enrollmentMapper;
    private final CourseMapper courseMapper;

    /**
     * 学员分页查询（联查 user_profile 填充扩展资料）
     */
    @SaCheckPermission("quiz:student:list")
    @GetMapping("/list")
    public R<PageResult<AppUserVo>> list(AppUserVo vo, PageQuery pageQuery) {
        LambdaQueryWrapper<AppUser> lqw = Wrappers.lambdaQuery(AppUser.class)
            .like(StrUtil.isNotBlank(vo.getNickname()), AppUser::getNickname, vo.getNickname())
            .like(StrUtil.isNotBlank(vo.getUsername()), AppUser::getUsername, vo.getUsername())
            .like(StrUtil.isNotBlank(vo.getPhone()), AppUser::getPhone, vo.getPhone())
            .like(StrUtil.isNotBlank(vo.getIdCard()), AppUser::getIdCard, vo.getIdCard())
            .eq(StrUtil.isNotBlank(vo.getStatus()), AppUser::getStatus, vo.getStatus())
            .orderByDesc(AppUser::getId);
        Page<AppUserVo> page = appUserMapper.selectVoPage(pageQuery.build(), lqw);
        fillProfile(page.getRecords());
        return R.ok(PageResult.build(page.getRecords(), page.getTotal()));
    }

    /**
     * 学员详情（账号 + 扩展资料）
     */
    @SaCheckPermission("quiz:student:query")
    @GetMapping("/{id}")
    public R<AppUserVo> detail(@PathVariable Long id) {
        AppUserVo vo = appUserMapper.selectVoById(id);
        if (vo == null) {
            return R.fail("学员不存在");
        }
        UserProfile profile = userProfileMapper.selectOne(Wrappers.lambdaQuery(UserProfile.class)
            .eq(UserProfile::getUserId, id)
            .last("limit 1"));
        if (profile != null) {
            vo.setRealName(profile.getRealName());
            vo.setCompany(profile.getCompany());
            vo.setClassName(profile.getClassName());
            vo.setTargetWorkType(profile.getTargetWorkType());
        }
        return R.ok(vo);
    }

    /**
     * 学员课程授权列表（含已回收）
     */
    @SaCheckPermission("quiz:student:query")
    @GetMapping("/{id}/enrollments")
    public R<List<EnrollmentVo>> enrollments(@PathVariable Long id) {
        List<EnrollmentVo> records = enrollmentMapper.selectVoList(Wrappers.lambdaQuery(CourseEnrollment.class)
            .eq(CourseEnrollment::getUserId, id)
            .orderByDesc(CourseEnrollment::getId));
        fillCourseName(records);
        return R.ok(records);
    }

    /**
     * 新建学员账密账号（FR-A13/AU10）：五项录入，密码留空自动生成；
     * 明文初始密码一次性返回（不落库、不记日志），创建即完成身份绑定
     */
    @SaCheckPermission("quiz:student:add")
    @Log(title = "学员管理", businessType = BusinessType.INSERT)
    @RepeatSubmit
    @PostMapping
    @Transactional(rollbackFor = Exception.class)
    public R<String> createAccount(@Validated @RequestBody StudentAccountCreateBo bo) {
        String username = bo.getUsername().trim();
        String idCard = bo.getIdCard().trim().toUpperCase();
        String phone = bo.getPhone().trim();
        if (appUserMapper.selectCount(Wrappers.lambdaQuery(AppUser.class).eq(AppUser::getUsername, username)) > 0) {
            return R.fail("用户名已被占用，请更换");
        }
        if (appUserMapper.selectCount(Wrappers.lambdaQuery(AppUser.class).eq(AppUser::getIdCard, idCard)) > 0) {
            return R.fail("该身份证号已存在学员账号：" + idCard.substring(0, 6) + "********" + idCard.substring(idCard.length() - 4));
        }
        if (appUserMapper.selectCount(Wrappers.lambdaQuery(AppUser.class).eq(AppUser::getPhone, phone)) > 0) {
            return R.fail("该手机号已存在学员账号");
        }
        if (!IdcardUtil.isValidCard18(idCard)) {
            return R.fail("身份证号校验失败，请核对后重填");
        }
        // 初始密码：留空则生成 10 位字母数字随机密码（保证满足密码规则：字母+数字混合）
        String rawPassword = StrUtil.isNotBlank(bo.getPassword())
            ? bo.getPassword()
            : RandomUtil.randomString(RandomUtil.BASE_CHAR_NUMBER, 8) + "Aa1";
        AppUser user = new AppUser();
        user.setUsername(username);
        user.setPasswordHash(BCrypt.hashpw(rawPassword));
        user.setIdCard(idCard);
        user.setPhone(phone);
        user.setStatus("NORMAL");
        appUserMapper.insert(user);
        UserProfile profile = new UserProfile();
        profile.setUserId(user.getId());
        profile.setRealName(bo.getRealName().trim());
        userProfileMapper.insert(profile);
        return R.ok("创建成功，初始密码：" + rawPassword, rawPassword);
    }

    /**
     * 重置学员登录密码（FR-AU10）：仅账密账号可重置；
     * 新密码一次性返回明文，记录操作日志
     */
    @SaCheckPermission("quiz:student:resetPwd")
    @Log(title = "学员管理", businessType = BusinessType.UPDATE)
    @PutMapping("/{id}/password")
    public R<String> resetPassword(@PathVariable Long id) {
        AppUser user = appUserMapper.selectById(id);
        if (user == null) {
            return R.fail("学员不存在");
        }
        if (StrUtil.isBlank(user.getUsername())) {
            return R.fail("该学员为微信登录账号，未设置密码");
        }
        String rawPassword = RandomUtil.randomString(RandomUtil.BASE_CHAR_NUMBER, 8) + "Aa1";
        appUserMapper.update(null, Wrappers.lambdaUpdate(AppUser.class)
            .set(AppUser::getPasswordHash, BCrypt.hashpw(rawPassword))
            .eq(AppUser::getId, id));
        return R.ok("重置成功，新密码：" + rawPassword, rawPassword);
    }

    /**
     * 启用/禁用学员账号
     *
     * @param status NORMAL 正常 / BANNED 禁用
     */
    @SaCheckPermission("quiz:student:edit")
    @Log(title = "学员管理", businessType = BusinessType.UPDATE)
    @PutMapping("/{id}/status/{status}")
    public R<Void> changeStatus(@PathVariable Long id, @PathVariable String status) {
        if (!"NORMAL".equals(status) && !"BANNED".equals(status)) {
            return R.fail("非法状态值");
        }
        appUserMapper.update(null, Wrappers.lambdaUpdate(AppUser.class)
            .set(AppUser::getStatus, status)
            .eq(AppUser::getId, id));
        return R.ok();
    }

    /**
     * 维护学员扩展资料（不存在则新增，存在则更新）
     */
    @SaCheckPermission("quiz:student:edit")
    @Log(title = "学员资料", businessType = BusinessType.UPDATE)
    @PutMapping("/{id}/profile")
    public R<Void> updateProfile(@PathVariable Long id, @Validated @RequestBody UserProfileBo bo) {
        if (appUserMapper.selectById(id) == null) {
            return R.fail("学员不存在");
        }
        UserProfile profile = MapstructUtils.convert(bo, UserProfile.class);
        profile.setUserId(id);
        UserProfile existing = userProfileMapper.selectOne(Wrappers.lambdaQuery(UserProfile.class)
            .eq(UserProfile::getUserId, id)
            .last("limit 1"));
        if (existing == null) {
            userProfileMapper.insert(profile);
        } else {
            profile.setId(existing.getId());
            userProfileMapper.updateById(profile);
        }
        return R.ok();
    }

    /**
     * 批量填充学员扩展资料（user_profile 按 user_id 唯一，单机构数据量小，内存合并）
     */
    private void fillProfile(List<AppUserVo> records) {
        if (records == null || records.isEmpty()) {
            return;
        }
        List<Long> userIds = records.stream().map(AppUserVo::getId).toList();
        Map<Long, UserProfile> profileMap = userProfileMapper.selectList(Wrappers.lambdaQuery(UserProfile.class)
                .in(UserProfile::getUserId, userIds))
            .stream()
            .collect(Collectors.toMap(UserProfile::getUserId, Function.identity(), (a, b) -> a));
        records.forEach(r -> {
            UserProfile profile = profileMap.get(r.getId());
            if (profile != null) {
                r.setRealName(profile.getRealName());
                r.setCompany(profile.getCompany());
                r.setClassName(profile.getClassName());
                r.setTargetWorkType(profile.getTargetWorkType());
            }
        });
    }

    /**
     * 填充课程名称（授权记录关联课程，批量查询内存组装）
     */
    private void fillCourseName(List<EnrollmentVo> records) {
        if (records == null || records.isEmpty()) {
            return;
        }
        List<Long> courseIds = records.stream().map(EnrollmentVo::getCourseId).distinct().toList();
        Map<Long, String> courseNameMap = new HashMap<>();
        courseMapper.selectByIds(courseIds).forEach(c -> courseNameMap.put(c.getId(), c.getName()));
        records.forEach(r -> r.setCourseName(courseNameMap.get(r.getCourseId())));
    }
}
