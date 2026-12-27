package org.dromara.quiz.mapper;

import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.quiz.domain.Note;

/**
 * 题目笔记Mapper接口
 */
public interface NoteMapper extends BaseMapperPlus<Note, Note> {

    /**
     * 复活已删除的笔记行（绕过 @TableLogic 的自动过滤）：
     * user_id + question_id 有唯一键，旧笔记逻辑删除后重新保存需先恢复原行再更新内容
     */
    @Update("update note set deleted = 0 where user_id = #{userId} and question_id = #{questionId}")
    int restore(@Param("userId") Long userId, @Param("questionId") Long questionId);

}
