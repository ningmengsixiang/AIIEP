package org.dromara.focus.integration;

import cn.hutool.core.util.StrUtil;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/** PRESET 预置话术引擎：模板 + 变量（{name}/{scene}）+ 情绪分支 + 场景脚本兜底。 */
@Component
public class PresetDtxNpcEngine implements DtxNpcEngine {

    private static final String GENERIC_FALLBACK = "我在这里陪着你，我们慢慢来，也可以请老师来帮忙。";

    @Override
    public String engineType() {
        return "1";
    }

    @Override
    public String modelVersion() {
        return "preset-dtx-v1";
    }

    @Override
    public NpcTurn reply(NpcRequest req) {
        List<Map<String, Object>> dialogs = req.dialogs();
        if (dialogs == null || dialogs.isEmpty()) {
            return new NpcTurn(GENERIC_FALLBACK, "fallback", "PRESET-FALLBACK", "1", modelVersion(), false, true);
        }
        int index = Math.floorMod(req.turnIndex(), dialogs.size());
        String intent = StrUtil.trimToNull(req.message());
        if (intent != null) {
            String matched = null;
            for (int i = 0; i < dialogs.size(); i++) {
                String di = str(dialogs.get(i).get("intent"));
                if (di != null && (intent.contains(di) || ("greet".equals(di) && (intent.contains("你好") || intent.contains("嗨") || intent.toLowerCase().contains("hello"))))) {
                    index = i;
                    matched = di;
                    break;
                }
            }
            if (matched == null && StrUtil.isNotBlank(req.emotion())) {
                // 未命中意图时仍按轮次模板回复，情绪仅做分支选择
            }
        }
        Map<String, Object> dialog = dialogs.get(index);
        String reply = str(dialog.get("reply"));
        if (StrUtil.isBlank(reply)) reply = GENERIC_FALLBACK;
        String emotion = StrUtil.trimToNull(req.emotion());
        if (emotion != null && dialog.get("emotionBranches") instanceof Map<?, ?> branches) {
            Object branch = branches.get(emotion);
            if (branch != null && StrUtil.isNotBlank(String.valueOf(branch))) reply = String.valueOf(branch);
        }
        reply = reply.replace("{name}", StrUtil.blankToDefault(req.childName(), "小朋友"))
            .replace("{scene}", StrUtil.blankToDefault(req.sceneName(), "这里"));
        String di = StrUtil.blankToDefault(str(dialog.get("intent")), "dialog");
        String templateId = "DIALOG-" + (index + 1) + "-" + di;
        return new NpcTurn(reply, di, templateId, "1", modelVersion(), false, false);
    }

    private static String str(Object v) { return v == null ? null : String.valueOf(v); }
}
