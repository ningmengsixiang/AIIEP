package org.dromara.focus.constant;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 知情同意范围位工具（F2.2 / 2.0 扩展位 8–512）。
 *
 * <p>旧 3 位：1 评估与训练数据 / 2 影像与眼动数据 / 4 向转介机构共享；
 * 2.0 新增：8 筛查视频 / 16 辅助检查数据 / 32 数字疗法与AI对话 / 64 家庭任务与打卡 /
 * 128 课堂观察与融合教育 / 256 跨机构共享升级 / 512 远程督导。与字典 focus_consent_scope 对齐。</p>
 *
 * @author aiep-focus
 */
public final class ConsentScopes {

    private ConsentScopes() {
    }

    /** 按位从低到高排序的同意范围位 */
    public static final int[] BIT_ORDER = {
        FocusConstants.CONSENT_SCOPE_ASSESS_TRAIN,
        FocusConstants.CONSENT_SCOPE_EYE,
        FocusConstants.CONSENT_SCOPE_SHARE,
        FocusConstants.CONSENT_SCOPE_SCREEN_VIDEO,
        FocusConstants.CONSENT_SCOPE_ASSIST_EXAM,
        FocusConstants.CONSENT_SCOPE_DTX_AI,
        FocusConstants.CONSENT_SCOPE_HOME_TASK,
        FocusConstants.CONSENT_SCOPE_CLASSROOM,
        FocusConstants.CONSENT_SCOPE_SHARE_UPGRADE,
        FocusConstants.CONSENT_SCOPE_SUPERVISION
    };

    public static final Map<Integer, String> LABELS;

    static {
        Map<Integer, String> labels = new LinkedHashMap<>();
        labels.put(FocusConstants.CONSENT_SCOPE_ASSESS_TRAIN, "评估与训练数据");
        labels.put(FocusConstants.CONSENT_SCOPE_EYE, "影像与眼动数据");
        labels.put(FocusConstants.CONSENT_SCOPE_SHARE, "向转介机构共享");
        labels.put(FocusConstants.CONSENT_SCOPE_SCREEN_VIDEO, "筛查视频");
        labels.put(FocusConstants.CONSENT_SCOPE_ASSIST_EXAM, "辅助检查数据");
        labels.put(FocusConstants.CONSENT_SCOPE_DTX_AI, "数字疗法与AI对话");
        labels.put(FocusConstants.CONSENT_SCOPE_HOME_TASK, "家庭任务与打卡");
        labels.put(FocusConstants.CONSENT_SCOPE_CLASSROOM, "课堂观察与融合教育");
        labels.put(FocusConstants.CONSENT_SCOPE_SHARE_UPGRADE, "跨机构共享升级");
        labels.put(FocusConstants.CONSENT_SCOPE_SUPERVISION, "远程督导");
        LABELS = java.util.Collections.unmodifiableMap(labels);
    }

    /** 范围位掩码是否合法：非空、>0 且不包含未定义位 */
    public static boolean isValidMask(Integer scope) {
        return scope != null && scope > 0 && (scope & ~FocusConstants.CONSENT_SCOPE_ALL) == 0;
    }

    /** 是否为允许单项撤回的单个范围位 */
    public static boolean isValidSingleBit(Integer bit) {
        return bit != null && LABELS.containsKey(bit);
    }

    public static String label(Integer bit) {
        return bit == null ? null : LABELS.get(bit);
    }

    /** 拆分掩码为位列表（从低到高） */
    public static List<Integer> bits(Integer scope) {
        List<Integer> result = new ArrayList<>();
        if (scope == null) {
            return result;
        }
        for (int bit : BIT_ORDER) {
            if ((scope & bit) == bit) {
                result.add(bit);
            }
        }
        return result;
    }

    /** 拆分掩码为中文标签列表（与 bits 顺序一致） */
    public static List<String> labels(Integer scope) {
        List<String> result = new ArrayList<>();
        for (Integer bit : bits(scope)) {
            String label = LABELS.get(bit);
            if (label != null) {
                result.add(label);
            }
        }
        return result;
    }

    /** 合法范围说明文案，用于 400 校验提示 */
    public static String describeAll() {
        StringBuilder sb = new StringBuilder();
        for (int bit : BIT_ORDER) {
            if (sb.length() > 0) {
                sb.append(" / ");
            }
            sb.append(bit).append(' ').append(LABELS.get(bit));
        }
        return sb.toString();
    }
}