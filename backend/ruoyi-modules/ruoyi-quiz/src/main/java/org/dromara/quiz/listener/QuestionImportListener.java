package org.dromara.quiz.listener;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.extern.slf4j.Slf4j;
import org.apache.fesod.sheet.context.AnalysisContext;
import org.apache.fesod.sheet.event.AnalysisEventListener;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.SpringUtils;
import org.dromara.common.excel.core.ExcelListener;
import org.dromara.common.excel.core.ExcelResult;
import org.dromara.common.json.utils.JsonUtils;
import org.dromara.quiz.domain.Chapter;
import org.dromara.quiz.domain.Question;
import org.dromara.quiz.domain.QuestionBank;
import org.dromara.quiz.domain.vo.ChapterVo;
import org.dromara.quiz.domain.vo.QuestionImportVo;
import org.dromara.quiz.mapper.ChapterMapper;
import org.dromara.quiz.mapper.QuestionBankMapper;
import org.dromara.quiz.mapper.QuestionMapper;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 题目自定义导入
 *
 * @author quiz
 */
@Slf4j
public class QuestionImportListener extends AnalysisEventListener<QuestionImportVo> implements ExcelListener<QuestionImportVo> {

    private static final String NL = "\n";

    /**
     * 题型中文映射（判断/单选/多选）
     */
    private static final Map<String, String> TYPE_MAPPING = Map.of(
        "判断", "JUDGE",
        "单选", "SINGLE",
        "多选", "MULTI");

    /**
     * 难度中文映射（简单/中等/困难）
     */
    private static final Map<String, String> DIFFICULTY_MAPPING = Map.of(
        "简单", "EASY",
        "中等", "MEDIUM",
        "困难", "HARD");

    private final QuestionMapper questionMapper;

    private final QuestionBankMapper questionBankMapper;

    private final ChapterMapper chapterMapper;

    private int successNum = 0;
    private int failureNum = 0;
    private final StringBuilder successMsg = new StringBuilder();
    private final StringBuilder failureMsg = new StringBuilder();

    /**
     * 构造题目导入监听器（依赖经 Spring 容器获取）。
     */
    public QuestionImportListener() {
        this.questionMapper = SpringUtils.getBean(QuestionMapper.class);
        this.questionBankMapper = SpringUtils.getBean(QuestionBankMapper.class);
        this.chapterMapper = SpringUtils.getBean(ChapterMapper.class);
    }

    /**
     * 逐行处理题目导入数据。
     *
     * @param importVo 导入题目数据
     * @param context  Excel 解析上下文
     */
    @Override
    public void invoke(QuestionImportVo importVo, AnalysisContext context) {
        // Excel 行号（readRowHolder 行索引从 0 计、0 为表头，+1 即数据行在表格中的实际行号）
        int rowNum = context.readRowHolder().getRowIndex() + 1;
        try {
            Question question = buildQuestion(importVo);
            questionMapper.insert(question);
            // 题库冗余题目数 +1
            questionBankMapper.update(Wrappers.lambdaUpdate(QuestionBank.class)
                .setSql("question_count = question_count + 1")
                .eq(QuestionBank::getId, question.getBankId()));
            successNum++;
            successMsg.append(NL).append(successNum).append("、第 ").append(rowNum).append(" 行题目导入成功");
        } catch (Exception e) {
            failureNum++;
            String msg = NL + failureNum + "、第 " + rowNum + " 行题目导入失败：";
            failureMsg.append(msg).append(e.getMessage());
            log.error(msg, e);
        }
    }

