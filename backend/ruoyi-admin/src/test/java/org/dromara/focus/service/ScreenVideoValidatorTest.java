package org.dromara.focus.service;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.focus.constant.FocusErrorCode;
import org.dromara.focus.domain.service.ScreenVideoValidator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** T35 筛查视频预检规则：时长/光线/人脸/遮挡/清晰度与不存人脸特征。 */
@Tag("dev")
@DisplayName("筛查视频预检校验")
class ScreenVideoValidatorTest {

    private final ScreenVideoValidator validator = new ScreenVideoValidator();

    @Test
    @DisplayName("合规 180 秒视频通过并声明不保存人脸特征")
    void pass() {
        Map<String, Object> out = validator.validate(180, 85, true, false, 82);
        assertEquals(180, out.get("durationSec"));
        assertEquals(true, out.get("faceDetected"));
        assertEquals(false, out.get("occluded"));
        assertFalse((Boolean) out.get("faceFeatureStored"));
        assertTrue(String.valueOf(out.get("note")).contains("不保存人脸"));
    }

    @Test
    @DisplayName("边界 120 秒与 240 秒均通过")
    void boundaries() {
        assertEquals(120, validator.validate(120, 50, true, false, 50).get("durationSec"));
        assertEquals(240, validator.validate(240, 50, true, false, 50).get("durationSec"));
    }

    @Test
    @DisplayName("预检失败汇总五项原因并返回 40911")
    void allFail() {
        ServiceException ex = assertThrows(ServiceException.class,
            () -> validator.validate(60, 20, false, true, 10));
        assertEquals(FocusErrorCode.SCREEN_PRECHECK_FAIL.getCode(), ex.getCode());
        String msg = ex.getMessage();
        assertTrue(msg.contains("时长"));
        assertTrue(msg.contains("光线"));
        assertTrue(msg.contains("人脸"));
        assertTrue(msg.contains("遮挡"));
        assertTrue(msg.contains("清晰"));
    }

    @Test
    @DisplayName("空指标触发全部预检失败")
    void nullMetrics() {
        ServiceException ex = assertThrows(ServiceException.class,
            () -> validator.validate(null, null, null, null, null));
        assertEquals(40911, ex.getCode());
        assertTrue(ex.getMessage().contains("不保存") == false);
    }

    @Test
    @DisplayName("单项越界分别触发对应提示")
    void singleViolations() {
        assertTrue(assertThrows(ServiceException.class, () -> validator.validate(241, 80, true, false, 80)).getMessage().contains("时长"));
        assertTrue(assertThrows(ServiceException.class, () -> validator.validate(180, 49, true, false, 80)).getMessage().contains("光线"));
        assertTrue(assertThrows(ServiceException.class, () -> validator.validate(180, 80, false, false, 80)).getMessage().contains("人脸"));
        assertTrue(assertThrows(ServiceException.class, () -> validator.validate(180, 80, true, true, 80)).getMessage().contains("遮挡"));
        assertTrue(assertThrows(ServiceException.class, () -> validator.validate(180, 80, true, false, 49)).getMessage().contains("清晰"));
    }
}
