package org.dromara.quiz.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.quiz.domain.Course;

import java.io.Serial;
import java.io.Serializable;

/**
 * 课程视图对象（course）
 * <p>
 * authorized 字段为动态计算属性（学员端查询时填充，管理端不填）。
 */
@Data
@AutoMapper(target = Course.class)
public class CourseVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    private Long id;

    /**
     * 工种 id
     */
    private Long workTypeId;

    /**
     * 工种名称（关联查询填充）
     */
    private String workTypeName;

    /**
     * 主科目 id
     */
    private Long primarySubjectId;

    /**
     * 课程名称
     */
    private String name;

    /**
     * 封面 URL
     */
    private String cover;

    /**
     * 课程简介
     */
    private String summary;

    /**
     * 收费类型：FREE 免费 / PAID 收费
     */
    private String chargeType;

    /**
     * 现价（分）
     */
    private Long price;

    /**
     * 原价（分）
     */
    private Long originalPrice;

    /**
     * 视频课时数
     */
    private Integer videoCount;

    /**
     * 视频总时长（秒）
     */
    private Integer totalDuration;

    /**
     * 可试看课时数
     */
    private Integer trialVideoCount;

    /**
     * 试看时长（分钟，0 表示按课时数限制）
     */
    private Integer trialMinutes;

    /**
     * 可试做题目数
     */
    private Integer trialQuestionCount;

    /**
     * 状态：ON 上架 / OFF 下架
     */
    private String status;

    /**
     * 排序号
     */
    private Integer sort;

    /**
     * 学习模式：FREE 自由学习 / SEQUENTIAL 顺序解锁（FR-V11）
     */
    private String learnMode;

    /**
     * 创建时间
     */
    private java.time.LocalDateTime createdAt;

    /**
     * 绑定题库数（学员端详情动态填充）
     */
    private Integer bankCount;

    /**
     * 当前学员是否已获授权（学员端动态填充：true 已解锁）
     */
    private Boolean authorized;
}
