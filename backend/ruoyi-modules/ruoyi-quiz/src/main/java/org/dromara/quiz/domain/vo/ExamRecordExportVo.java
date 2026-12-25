package org.dromara.quiz.domain.vo;

import lombok.Data;
import lombok.NoArgsConstructor;
import org.apache.fesod.sheet.annotation.ExcelProperty;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 考试记录导出视图对象（Excel 行：当前筛选条件下的考试记录全量导出）
 */
@Data
@NoArgsConstructor
public class ExamRecordExportVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 学员昵称
     */
    @ExcelProperty(value = "学员昵称")
    private String nickname;

    /**
     * 课程名称
     */
    @ExcelProperty(value = "课程名称")
    private String courseName;

    /**
     * 蓝图名称
     */
    @ExcelProperty(value = "蓝图名称")
    private String blueprintName;

    /**
     * 状态：IN_PROGRESS 进行中 / SUBMITTED 已交卷 / AUTO_SUBMITTED 超时自动交卷
     */
    @ExcelProperty(value = "状态")
    private String status;

    /**
     * 得分
     */
    @ExcelProperty(value = "得分")
    private Integer score;

    /**
     * 卷面总分（快照）
     */
    @ExcelProperty(value = "卷面总分")
    private Integer totalScore;

    /**
     * 是否及格：是 / 否 / 未交卷
     */
    @ExcelProperty(value = "是否及格")
    private String passed;

    /**
     * 开始时间
     */
    @ExcelProperty(value = "开始时间")
    private LocalDateTime startedAt;

    /**
     * 交卷时间
     */
    @ExcelProperty(value = "交卷时间")
    private LocalDateTime submittedAt;
}
