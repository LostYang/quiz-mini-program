package org.dromara.quiz.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.dromara.quiz.domain.DailyChallenge;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDate;

/**
 * 每日一练业务对象（daily_challenge）
 * <p>
 * (challengeDate, courseId) 数据库唯一，新增前由服务端校验。
 */
@Data
@AutoMapper(target = DailyChallenge.class, reverseConvertGenerate = false)
public class DailyChallengeBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 练习日期
     */
    @NotNull(message = "练习日期不能为空")
    private LocalDate challengeDate;

    /**
     * 课程 id
     */
    @NotNull(message = "课程不能为空")
    private Long courseId;

    /**
     * 题目 id 数组（JSON 数组字符串，如 "[1,2,3]"）
     */
    @NotBlank(message = "题目列表不能为空")
    private String questionIds;
}
