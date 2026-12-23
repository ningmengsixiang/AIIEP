package org.dromara.focus.integration;

import cn.hutool.core.util.StrUtil;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.exception.ServiceException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/**
 * 筛查视频本地私有存储（替代 OSS 私有桶 focus-screen，T35/T36）。
 *
 * <p>分片 5MB、上传凭证 15 分钟；对象键不公开，访问仅通过 HMAC 签名 URL；
 * 删除即物理删除文件，满足默认分析完成即删 / 最长 7 天的生命周期约束。</p>
 */
@Slf4j
@Component
public class ScreenVideoStorage {

    @Value("${focus.media.dir:${user.home}/.aiep-focus/media}")
    private String mediaDir;

    @Value("${focus.screen.video.sign-secret:aiep-focus-screen-video-secret}")
    private String signSecret;

    public Path root() {
        return Paths.get(mediaDir).toAbsolutePath().normalize();
    }

    private Path chunksRoot(String jobId) {
        return root().resolve("_screen-chunks").resolve(jobId);
    }

    public void writeChunk(String jobId, String objectKey, int chunkIndex, int totalChunks, byte[] bytes) {
        if (chunkIndex < 0 || totalChunks < 1 || totalChunks > 64 || chunkIndex >= totalChunks) {
            throw new ServiceException("分片序号不合法", 400);
        }
        if (bytes == null || bytes.length == 0) {
            throw new ServiceException("分片内容为空", 400);
        }
        try {
            Path dir = chunksRoot(jobId);
            Files.createDirectories(dir);
            Files.write(dir.resolve(String.format("%03d.part", chunkIndex)), bytes,
                StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
            Files.writeString(dir.resolve("meta.txt"), totalChunks + "\n" + objectKey, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new ServiceException("视频分片写入失败", 500);
        }
    }

    /** 所有分片到齐后合并为最终对象；返回对象字节大小，未到齐返回 -1 */
    public long assembleIfComplete(String jobId, String objectKey) {
        Path dir = chunksRoot(jobId);
        if (!Files.isDirectory(dir)) {
            return -1;
        }
        int total = totalChunks(jobId);
        if (total <= 0) {
            return -1;
        }
        List<Path> parts = new ArrayList<>();
        for (int i = 0; i < total; i++) {
            Path p = dir.resolve(String.format("%03d.part", i));
            if (!Files.exists(p)) {
                return -1;
            }
            parts.add(p);
        }
        try {
            Path target = resolveObject(objectKey);
            Files.createDirectories(target.getParent());
            try (var out = Files.newOutputStream(target, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING)) {
                for (Path p : parts) {
                    Files.copy(p, out);
                }
            }
            long size = Files.size(target);
            cleanupDir(dir);
            return size;
        } catch (IOException e) {
            throw new ServiceException("视频合并失败", 500);
        }
    }

    public int uploadedChunks(String jobId) {
        Path dir = chunksRoot(jobId);
        if (!Files.isDirectory(dir)) return 0;
        try (Stream<Path> s = Files.list(dir)) {
            return (int) s.filter(p -> p.getFileName().toString().endsWith(".part")).count();
        } catch (IOException e) {
            return 0;
        }
    }

    public int totalChunks(String jobId) {
        Path meta = chunksRoot(jobId).resolve("meta.txt");
        if (!Files.exists(meta)) return 0;
        try {
            String first = Files.readAllLines(meta, StandardCharsets.UTF_8).get(0).trim();
            return Integer.parseInt(first);
        } catch (Exception e) {
            return 0;
        }
    }

    public long sizeOf(String objectKey) {
        try {
            Path p = resolveObject(objectKey);
            return Files.exists(p) ? Files.size(p) : 0;
        } catch (Exception e) {
            return 0;
        }
    }

    public boolean deleteObject(String objectKey) {
        try {
            Path p = resolveObject(objectKey);
            boolean deleted = Files.deleteIfExists(p);
            return deleted || !Files.exists(p);
        } catch (Exception e) {
            log.warn("筛查视频删除失败 objectKey={}", objectKey, e);
            return false;
        }
    }

    public byte[] readObject(String objectKey) {
        try {
            Path p = resolveObject(objectKey);
            if (!Files.exists(p)) {
                return null;
            }
            return Files.readAllBytes(p);
        } catch (IOException e) {
            return null;
        }
    }

    private Path resolveObject(String objectKey) {
        Path base = root().resolve("screen").normalize();
        if (StrUtil.isBlank(objectKey) || objectKey.contains("..")) {
            throw new ServiceException("视频对象键不合法", 400);
        }
        Path p = base.resolve(objectKey.replace("screen/", "")).normalize();
        if (!p.startsWith(base)) {
            throw new ServiceException("视频对象键不合法", 400);
        }
        return p;
    }

    private void cleanupDir(Path dir) {
        try (Stream<Path> s = Files.walk(dir)) {
            s.sorted(Comparator.reverseOrder()).forEach(p -> {
                try { Files.deleteIfExists(p); } catch (IOException ignored) {}
            });
        } catch (IOException ignored) {
        }
    }

    /** 生成 5 分钟有效的视频访问签名 URL（需登录家长 token 获取，但播放本身仅凭签名） */
    public String signedUrl(Long screenId, String jobId, long expiresAtMillis) {
        String payload = screenId + ":" + jobId + ":" + expiresAtMillis;
        String b64 = Base64.getUrlEncoder().withoutPadding().encodeToString(payload.getBytes(StandardCharsets.UTF_8));
        return "/api/parent/screen-video/" + b64 + "." + hmac(b64);
    }

    /** 校验签名，返回 [screenId, jobId, expiresAtMillis]；无效返回 null */
    public String[] verifySignedUrl(String token) {
        if (StrUtil.isBlank(token) || !token.contains(".")) return null;
        String[] parts = token.split("\\.", 2);
        if (!constantEquals(hmac(parts[0]), parts[1])) return null;
        try {
            String payload = new String(Base64.getUrlDecoder().decode(parts[0]), StandardCharsets.UTF_8);
            String[] f = payload.split(":");
            if (f.length != 3) return null;
            if (Long.parseLong(f[2]) < System.currentTimeMillis()) return null;
            return f;
        } catch (Exception e) {
            return null;
        }
    }

    public String sha256Hex(String s) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] d = md.digest(s.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : d) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            return null;
        }
    }

    private String hmac(String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(signSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] sig = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(sig);
        } catch (Exception e) {
            throw new ServiceException("签名失败", 500);
        }
    }

    private boolean constantEquals(String a, String b) {
        return a != null && b != null && MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8), b.getBytes(StandardCharsets.UTF_8));
    }
}
