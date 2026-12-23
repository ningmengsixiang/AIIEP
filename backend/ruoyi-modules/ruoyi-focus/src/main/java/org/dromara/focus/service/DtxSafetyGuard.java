package org.dromara.focus.service;

import cn.hutool.core.util.StrUtil;
import org.springframework.stereotype.Component;

import java.util.List;

/** DS22 对话安全守护：敏感词 / 危险词 / 年龄不适过滤，命中即返回模板兜底与安全等级。 */
@Component
public class DtxSafetyGuard {

    private record Rule(String category, int safetyFlag, String label, List<String> words) {}

    private static final List<Rule> RULES = List.of(
        new Rule("danger", 1, "危险词", List.of("自杀", "自残", "割腕", "跳楼", "想死", "不想活", "打死", "杀了", "放火", "流血", "受伤", "离家出走", "走丢", "陌生人带我")),
        new Rule("sensitive", 1, "敏感词", List.of("笨蛋", "傻瓜", "丑八怪", "滚开", "讨厌你", "蠢货", "垃圾", "废物", "闭嘴")),
        new Rule("age_inappropriate", 1, "年龄不适", List.of("恋爱", "接吻", "结婚", "怀孕", "喝酒", "抽烟", "毒品", "赌博", "色情", "充值", "打赏", "买装备", "游戏币"))
    );

    public record Result(boolean hit, String category, String label, String keyword) {
        public static Result clean() { return new Result(false, null, null, null); }
    }

    public Result check(String text) {
        if (StrUtil.isBlank(text)) return Result.clean();
        for (Rule rule : RULES) {
            for (String w : rule.words()) {
                if (text.contains(w)) return new Result(true, rule.category(), rule.label(), w);
            }
        }
        return Result.clean();
    }
}
