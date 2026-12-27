package org.dromara.quiz.domain.vo;

import lombok.Data;
import lombok.NoArgsConstructor;
import org.apache.fesod.sheet.annotation.ExcelProperty;

import java.io.Serial;
import java.io.Serializable;

/**
 * 题目导出对象（Excel 行对象，列头与导入模板一致）
 *
 * @author quiz
 */
@Data
@NoArgsConstructor
public class QuestionExportVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 题库 ID
     */
    @ExcelProperty(value = "题库ID")
    private Long bankId;

    /**
     * 章节名称
     */
    @ExcelProperty(value = "章节名称")
    private String chapterName;

    /**
     * 题型：判断 / 单选 / 多选 / 案例 / 简答
     */
    @ExcelProperty(value = "题型")
    private String type;

    /**
     * 题干
     */
    @ExcelProperty(value = "题干")
    private String stem;

    /**
     * 题干图片 URL（多张英文分号分隔，FR-AI01）
     */
    @ExcelProperty(value = "图片URL")
    private String stemImages;

    /**
     * 选项，格式：A.选项内容;B.选项内容
     */
    @ExcelProperty(value = "选项")
    private String options;

    /**
     * 正确答案：单选如 A，多选如 AB，判断题为 对 / 错
     */
    @ExcelProperty(value = "正确答案")
    private String answer;

    /**
     * 解析
     */
    @ExcelProperty(value = "解析")
    private String analysis;

    /**
     * 难度：简单 / 中等 / 困难
     */
    @ExcelProperty(value = "难度")
    private String difficulty;

    /**
     * 来源
     */
    @ExcelProperty(value = "来源")
    private String source;
}
