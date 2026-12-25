package org.dromara.quiz.service;

import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.core.domain.PageResult;
import org.dromara.quiz.domain.vo.CourseChapterVo;
import org.dromara.quiz.domain.vo.CourseVo;
import org.dromara.quiz.domain.vo.WorkTypeVo;

import java.util.List;

/**
 * 小程序端课程Service接口
 */
public interface IAppCourseService {

    /**
     * 工种目录（含培训项目名称，仅启用项）
     */
    List<WorkTypeVo> workTypes();

    /**
     * 上架课程分页（按工种筛选，可选关键词）
     *
     * @param userId 学员 id（可空，填充 authorized）
     */
    PageResult<CourseVo> coursePage(Long workTypeId, String keyword, Long userId, PageQuery pageQuery);

    /**
     * 课程详情（含当前学员授权状态与绑定题库数）
     *
     * @param userId 学员 id（可空，未登录 authorized=false，仅试看信息）
     */
    CourseVo courseDetail(Long courseId, Long userId);

    /**
     * 课程章节目录树（含试看标识；未获授权仅试看课时下发播放地址）
     *
     * @param userId 学员 id（可空，未登录仅试看课时可播放）
     */
    List<CourseChapterVo> chapters(Long courseId, Long userId);

    /**
     * 我的课程（已授权，ACTIVE）
     */
    PageResult<CourseVo> myCourses(Long userId, PageQuery pageQuery);
}
