package org.dromara.quiz.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.lang.Dict;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.excel.core.ExcelResult;
import org.dromara.common.excel.utils.ExcelBuilder;
import org.dromara.common.json.utils.JsonUtils;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.web.core.BaseController;
import org.dromara.quiz.domain.Chapter;
import org.dromara.quiz.domain.Question;
import org.dromara.quiz.domain.bo.QuestionBo;
import org.dromara.quiz.domain.vo.ChapterVo;
import org.dromara.quiz.domain.vo.QuestionExportVo;
import org.dromara.quiz.domain.vo.QuestionImportVo;
import org.dromara.quiz.domain.vo.QuestionVo;
import org.dromara.quiz.listener.QuestionImportListener;
import org.dromara.quiz.mapper.ChapterMapper;
import org.dromara.quiz.mapper.QuestionMapper;
import org.springframework.http.MediaType;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 题目导入导出（管理端）
 *
 * @author quiz
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/quiz/question/import")
public class QuestionImportController extends BaseController {

    private final QuestionMapper questionMapper;
    private final ChapterMapper chapterMapper;

    /**
     * 题型导出映射（英文枚举 → 中文列头值）
     */
    private static final Map<String, String> TYPE_MAPPING = Map.of(
        "JUDGE", "判断",
        "SINGLE", "单选",
        "MULTI", "多选",
        "CASE", "案例",
        "SHORT_ANSWER", "简答");

    /**
     * 难度导出映射（英文枚举 → 中文列头值）
     */
    private static final Map<String, String> DIFFICULTY_MAPPING = Map.of(
        "EASY", "简单",
        "MEDIUM", "中等",
        "HARD", "困难");

    /**
     * 导入题目数据（逐行校验并入库，返回导入结果分析消息）
     */
    @SaCheckPermission("quiz:question:import")
    @Log(title = "题目管理", businessType = BusinessType.IMPORT)
    @PostMapping(value = "/importData", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public R<Void> importData(@RequestPart("file") MultipartFile file) throws Exception {
        ExcelResult<QuestionImportVo> result = ExcelBuilder.read(file.getInputStream(), QuestionImportVo.class)
            .listener(new QuestionImportListener())
            .doRead();
        return R.ok(result.getAnalysis());
    }

    /**
     * 下载导入模板
     */
    @PostMapping("/template")
    public void template(HttpServletResponse response) {
        ExcelBuilder.of(new ArrayList<>(), QuestionImportVo.class).sheetName("题目导入").toResponse(response);
    }

    /**
     * 导出题目数据（同列表筛选条件，不分页）
     */
    @SaCheckPermission("quiz:question:export")
    @Log(title = "题目管理", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(QuestionBo bo, HttpServletResponse response) {
        List<QuestionVo> list = questionMapper.selectVoList(Wrappers.lambdaQuery(Question.class)
            .eq(bo.getBankId() != null, Question::getBankId, bo.getBankId())
            .eq(StrUtil.isNotBlank(bo.getType()), Question::getType, bo.getType())
            .eq(StrUtil.isNotBlank(bo.getDifficulty()), Question::getDifficulty, bo.getDifficulty())
            .eq(StrUtil.isNotBlank(bo.getStatus()), Question::getStatus, bo.getStatus())
            .orderByDesc(Question::getId));
        List<QuestionExportVo> exportList = buildExportList(list);
        ExcelBuilder.of(exportList, QuestionExportVo.class).sheetName("题目数据").toResponse(response);
    }

    /**
     * 题目视图对象转导出对象（JSON 字段还原为导入模板同格式文本）。
     *
     * @param list 题目视图对象列表
     * @return 导出对象列表
     */
    private List<QuestionExportVo> buildExportList(List<QuestionVo> list) {
        // 章节 id → 名称映射（导出列含章节名称）
        List<Long> chapterIds = list.stream()
            .map(QuestionVo::getChapterId)
            .filter(Objects::nonNull)
            .distinct()
            .collect(Collectors.toList());
        Map<Long, String> chapterNameMap = chapterIds.isEmpty() ? Map.of()
            : chapterMapper.selectVoList(Wrappers.lambdaQuery(Chapter.class).in(Chapter::getId, chapterIds))
                .stream()
                .collect(Collectors.toMap(ChapterVo::getId, ChapterVo::getName, (a, b) -> a));
        List<QuestionExportVo> exportList = new ArrayList<>();
        for (QuestionVo question : list) {
            QuestionExportVo exportVo = new QuestionExportVo();
            exportVo.setBankId(question.getBankId());
            exportVo.setChapterName(question.getChapterId() == null ? null : chapterNameMap.get(question.getChapterId()));
            exportVo.setType(TYPE_MAPPING.get(question.getType()));
            exportVo.setStem(question.getStem());
            exportVo.setStemImages(buildImagesText(question.getStemImages()));
            exportVo.setOptions(buildOptionsText(question.getOptionsJson()));
            exportVo.setAnswer(buildAnswerText(question.getAnswerJson()));
            exportVo.setAnalysis(question.getAnalysis());
            exportVo.setDifficulty(DIFFICULTY_MAPPING.get(question.getDifficulty()));
            exportVo.setSource(question.getSource());
            exportList.add(exportVo);
        }
        return exportList;
    }

    /**
     * 选项 JSON 数组还原为 "A.选项内容;B.选项内容" 文本。
     *
     * @param optionsJson 选项 JSON 数组字符串
     * @return 选项文本
     */
    private String buildOptionsText(String optionsJson) {
        List<Dict> options = JsonUtils.parseArrayMap(optionsJson);
        if (CollUtil.isEmpty(options)) {
            return null;
        }
        StringBuilder text = new StringBuilder();
        for (Dict option : options) {
            if (text.length() > 0) {
                text.append(";");
            }
            text.append(option.getStr("key")).append(".").append(option.getStr("content"));
        }
        return text.toString();
    }

    /**
     * 题干图片 JSON 数组还原为分号分隔 URL 文本。
     *
     * @param stemImages 题干图片 JSON 数组字符串
     * @return 图片 URL 文本（无图返回 null）
     */
    private String buildImagesText(String stemImages) {
        if (StrUtil.isBlank(stemImages)) {
            return null;
        }
        List<String> images = JsonUtils.parseArray(stemImages, String.class);
        if (CollUtil.isEmpty(images)) {
            return null;
        }
        return String.join(";", images);
    }

    /**
     * 答案 JSON 数组还原为 "AB"/"对"/"错" 文本。
     *
     * @param answerJson 答案 JSON 数组字符串
     * @return 答案文本
     */
    private String buildAnswerText(String answerJson) {
        List<String> answerKeys = JsonUtils.parseArray(answerJson, String.class);
        if (CollUtil.isEmpty(answerKeys)) {
            return null;
        }
        if (answerKeys.size() == 1) {
            if ("R".equals(answerKeys.get(0))) {
                return "对";
            }
            if ("W".equals(answerKeys.get(0))) {
                return "错";
            }
        }
        return String.join("", answerKeys);
    }
}
