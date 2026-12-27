-- 题目图片渲染与预览增量脚本（存量库执行；新库直接执行 wx_quiz.sql + wx_quiz_seed.sql）
-- 题干/解析图片 URL 数组（需求 FR-C08）；选项图片存于 options_json 元素 image 字段，无需 DDL。
-- 1) 题干图片
alter table question
    add column stem_images json default null comment '题干图片 URL 数组（FR-C08）' after stem;

-- 2) 解析图片
alter table question
    add column analysis_images json default null comment '解析图片 URL 数组（FR-C08）' after analysis;
