package org.dromara.focus.service;

import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import org.dromara.common.core.exception.ServiceException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * 本地媒体存储（T32 家庭任务示范 / 打卡照片与短视频）。
 *
 * <p>开发与试点环境不依赖 MinIO，文件保存至 {@code focus.media.dir}（默认 ~/.aiep-focus/media），
 * 通过只读静态路径 {@code /api/media/{fileId}} 访问；fileId 为不可猜测的 UUID + 扩展名。
 * 仅允许图片与视频，单文件 ≤ 10MB；视频时长 ≤ 30 秒由业务层校验。</p>
 *
 * @author aiep-focus
 */
@Service
public class LocalMediaService {

    private static final long MAX_SIZE = 10L * 1024 * 1024;
    private static final Set<String> IMAGE_EXTS = Set.of("jpg", "jpeg", "png", "webp", "gif", "bmp");
    private static final Set<String> VIDEO_EXTS = Set.of("mp4", "mov", "m4v", "webm", "3gp");

    @Value("${focus.media.dir:${user.home}/.aiep-focus/media}")
    private String mediaDir;

    public Path dir() {
        Path path = Paths.get(mediaDir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(path);
        } catch (IOException e) {
            throw new ServiceException("媒体目录初始化失败", 500);
        }
        return path;
    }

    public Map<String, Object> store(MultipartFile file, String kind) {
        if (file == null || file.isEmpty()) {
            throw new ServiceException("上传文件不能为空", 400);
        }
        long fileSize = file.getSize();
        if (fileSize > MAX_SIZE) {
            throw new ServiceException("单个文件不能超过 10MB", 400);
        }
        String original = StrUtil.blankToDefault(file.getOriginalFilename(), "media");
        String ext = StrUtil.subAfter(original, ".", true).toLowerCase(Locale.ROOT);
        boolean image = IMAGE_EXTS.contains(ext);
        boolean video = VIDEO_EXTS.contains(ext);
        if (!image && !video) {
            throw new ServiceException("仅支持图片（jpg/png/webp/gif）或视频（mp4/mov/webm）", 400);
        }
        if ("image".equalsIgnoreCase(kind) && !image) {
            throw new ServiceException("请上传图片文件", 400);
        }
        if ("video".equalsIgnoreCase(kind) && !video) {
            throw new ServiceException("请上传视频文件", 400);
        }
        String fileId = IdUtil.fastSimpleUUID() + "." + ext;
        try {
            file.transferTo(dir().resolve(fileId).toFile());
        } catch (IOException e) {
            throw new ServiceException("文件保存失败，请重试", 500);
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("fileId", fileId);
        out.put("url", "/api/media/" + fileId);
        out.put("originalName", StrUtil.maxLength(original, 120));
        out.put("mediaType", video ? "video" : "image");
        out.put("size", fileSize);
        return out;
    }

    public boolean isVideo(String fileId) {
        String ext = StrUtil.subAfter(StrUtil.blankToDefault(fileId, ""), ".", true).toLowerCase(Locale.ROOT);
        return VIDEO_EXTS.contains(ext);
    }

    public boolean isImage(String fileId) {
        String ext = StrUtil.subAfter(StrUtil.blankToDefault(fileId, ""), ".", true).toLowerCase(Locale.ROOT);
        return IMAGE_EXTS.contains(ext);
    }

    public void validateIds(List<String> ids) {
        if (ids == null) {
            return;
        }
        for (String id : ids) {
            if (StrUtil.isBlank(id) || id.contains("/") || id.contains("\\") || id.contains("..")) {
                throw new ServiceException("媒体文件标识不合法", 400);
            }
            if (!isImage(id) && !isVideo(id)) {
                throw new ServiceException("媒体文件类型不合法：" + StrUtil.maxLength(id, 30), 400);
            }
        }
    }
}
