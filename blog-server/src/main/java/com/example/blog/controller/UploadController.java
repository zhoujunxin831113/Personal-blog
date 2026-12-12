package com.example.blog.controller;

import com.example.blog.common.BizException;
import com.example.blog.common.Result;
import com.example.blog.common.ResultCode;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Locale;
import java.util.UUID;

/**
 * 图片上传（需登录，由 SecurityConfig 兜底）。
 * 校验后缀 + Content-Type + 大小，UUID 重命名按 yyyy/MM 分目录落盘，
 * 禁止使用原始文件名（防路径穿越）。
 */
@RestController
@RequiredArgsConstructor
public class UploadController {

    private static final long MAX_SIZE = 2L * 1024 * 1024;
    private static final List<String> ALLOWED_EXT = List.of("jpg", "jpeg", "png", "webp");
    private static final DateTimeFormatter MONTH_DIR = DateTimeFormatter.ofPattern("yyyy/MM");

    @Value("${blog.upload-dir:./uploads}")
    private String uploadDir;

    @PostMapping("/api/upload")
    public Result<Map<String, String>> upload(@RequestParam("file") MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BizException(ResultCode.BAD_REQUEST, "上传文件不能为空");
        }
        if (file.getSize() > MAX_SIZE) {
            throw new BizException(ResultCode.BAD_REQUEST, "图片大小不能超过2MB");
        }
        String contentType = file.getContentType();
        if (contentType == null || !contentType.toLowerCase(Locale.ROOT).startsWith("image/")) {
            throw new BizException(ResultCode.BAD_REQUEST, "只允许上传图片文件");
        }

        String original = file.getOriginalFilename();
        String ext = extractExt(original);
        if (!ALLOWED_EXT.contains(ext)) {
            throw new BizException(ResultCode.BAD_REQUEST, "只支持 jpg/jpeg/png/webp 格式");
        }

        // UUID 重命名 + 月份分目录，原始文件名不落盘；
        // 必须转绝对路径，否则 MultipartFile.transferTo 会把相对路径解析到 Tomcat 临时目录
        String relativePath = LocalDate.now().format(MONTH_DIR)
                + "/" + UUID.randomUUID().toString().replace("-", "") + "." + ext;
        Path target = Paths.get(uploadDir).toAbsolutePath().resolve(relativePath).normalize();
        try {
            Files.createDirectories(target.getParent());
            file.transferTo(target.toFile());
        } catch (IOException e) {
            throw new BizException(ResultCode.SERVER_ERROR, "文件保存失败");
        }
        return Result.success(Map.of("url", "/uploads/" + relativePath));
    }

    private String extractExt(String filename) {
        if (filename == null || !filename.contains(".")) {
            return "";
        }
        // 只取最后一个点之后的后缀并转小写
        return filename.substring(filename.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
    }
}
