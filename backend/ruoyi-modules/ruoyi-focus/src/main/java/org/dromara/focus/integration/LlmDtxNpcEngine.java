package org.dromara.focus.integration;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * 大模型对话网关适配器预留（focus.dtx.engine=LLM）。
 * 生产接入 OpenAI 兼容网关时在此发起请求；未配置或调用失败返回 null，由 DtxNpcEngineRouter 回退 PRESET。
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "focus.dtx.engine", havingValue = "LLM")
public class LlmDtxNpcEngine implements DtxNpcEngine {

    @Override
    public String engineType() {
        return "2";
    }

    @Override
    public String modelVersion() {
        return "llm-gateway-reserved";
    }

    @Override
    public NpcTurn reply(NpcRequest request) {
        // 预留：读取 focus.dtx.llm.* 配置调用 OpenAI 兼容 /chat/completions；当前未配置网关，返回 null 触发预置话术兜底
        return null;
    }
}
