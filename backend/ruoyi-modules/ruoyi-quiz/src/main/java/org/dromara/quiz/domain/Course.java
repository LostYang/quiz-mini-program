package org.dromara.quiz.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;

/**
 * 课程（售卖与授权的基本单元：视频课时+题库）对象 course
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("course")
public class Course extends QuizEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(value = "id")
    private Long id;

    /**
     * 工种 id
     */
    private Long workTypeId;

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
     * 课程简介（富文本）
     */
    private String summary;

    /**
     * 收费类型：FREE 免费 / PAID 收费
     */
    private String chargeType;

    /**
     * 现价（分），收费课程必填
     */
    private Long price;

    /**
     * 原价（分）
     */
    private Long originalPrice;

    /**
     * 视频课时数（冗余统计）
     */
    private Integer videoCount;

    /**
     * 视频总时长（秒，冗余统计）
     */
    private Integer totalDuration;

    /**
     * 可试看课时数
     */
    private Integer trialVideoCount;

    /**
     * 试看时长（分钟，0 表示不限制时长按课时）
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
     * 学习模式：FREE 自由学习 / SEQUENTIAL 顺序解锁（章节任务点全部完成后解锁下一章，FR-V11）
     */
    private String learnMode;

}
