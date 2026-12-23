package org.dromara.focus.domain.service;

import cn.hutool.core.util.StrUtil;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.focus.constant.FocusErrorCode;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** 筛查视频预检校验（F14.3 / T35）：时长 / 光线 / 人脸 / 遮挡 / 清晰度，不存人脸特征。 */
@Component
public class ScreenVideoValidator {

    public static final int MIN_DURATION = 120;
    public static final int MAX_DURATION = 240;

    /** 校验通过返回规范化指标；不通过抛 40911 并带具体原因 */
    public Map<String, Object> validate(Integer durationSec, Integer lightingScore, Boolean faceDetected,
                                        Boolean occluded, Integer blurScore) {
        List<String> fails = new ArrayList<>();
        if (durationSec == null || durationSec < MIN_DURATION || durationSec > MAX_DURATION) {
            fails.add("视频时长需在 2–4 分钟之间（建议约 3 分钟）");
        }
        if (lightingScore == null || lightingScore < 50) {
            fails.add("光线不足，请面向明亮处拍摄");
        }
        if (!Boolean.TRUE.equals(faceDetected)) {
            fails.add("未检测到儿童人脸，请正面拍摄并保持画面稳定");
        }
        if (Boolean.TRUE.equals(occluded)) {
            fails.add("画面存在遮挡，请移开遮挡物");
        }
        if (blurScore == null || blurScore < 50) {
            fails.add("画面不够清晰，请清洁镜头并保持稳定");
        }
        if (!fails.isEmpty()) {
            throw new ServiceException(FocusErrorCode.SCREEN_PRECHECK_FAIL.getMessage().replace("{}", String.join("；", fails)),
                FocusErrorCode.SCREEN_PRECHECK_FAIL.getCode());
        }
        return Map.of(
            "durationSec", durationSec,
            "lightingScore", lightingScore,
            "faceDetected", true,
            "occluded", false,
            "blurScore", blurScore,
            "faceFeatureStored", false,
            "note", "仅保存预检结果与指标，不保存人脸识别特征"
        );
    }
}
