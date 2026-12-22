package org.dromara.focus.service;

import org.dromara.focus.domain.bo.FocusFamilyBindCodeBo;
import org.dromara.focus.domain.bo.FocusParentActionBo;
import org.dromara.focus.domain.bo.FocusParentBindBo;
import org.dromara.focus.domain.bo.FocusParentLoginBo;
import org.dromara.focus.domain.bo.FocusParentNotifyPrefBo;
import org.dromara.focus.domain.bo.FocusParentProfileBo;
import org.dromara.focus.domain.bo.FocusParentSendCodeBo;
import org.dromara.focus.domain.vo.FocusParentChildVo;
import org.dromara.focus.domain.vo.FocusParentGrantVo;
import org.dromara.focus.domain.vo.FocusParentLoginVo;
import org.dromara.focus.domain.vo.FocusParentMessageVo;
import org.dromara.focus.domain.vo.FocusParentProfileVo;

import java.util.List;
import java.util.Map;

/**
 * 家长端 H5 应用服务（F17.1 / F17.8 / F19.9 / T31，独立 /api/parent）。
 *
 * @author aiep-focus
 */
public interface IFocusParentAppService {

    /** 发送短信验证码（60 秒频控、5 分钟有效、可选图形验证） */
    Map<String, Object> sendCode(FocusParentSendCodeBo bo);

    /** 手机号 + 验证码登录；首次登录自动建账号并返回隐私政策确认标记 */
    FocusParentLoginVo login(FocusParentLoginBo bo);

    /** 退出当前设备 token */
    void logout(String authorization);

    FocusParentProfileVo me(Long guardianId);

    FocusParentProfileVo updateProfile(Long guardianId, FocusParentProfileBo bo);

    /** 同意隐私政策与个人信息收集清单 */
    FocusParentProfileVo agreePrivacy(Long guardianId);

    FocusParentProfileVo updateNotifyPref(Long guardianId, FocusParentNotifyPrefBo bo);

    /** 申请注销（主监护人 + 二次确认）：解绑全部绑定、停止推送、账号置为已注销 */
    void closeAccount(Long guardianId, String authorization, FocusParentActionBo bo);

    /** 已绑定儿童列表（仅本人绑定） */
    List<FocusParentChildVo> children(Long guardianId);

    /** 绑定儿童（邀请码 / 二维码 / 治疗师派发码，一次性） */
    FocusParentChildVo bind(Long guardianId, FocusParentBindBo bo);

    /** 解绑儿童（二次确认 + 留痕 + 事件 E38） */
    void unbind(Long guardianId, Long bindingId, FocusParentActionBo bo);

    /** 设为主监护人（原主监护人降级） */
    FocusParentChildVo setPrimary(Long guardianId, Long bindingId);

    /** 儿童同意记录与模板版本（只读，绑定校验） */
    List<Map<String, Object>> consents(Long guardianId, Long childId);

    /** 家长授权中心：本人绑定儿童的共享授权列表 */
    List<FocusParentGrantVo> grants(Long guardianId);

    /** 撤回授权（主监护人 + 二次确认，立即生效） */
    FocusParentGrantVo revokeGrant(Long guardianId, Long grantId, FocusParentActionBo bo);

    /** 续期授权（主监护人再次确认，总跨度 ≤ 30 天） */
    FocusParentGrantVo renewGrant(Long guardianId, Long grantId, FocusParentActionBo bo);

    /** 站内消息 / 待办（绑定、授权、访问留痕派生） */
    List<FocusParentMessageVo> messages(Long guardianId, Boolean unreadOnly);

    /** 标记消息已读 */
    Map<String, Object> readMessage(Long guardianId, String messageId);

    /** 管理端生成一次性家长绑定码（治疗师 / 医师派发） */
    Map<String, Object> createBindCode(FocusFamilyBindCodeBo bo);
}