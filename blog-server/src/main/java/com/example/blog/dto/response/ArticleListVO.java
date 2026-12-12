package com.example.blog.dto.response;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 文章列表 / 我的文章视图。不含完整 content，仅带 200 字摘要。
 * tags 由 MyBatis 的 JacksonTypeHandler 直接把库中 JSON 反序列化为 List。
 */
@Data
public class ArticleListVO {

    private Long id;

    private String title;

    /** LEFT(content, 200) 截取的摘要 */
    private String summary;

    private String cover;

    private String category;

    private List<String> tags;

    private Integer views;

    private LocalDateTime createdAt;

    /** 作者展示名：nickname 优先，为空回退 username */
    private String authorName;

    private String username;

    /** 仅「我的文章」需要，公开列表固定为 published */
    private String status;
}
