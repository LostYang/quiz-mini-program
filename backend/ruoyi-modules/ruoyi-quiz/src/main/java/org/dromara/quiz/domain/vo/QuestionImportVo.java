package org.dromara.quiz.domain.vo;

import lombok.Data;
import lombok.NoArgsConstructor;
import org.apache.fesod.sheet.annotation.ExcelProperty;

import java.io.Serial;
import java.io.Serializable;

/**
 * 题目导入对象（Excel 行对象）
 *
 * @author quiz
 */
@Data
@NoArgsConstructor
// @Accessors(chain = true) // 导入不允许使用 会找不到set方法
public class QuestionImportVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 题库 ID（必填）
     */
    @ExcelProperty(value = "题库ID")
    private Long bankId;

    /**
     * 章节名称（可空，按题库 + 名称匹配，未匹配置空）
     */
    @ExcelProperty(value = "章节名称")
    private String chapterName;

    /**
     * 题型：判断 / 单选 / 多选
     */
    @ExcelProperty(value = "题型")
    private String type;

    /**
     * 题干（必填）
     */
    @ExcelProperty(value = "题干")
    private String stem;

    /**
     * 题干图片 URL（可空，多张用英文分号分隔，FR-AI01）
     */
    @ExcelProperty(value = "图片URL")
    private String stemImages;

    /**
     * 选项，格式：A.选项内容;B.选项内容（判断题留空）
     */
    @ExcelProperty(value = "选项")
    private String options;

    /**
     * 正确答案：单选如 A，多选如 AB，判断题为 对 / 错
     */
    @ExcelProperty(value = "正确答案")
    private String answer;

    /**
     * 解析（可空）
     */
    @ExcelProperty(value = "解析")
    private String analysis;

    /**
     * 难度：简单 / 中等 / 困难（默认中等）
     */
    @ExcelProperty(value = "难度")
    private String difficulty;

    /**
     * 来源（可空）
     */
    @ExcelProperty(value = "来源")
    private String source;
}
