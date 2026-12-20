package org.dromara.system.controller.monitor;

import cn.dev33.satoken.annotation.SaCheckPermission;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.json.utils.JsonUtils;
import org.dromara.common.redis.utils.RedisUtils;
import org.redisson.spring.data.connection.RedissonConnectionFactory;
import org.springframework.data.redis.connection.RedisConnection;
import org.springframework.data.redis.core.RedisConnectionUtils;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 缓存监控
 *
 * @author Lion Li
 */
@RequiredArgsConstructor
@RestController
@RequestMapping("/monitor/cache")
public class CacheController {

    private final RedissonConnectionFactory connectionFactory;

    /**
     * 获取缓存监控列表
     */
    @SaCheckPermission("monitor:cache:list")
    @GetMapping()
    public R<CacheListInfoVo> getInfo() throws Exception {
        RedisConnection connection = connectionFactory.getConnection();
        try {
            Properties commandStats = connection.commands().info("commandstats");
            List<Map<String, String>> pieList = new ArrayList<>();
        if (commandStats != null) {
            commandStats.stringPropertyNames().forEach(key -> {
                Map<String, String> data = new HashMap<>(2);
                String property = commandStats.getProperty(key);
                data.put("name", StringUtils.removeStart(key, "cmdstat_"));
                data.put("value", StringUtils.substringBetween(property, "calls=", ",usec"));
                pieList.add(data);
            });
        }
        return R.ok(new CacheListInfoVo(
            connection.commands().info(),
            connection.commands().dbSize(), pieList));
        } finally {
            // 归还连接给连接池
            RedisConnectionUtils.releaseConnection(connection, connectionFactory);
        }
    }

    /**
     * 缓存监控列表信息
     *
     * @param info         信息
     * @param dbSize       数据库
     * @param commandStats 命令统计
     */
    public record CacheListInfoVo(Properties info, Long dbSize, List<Map<String, String>> commandStats) {}

    /**
     * 获取缓存名称列表(按键前缀分组)
     */
    @SaCheckPermission("monitor:cache:list")
    @GetMapping("/getNames")
    public R<List<Map<String, Object>>> getNames() {
        Map<String, Long> grouped = RedisUtils.keys("*").stream()
            .collect(Collectors.groupingBy(
                key -> key.contains(":") ? StringUtils.substringBefore(key, ":") : key,
                Collectors.counting()));
        List<Map<String, Object>> list = new ArrayList<>();
        grouped.forEach((name, count) -> {
            Map<String, Object> item = new LinkedHashMap<>(2);
            item.put("cacheName", name);
            item.put("remark", "共 " + count + " 个键");
            list.add(item);
        });
        list.sort(Comparator.comparing(item -> String.valueOf(item.get("cacheName"))));
        return R.ok(list);
    }

    /**
     * 获取缓存键名列表
     */
    @SaCheckPermission("monitor:cache:list")
    @GetMapping("/getKeys/{cacheName}")
    public R<List<String>> getKeys(@PathVariable String cacheName) {
        List<String> keys = new ArrayList<>(RedisUtils.keys(cacheName + ":*"));
        if (RedisUtils.isExistsObject(cacheName)) {
            keys.add(cacheName);
        }
        Collections.sort(keys);
        return R.ok(keys);
    }

    /**
     * 获取缓存内容
     */
    @SaCheckPermission("monitor:cache:list")
    @GetMapping("/getValue/{cacheName}/{cacheKey}")
    public R<Map<String, Object>> getValue(@PathVariable String cacheName, @PathVariable String cacheKey) {
        Map<String, Object> map = new LinkedHashMap<>(3);
        map.put("cacheName", cacheName);
        map.put("cacheKey", cacheKey);
        map.put("cacheValue", JsonUtils.toJsonString(RedisUtils.getCacheObject(cacheKey)));
        return R.ok(map);
    }

    /**
     * 清理指定名称缓存
     */
    @SaCheckPermission("monitor:cache:list")
    @DeleteMapping("/clearCacheName/{cacheName}")
    public R<Void> clearCacheName(@PathVariable String cacheName) {
        RedisUtils.deleteKeys(cacheName + ":*");
        RedisUtils.deleteObject(cacheName);
        return R.ok();
    }

    /**
     * 清理指定键名缓存
     */
    @SaCheckPermission("monitor:cache:list")
    @DeleteMapping("/clearCacheKey/{cacheKey}")
    public R<Void> clearCacheKey(@PathVariable String cacheKey) {
        RedisUtils.deleteObject(cacheKey);
        return R.ok();
    }

    /**
     * 清理全部缓存
     */
    @SaCheckPermission("monitor:cache:list")
    @DeleteMapping("/clearCacheAll")
    public R<Void> clearCacheAll() {
        RedisUtils.deleteKeys("*");
        return R.ok();
    }

}
