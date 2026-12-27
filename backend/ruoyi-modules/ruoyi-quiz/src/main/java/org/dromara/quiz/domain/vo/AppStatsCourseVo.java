package org.dromara.quiz.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 小程序端-课程学习进度视图（FR-H02）
 * <p>
 * 视频进度/任务点完成度待视频学习切片接入，当前口径为题库练习与模拟考试进度。
 */
@Data
public class AppStatsCourseVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 课程 id
     */
    private Long courseId;

    /**
     * 课程名称
     */
    private String courseName;

    /**
     * 课程封面
     */
    private String cover;

    /**
     * 收费类型：FREE 免费 / PAID 收费
     */
    private String chargeType;

    /**
     * 现价（分）
     */
    private Long price;

    /**
     * 题库在架总题数（课程绑定题库合计）
     */
    private Integer questionTotal;

    /**
     * 已做题数
     */
    private Integer answered;

    /**
     * 答对题数
     */
    private Integer correct;

    /**
     * 正确率（百分比取整）
     */
    private Integer accuracy;

    /**
     * 模拟考试次数（已交卷）
     */
    private Integer examCount;

    /**
     * 考试及格次数
     */
    private Integer examPassedCount;

    /**
     * 最近学习时间（最近一次作答/开考）
     */
    private LocalDateTime lastStudyAt;
}
