package com.example.blog.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * 新建 / 编辑文章请求。authorId 不从前端取，由 Controller 从登录上下文注入。
 */
@Data
public class ArticleSaveRequest {

    @NotBlank(message = "标题不能为空")
    @Size(max = 100, message = "标题最长100字")
    private String title;

    @NotBlank(message = "正文不能为空")
    @Size(min = 10, message = "正文至少10个字符")
    private String content;

    @Size(max = 500, message = "封面地址最长500字符")
    private String cover;

    @Size(max = 50, message = "分类最长50字")
    private String category;

    /** 标签最多 5 个，以 JSON 数组字符串存库 */
    @Size(max = 5, message = "标签最多5个")
    private List<String> tags;

    /** 缺省由 Service 补为 draft；只允许 draft/published */
    @Pattern(regexp = "draft|published", message = "状态只能是 draft 或 published")
    private String status;
}
