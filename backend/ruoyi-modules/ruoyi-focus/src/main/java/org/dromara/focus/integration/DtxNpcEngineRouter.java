package org.dromara.focus.integration;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/** 按 focus.dtx.engine 选择引擎；LLM 不可用时自动回退 PRESET，并保证任何异常都有模板兜底。 */
@Component
@RequiredArgsConstructor
public class DtxNpcEngineRouter {

    private final List<DtxNpcEngine> engines;

    @Value("${focus.dtx.engine:PRESET}")
    private String configured;

    public DtxNpcEngine.NpcTurn reply(List<Map<String, Object>> dialogs, int turnIndex, String message, String emotion,
                                      String childName, String sceneName, String sceneCode) {
        DtxNpcEngine.NpcRequest req = new DtxNpcEngine.NpcRequest(dialogs, turnIndex, message, emotion, childName, sceneName, sceneCode);
        DtxNpcEngine preset = find("1");
        if ("LLM".equalsIgnoreCase(configured)) {
            DtxNpcEngine llm = find("2");
            if (llm != null) {
                try {
                    DtxNpcEngine.NpcTurn t = llm.reply(req);
                    if (t != null && t.reply() != null && !t.reply().isBlank()) return t;
                } catch (Exception ignored) {
                    // 回退预置话术
                }
            }
        }
        if (preset == null) {
            return new DtxNpcEngine.NpcTurn("我在这里陪着你，我们慢慢来，也可以请老师来帮忙。", "fallback", "PRESET-FALLBACK", "1", "preset-dtx-v1", false, true);
        }
        return preset.reply(req);
    }

    public String configuredEngine() {
        return configured == null ? "PRESET" : configured.toUpperCase();
    }

    private DtxNpcEngine find(String type) {
        if (engines == null) return null;
        for (DtxNpcEngine e : engines) if (type.equals(e.engineType())) return e;
        return null;
    }
}
