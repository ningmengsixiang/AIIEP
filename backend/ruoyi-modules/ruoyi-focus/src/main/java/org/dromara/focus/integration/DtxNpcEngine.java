package org.dromara.focus.integration;

import java.util.List;
import java.util.Map;

/** DTx NPC 对话引擎 SPI：PRESET 预置话术（试点默认）与 LLM（预留 OpenAI 兼容网关）。 */
public interface DtxNpcEngine {

    /** 引擎类型：1 预置 2 大模型。 */
    String engineType();

    String modelVersion();

    /** 生成一轮 NPC 回复；返回 null 表示不可用，由上层回退预置话术。 */
    NpcTurn reply(NpcRequest request);

    record NpcRequest(List<Map<String, Object>> dialogs, int turnIndex, String message, String emotion,
                      String childName, String sceneName, String sceneCode) {}

    record NpcTurn(String reply, String intent, String templateId, String engineType, String modelVersion,
                   boolean aiFlag, boolean fallback) {}
}
