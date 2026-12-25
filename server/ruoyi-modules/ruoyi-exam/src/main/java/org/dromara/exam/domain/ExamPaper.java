package org.dromara.exam.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableLogic;
import org.dromara.common.tenant.core.TenantEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;


/**
 * 试卷表（蓝图快照） exam_paper
 *
 * @author shuati
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("exam_paper")
public class ExamPaper extends TenantEntity {

    /**
     * 主键ID
     */
    @TableId(value = "id")
    private Long id;

    /**
     * 蓝图ID
     */
    private Long blueprintId;

    /**
     * 课程ID
     */
    private Long courseId;

    /**
     * 试卷标题
     */
    private String title;

    /**
     * 试卷内容快照（题目/选项/答案/分值）
     */
    private String snapshotJson;

    /**
     * 状态（0启用 1停用）
     */
    private String status;

    /**
     * 删除标志（0存在 1删除）
     */
    @TableLogic
    private String delFlag;

}