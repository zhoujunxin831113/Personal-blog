package com.example.blog.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("articles")
public class Article {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long authorId;

    private String title;

    /** Markdown 原文，渲染后的 HTML 不入库 */
    private String content;

    private String cover;

    /** 分类名称字符串 */
    private String category;

    /** 标签 JSON 数组原文，如 ["MySQL","随笔"] */
    private String tags;

    /** draft 草稿 / published 已发布 */
    private String status;

    private Integer views;

    /** 软删除时间，NULL 为未删除 */
    private LocalDateTime deletedAt;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