    /**
     * 组装单行题目实体（校验失败抛出异常，由 invoke 统一记入失败原因）。
     *
     * @param importVo 导入题目数据
     * @return 题目实体（status 为 DRAFT，version 从 1 起）
     */
    private Question buildQuestion(QuestionImportVo importVo) {
        if (importVo.getBankId() == null) {
            throw new ServiceException("题库ID不能为空");
        }
        if (questionBankMapper.selectById(importVo.getBankId()) == null) {
            throw new ServiceException("题库不存在");
        }
        if (StrUtil.isBlank(importVo.getStem())) {
            throw new ServiceException("题干不能为空");
        }
        if (StrUtil.isBlank(importVo.getAnswer())) {
            throw new ServiceException("正确答案不能为空");
        }
        // 题型中文映射（非法行记失败）
        String type = TYPE_MAPPING.get(StrUtil.trim(importVo.getType()));
        if (type == null) {
            throw new ServiceException("非法题型");
        }
        // 难度中文映射（缺省中等）
        String difficulty = StrUtil.isBlank(importVo.getDifficulty())
            ? "MEDIUM" : DIFFICULTY_MAPPING.get(StrUtil.trim(importVo.getDifficulty()));
        if (difficulty == null) {
            throw new ServiceException("非法难度");
        }
        // 答案："AB" 拆为 ["A","B"]；判断题 "对"→["R"]、"错"→["W"]
        String answer = StrUtil.trim(importVo.getAnswer());
        List<String> answerKeys = new ArrayList<>();
        if ("JUDGE".equals(type)) {
            if ("对".equals(answer)) {
                answerKeys.add("R");
            } else if ("错".equals(answer)) {
                answerKeys.add("W");
            } else {
                throw new ServiceException("判断题正确答案必须为 对 或 错");
            }
        } else {
            for (char c : answer.toCharArray()) {
                answerKeys.add(String.valueOf(c));
            }
        }
        // 选项："A.选项内容;B.选项内容" 解析为 JSON 数组（判断题留空）
        List<Map<String, Object>> optionList = new ArrayList<>();
        if (StrUtil.isNotBlank(importVo.getOptions())) {
            for (String item : importVo.getOptions().split(";")) {
                String optionText = StrUtil.trim(item);
                if (StrUtil.isBlank(optionText)) {
                    continue;
                }
                int separatorIndex = optionText.indexOf('.');
                String key = separatorIndex > 0 ? optionText.substring(0, separatorIndex) : optionText;
                String content = separatorIndex > 0 ? optionText.substring(separatorIndex + 1) : "";
                Map<String, Object> option = new LinkedHashMap<>();
                option.put("key", key);
                option.put("content", content);
                option.put("isCorrect", answerKeys.contains(key));
                option.put("sort", optionList.size() + 1);
                optionList.add(option);
            }
        }
        // 章节名称非空时按题库 + 名称匹配，找不到置空
        Long chapterId = null;
        if (StrUtil.isNotBlank(importVo.getChapterName())) {
            ChapterVo chapter = chapterMapper.selectVoOne(Wrappers.lambdaQuery(Chapter.class)
                .eq(Chapter::getBankId, importVo.getBankId())
                .eq(Chapter::getName, StrUtil.trim(importVo.getChapterName())), false);
            chapterId = chapter == null ? null : chapter.getId();
        }
        Question question = new Question();
        question.setBankId(importVo.getBankId());
        question.setChapterId(chapterId);
        question.setType(type);
        question.setStem(StrUtil.trim(importVo.getStem()));
        // 题干图片：多个 URL 用英文分号分隔，入库为 JSON 数组（FR-AI01）
        if (StrUtil.isNotBlank(importVo.getStemImages())) {
            List<String> images = new ArrayList<>();
            for (String url : importVo.getStemImages().split(";")) {
                if (StrUtil.isNotBlank(url)) {
                    images.add(StrUtil.trim(url));
                }
            }
            question.setStemImages(images.isEmpty() ? null : JsonUtils.toJsonString(images));
        }
        question.setOptionsJson(optionList.isEmpty() ? null : JsonUtils.toJsonString(optionList));
        question.setAnswerJson(JsonUtils.toJsonString(answerKeys));
        question.setAnalysis(StrUtil.blankToDefault(importVo.getAnalysis(), null));
        question.setDifficulty(difficulty);
        question.setSource(StrUtil.blankToDefault(importVo.getSource(), null));
        question.setStatus("DRAFT");
        question.setVersion(1);
        return question;
    }

    /**
     * 所有数据解析完成后的回调。
     *
     * @param context Excel 解析上下文
     */
    @Override
    public void doAfterAllAnalysed(AnalysisContext context) {

    }

    /**
     * 获取题目导入结果。
     *
     * @return Excel 导入结果
     */
    @Override
    public ExcelResult<QuestionImportVo> getExcelResult() {
        return new ExcelResult<>() {

            /**
             * 获取导入结果分析消息。
             *
             * @return 导入结果消息
             */
            @Override
            public String getAnalysis() {
                if (failureNum > 0) {
                    failureMsg.insert(0, "很抱歉，导入失败！共 " + failureNum + " 条数据格式不正确，错误如下：");
                    throw new ServiceException(failureMsg.toString());
                } else {
                    successMsg.insert(0, "恭喜您，数据已全部导入成功！共 " + successNum + " 条，数据如下：");
                }
                return successMsg.toString();
            }

            /**
             * 获取导入成功数据列表。
             *
             * @return 导入成功数据列表
             */
            @Override
            public List<QuestionImportVo> getList() {
                return null;
            }

            /**
             * 获取导入错误信息列表。
             *
             * @return 导入错误信息列表
             */
            @Override
            public List<String> getErrorList() {
                return null;
            }
        };
    }
}
