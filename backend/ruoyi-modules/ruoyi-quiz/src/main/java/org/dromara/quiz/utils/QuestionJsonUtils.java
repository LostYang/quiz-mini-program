package org.dromara.quiz.utils;

import cn.hutool.core.util.StrUtil;
import org.dromara.common.json.utils.JsonUtils;
import org.dromara.quiz.domain.model.QuestionOption;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 题目 JSON 字段解析与判分工具
 * <p>
 * 判分规则（与需求 FR-题型一致）：
 * 判断/单选/多选均为「用户答案集合 == 正确答案集合」——多选题全对才得分，漏选/错选均判错。
 */
public final class QuestionJsonUtils {

    private QuestionJsonUtils() {
    }

    /**
     * 解析选项数组（空安全）
     */
    public static List<QuestionOption> parseOptions(String optionsJson) {
        if (StrUtil.isBlank(optionsJson)) {
            return List.of();
        }
        List<QuestionOption> list = JsonUtils.parseArray(optionsJson, QuestionOption.class);
        return list == null ? List.of() : list;
    }

    /**
     * 解析答案数组（空安全，兼容用户答案 JSON）
     */
    public static List<String> parseAnswer(String answerJson) {
        if (StrUtil.isBlank(answerJson)) {
            return List.of();
        }
        List<String> list = JsonUtils.parseArray(answerJson, String.class);
        return list == null ? List.of() : list;
    }

    /**
     * 解析图片 URL 数组（题干/解析图片，空安全，FR-C08）
     */
    public static List<String> parseImages(String imagesJson) {
        if (StrUtil.isBlank(imagesJson)) {
            return List.of();
        }
        List<String> list = JsonUtils.parseArray(imagesJson, String.class);
        return list == null ? List.of() : list.stream().filter(StrUtil::isNotBlank).toList();
    }

    /**
     * 客观题判分：集合完全相等才判对（多选全对才得分）
     */
    public static boolean judge(List<String> correctAnswer, List<String> userAnswer) {
        if (correctAnswer == null || correctAnswer.isEmpty()) {
            return false;
        }
        Set<String> correct = new LinkedHashSet<>(correctAnswer);
        Set<String> user = userAnswer == null ? new LinkedHashSet<>() : new LinkedHashSet<>(userAnswer);
        return correct.equals(user);
    }
}
