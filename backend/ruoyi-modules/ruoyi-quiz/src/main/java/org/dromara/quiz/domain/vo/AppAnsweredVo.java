package org.dromara.quiz.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 小程序端-已作答记录视图（练习/考试通用，用于断点恢复）
 */
@Data
public class AppAnsweredVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 题目 id
     */
    private Long questionId;

    /**
     * 用户答案（选项 key 数组）
     */
    private List<String> userAnswer;

    /**
     * 是否答对（练习即时判分；考试交卷前恒为 false，交卷后由成绩报告返回）
     */
    private Boolean correct;
}
