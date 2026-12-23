package org.dromara.focus.integration;

import cn.hutool.core.util.StrUtil;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** 试点样例分析适配器（本地规则，不调用外部合作模型）；失败可由调用方重试（T36）。 */
@Component
public class LocalScreenAnalysisClient implements ScreenAnalysisClient {

    private final Map<String, Map<String, Object>> tasks = new ConcurrentHashMap<>();

    @Override
    public String submit(String screenNo, Long screenId, Map<String, Object> quality) {
        String taskId = "LOCAL-" + screenId + "-" + System.currentTimeMillis();
        Map<String, Object> t = new LinkedHashMap<>();
        t.put("taskId", taskId);
        t.put("screenId", screenId);
        int lighting = num(quality == null ? null : quality.get("lightingScore"), 75);
        int blur = num(quality == null ? null : quality.get("blurScore"), 75);
        int duration = num(quality == null ? null : quality.get("durationSec"), 180);
        // 三维样例指标（仅用于合作模型接入前的本地演示；0–100，越高表示表现越好）
        int attention = clamp(55 + (duration - 180) / 6 + (blur - 70) / 3);
        int social = clamp(58 + (lighting - 70) / 4 + (blur - 70) / 5);
        int adaptive = clamp(60 + (duration - 180) / 8 + (lighting - 70) / 6);
        List<Map<String, Object>> dims = new ArrayList<>();
        dims.add(dim("attention", "专注参与", attention));
        dims.add(dim("social", "互动回应", social));
        dims.add(dim("adaptive", "适应与配合", adaptive));
        List<Map<String, Object>> clips = new ArrayList<>();
        Map<String, Object> c1 = new LinkedHashMap<>();
        c1.put("startSec", 35); c1.put("label", "亲子互动片段"); c1.put("note", "示例片段：共同注意与回应");
        clips.add(c1);
        Map<String, Object> c2 = new LinkedHashMap<>();
        c2.put("startSec", 110); c2.put("label", "任务配合片段"); c2.put("note", "示例片段：跟随指令与完成");
        clips.add(c2);
        t.put("status", "pending");
        t.put("result", Map.of("dims", dims, "clips", clips));
        tasks.put(taskId, t);
        return taskId;
    }

    @Override
    public Map<String, Object> query(String taskId) {
        Map<String, Object> t = tasks.get(taskId);
        if (t == null) {
            Map<String, Object> fail = new LinkedHashMap<>();
            fail.put("status", "failed");
            fail.put("failReason", "分析任务不存在或已过期");
            return fail;
        }
        Map<String, Object> ready = new LinkedHashMap<>(t);
        ready.put("status", "success");
        return ready;
    }

    private static Map<String, Object> dim(String code, String name, int score) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("code", code); m.put("name", name); m.put("score", score);
        return m;
    }
    private static int num(Object o, int def) {
        if (o instanceof Number n) return n.intValue();
        if (o != null && StrUtil.isNotBlank(String.valueOf(o))) {
            try { return Integer.parseInt(String.valueOf(o).trim()); } catch (Exception ignored) {}
        }
        return def;
    }
    private static int clamp(int v) { return Math.max(20, Math.min(98, v)); }
}
