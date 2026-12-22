package org.dromara.focus.service;

import cn.hutool.json.JSONObject;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.redis.utils.RedisUtils;
import org.dromara.focus.domain.bo.FocusParentActionBo;
import org.dromara.focus.domain.bo.FocusParentBindBo;
import org.dromara.focus.domain.bo.FocusParentLoginBo;
import org.dromara.focus.domain.bo.FocusParentNotifyPrefBo;
import org.dromara.focus.domain.bo.FocusParentProfileBo;
import org.dromara.focus.domain.bo.FocusParentSendCodeBo;
import org.dromara.focus.domain.service.GlobalIndexMatchService;
import org.dromara.focus.domain.vo.FocusParentChildVo;
import org.dromara.focus.domain.vo.FocusParentGrantVo;
import org.dromara.focus.domain.vo.FocusParentLoginVo;
import org.dromara.focus.domain.vo.FocusParentMessageVo;
import org.dromara.focus.domain.vo.FocusParentProfileVo;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.Duration;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * T31 家长端：验证码登录、隐私确认、绑定 / 解绑 / 主监护人、授权中心撤回续期、消息与同意只读。
 */
@Tag("dev")
@SpringBootTest(properties = {
    "snail-job.enabled=false",
    "captcha.enable=false",
    "focus.parent.sms.expose-code=true"
})
@DisplayName("家长端账号绑定与授权中心")
class ParentAppServiceTest {

    private static final String T = "990040";
    private static final String PEER = "990041";
    private static final long CHILD_A = 9900400001L;
    private static final long CHILD_B = 9900400002L;
    private static final long GRANT = 9900400201L;
    private static final long EVAL_REF = 9900400202L;
    private static final long ACCESS_LOG = 9900400203L;
    private static final long CONSENT = 9900400204L;
    private static final String PHONE1 = "13900004001";
    private static final String PHONE2 = "13900004002";
    private static final String PHONE3 = "13900004003";
    private static final String CODE_PREFIX = "focus:parent:bind:";
    private static final String SMS_PREFIX = "focus:parent:sms:";

    @Autowired
    private IFocusParentAppService parentAppService;
    @Autowired
    private GlobalIndexMatchService matchService;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    @AfterEach
    void cleanup() {
        jdbcTemplate.update("delete from focus_audit_log where tenant_id in (?, '000000') and module = 'parent'", T);
        jdbcTemplate.update("delete from focus_data_access_log where grant_id = ?", GRANT);
        jdbcTemplate.update("delete from focus_eval_reference where id = ?", EVAL_REF);
        jdbcTemplate.update("delete from focus_data_share_grant where id = ?", GRANT);
        jdbcTemplate.update("delete from focus_consent_record where id = ?", CONSENT);
        jdbcTemplate.update("delete from focus_family_binding where child_id in (?, ?)", CHILD_A, CHILD_B);
        jdbcTemplate.update("delete from focus_family_guardian where phone_hash in (?, ?, ?)",
            matchService.phoneHash(PHONE1), matchService.phoneHash(PHONE2), matchService.phoneHash(PHONE3));
        jdbcTemplate.update("delete from focus_child where id in (?, ?)", CHILD_A, CHILD_B);
        for (String phone : List.of(PHONE1, PHONE2, PHONE3)) {
            RedisUtils.deleteObject(SMS_PREFIX + "limit:" + phone);
            RedisUtils.deleteObject(SMS_PREFIX + "code:" + phone);
        }
        for (String code : List.of("TESTAA01", "TESTBB02", "TESTCC03", "TESTEXP1")) {
            RedisUtils.deleteObject(CODE_PREFIX + code);
        }
    }

    private void seedChild(long id, String no, String name) {
        jdbcTemplate.update("insert into focus_child (id, tenant_id, child_no, name, gender, birth_date, status, consent_status, rescue_eligible, source, del_flag, create_time) "
            + "values (?, ?, ?, ?, '1', '2018-06-01', '1', '1', '0', '1', '0', now())", id, T, no, name);
    }

    private void seedCode(String code, long childId, String source, long expireAt) {
        JSONObject obj = new JSONObject();
        obj.set("tenantId", T);
        obj.set("childId", childId);
        obj.set("bindSource", source);
        obj.set("expireAt", expireAt);
        RedisUtils.setCacheObject(CODE_PREFIX + code, obj.toString(), Duration.ofDays(7));
    }

    private FocusParentLoginVo login(String phone) {
        FocusParentSendCodeBo send = new FocusParentSendCodeBo();
        send.setPhone(phone);
        Map<String, Object> sent = parentAppService.sendCode(send);
        String devCode = (String) sent.get("devCode");
        assertNotNull(devCode);
        FocusParentLoginBo bo = new FocusParentLoginBo();
        bo.setPhone(phone);
        bo.setCode(devCode);
        return parentAppService.login(bo);
    }

    private FocusParentChildVo bind(Long guardianId, String code) {
        FocusParentBindBo bo = new FocusParentBindBo();
        bo.setCode(code);
        return parentAppService.bind(guardianId, bo);
    }

    @Test
    void authPrivacyBindUnbindAndPrimaryFlow() {
        seedChild(CHILD_A, "C-T31-A", "专注测试儿童");
        seedChild(CHILD_B, "C-T31-B", "同桌测试儿童");

        FocusParentSendCodeBo send = new FocusParentSendCodeBo();
        send.setPhone(PHONE1);
        Map<String, Object> sent = parentAppService.sendCode(send);
        String devCode = (String) sent.get("devCode");
        assertEquals(300, sent.get("expireSeconds"));
        assertEquals(60, sent.get("resendAfter"));

        // 60 秒内重复发送频控
        ServiceException freq = assertThrows(ServiceException.class, () -> parentAppService.sendCode(send));
        assertEquals(429, freq.getCode());

        FocusParentLoginBo wrong = new FocusParentLoginBo();
        wrong.setPhone(PHONE1);
        wrong.setCode("000000".equals(devCode) ? "111111" : "000000");
        assertThrows(ServiceException.class, () -> parentAppService.login(wrong));

        FocusParentLoginBo loginBo = new FocusParentLoginBo();
        loginBo.setPhone(PHONE1);
        loginBo.setCode(devCode);
        FocusParentLoginVo login = parentAppService.login(loginBo);
        assertNotNull(login.getToken());
        assertTrue(login.getToken().startsWith("pt_"));
        assertTrue(login.getFirstLogin());
        assertFalse(login.getPrivacyAgreed());
        assertEquals("139****4001", login.getPhoneMask());
        assertEquals(0, login.getChildrenCount());
        Long g1 = login.getGuardianId();

        FocusParentProfileVo agreed = parentAppService.agreePrivacy(g1);
        assertTrue(agreed.getPrivacyAgreed());
        assertTrue(agreed.getPrimaryGuardian() == false);
        FocusParentProfileBo profileBo = new FocusParentProfileBo();
        profileBo.setName("张爸爸");
        profileBo.setRelation("1");
        FocusParentProfileVo updated = parentAppService.updateProfile(g1, profileBo);
        assertEquals("张爸爸", updated.getName());
        assertEquals("父亲", updated.getRelationLabel());
        FocusParentNotifyPrefBo pref = new FocusParentNotifyPrefBo();
        pref.setFrequency("weekly");
        pref.setQuietStart("22:00");
        pref.setQuietEnd("07:30");
        pref.setEnabled(false);
        FocusParentProfileVo prefVo = parentAppService.updateNotifyPref(g1, pref);
        assertEquals("weekly", prefVo.getNotifyPref().get("frequency"));
        assertEquals(Boolean.FALSE, prefVo.getNotifyPref().get("enabled"));

        // 过期 / 无效码
        seedCode("TESTEXP1", CHILD_A, "1", System.currentTimeMillis() - 1000);
        assertThrows(ServiceException.class, () -> bind(g1, "TESTEXP1"));
        assertThrows(ServiceException.class, () -> bind(g1, "NOTEXIST"));
        assertThrows(ServiceException.class, () -> bind(g1, "TESTEXP1"));

        seedCode("TESTAA01", CHILD_A, "1", System.currentTimeMillis() + 3600_000L);
        FocusParentChildVo b1 = bind(g1, "TESTAA01");
        assertEquals("C-T31-A", b1.getChildNo());
        assertEquals("专**", b1.getNameMask());
        assertTrue(b1.getIsPrimary());
        assertEquals("主监护人", b1.getIsPrimaryLabel());
        assertEquals(1, parentAppService.children(g1).size());
        // 一次性：已使用码不可再用
        ServiceException used = assertThrows(ServiceException.class, () -> bind(g1, "TESTAA01"));
        assertEquals(400, used.getCode());

        // 第二名监护人绑定
        FocusParentLoginVo login2 = login(PHONE2);
        Long g2 = login2.getGuardianId();
        seedCode("TESTBB02", CHILD_A, "3", System.currentTimeMillis() + 3600_000L);
        FocusParentChildVo b2 = bind(g2, "TESTBB02");
        assertFalse(b2.getIsPrimary());
        assertEquals("治疗师派发", b2.getBindSourceLabel());
        assertEquals(1, parentAppService.children(g2).size());
        // 同一儿童可绑定多名监护人，主监护人唯一
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
            "select guardian_id, is_primary from focus_family_binding where child_id = ? and status = '1' order by bind_at", CHILD_A);
        assertEquals(2, rows.size());
        assertEquals(1, rows.stream().filter(r -> "1".equals(r.get("is_primary"))).count());

        // 设为主监护人：原主监护人降级
        FocusParentChildVo promoted = parentAppService.setPrimary(g2, b2.getBindingId());
        assertTrue(promoted.getIsPrimary());
        FocusParentChildVo g1View = parentAppService.children(g1).get(0);
        assertFalse(g1View.getIsPrimary());

        // 解绑二次确认 + 主监护人顺位
        FocusParentActionBo noConfirm = new FocusParentActionBo();
        noConfirm.setConfirm(false);
        assertThrows(ServiceException.class, () -> parentAppService.unbind(g2, b2.getBindingId(), noConfirm));
        FocusParentActionBo confirm = new FocusParentActionBo();
        confirm.setConfirm(true);
        confirm.setReason("由另一监护人管理");
        parentAppService.unbind(g2, b2.getBindingId(), confirm);
        assertEquals(0, parentAppService.children(g2).size());
        assertTrue(parentAppService.children(g1).get(0).getIsPrimary());
        Long childPrimary = jdbcTemplate.queryForObject("select primary_guardian_id from focus_child where id = ?", Long.class, CHILD_A);
        assertEquals(g1, childPrimary);
        Integer audit = jdbcTemplate.queryForObject(
            "select count(*) from focus_audit_log where tenant_id = ? and module = 'parent' and action in ('bind','unbind','set_primary')",
            Integer.class, T);
        assertTrue(audit != null && audit >= 4);
    }

    @Test
    void grantCenterRenewRevokeAndCloseAccountRules() {
        seedChild(CHILD_A, "C-T31-A", "授权测试儿童");
        FocusParentLoginVo login1 = login(PHONE1);
        Long g1 = login1.getGuardianId();
        seedCode("TESTAA01", CHILD_A, "1", System.currentTimeMillis() + 3600_000L);
        FocusParentChildVo b1 = bind(g1, "TESTAA01");

        FocusParentLoginVo login2 = login(PHONE2);
        Long g2 = login2.getGuardianId();
        seedCode("TESTBB02", CHILD_A, "1", System.currentTimeMillis() + 3600_000L);
        FocusParentChildVo b2 = bind(g2, "TESTBB02");

        jdbcTemplate.update("insert into focus_data_share_grant (id, tenant_id, grant_no, child_id, global_id, from_tenant_id, to_tenant_id, scopes_json, share_days, start_time, expire_at, purpose, status, parent_guardian_id, receiver_confirmed_at, receiver_confirmed_by, renew_count, del_flag, create_time) "
                + "values (?, '000000', 'SG-T31-1', ?, 0, ?, ?, '[\"1\",\"2\",\"3\"]', 10, date_sub(now(), interval 2 day), date_add(now(), interval 8 day), '机构协同评估', '1', ?, now(), 1, 0, '0', now())",
            GRANT, CHILD_A, T, PEER, g1);
        jdbcTemplate.update("insert into focus_eval_reference (id, tenant_id, ref_no, grant_id, source_tenant_id, to_tenant_id, source_assessment_id, source_assessment_no, referenced_at, purpose, status, del_flag, create_time) "
                + "values (?, '000000', 'ER-T31-1', ?, ?, ?, 1, 'AS-T31-1', now(), '机构协同评估', '1', '0', now())",
            EVAL_REF, GRANT, T, PEER);
        jdbcTemplate.update("insert into focus_data_access_log (id, tenant_id, grant_id, child_id, to_tenant_id, user_id, scope_key, access_time, access_desc, del_flag, create_time) "
                + "values (?, '000000', ?, ?, ?, null, 'timeline', now(), '查看儿童 360 时间轴', '0', now())",
            ACCESS_LOG, GRANT, CHILD_A, PEER);

        List<FocusParentGrantVo> grants = parentAppService.grants(g1);
        assertEquals(1, grants.size());
        FocusParentGrantVo grant = grants.get(0);
        assertEquals("SG-T31-1", grant.getGrantNo());
        assertTrue(grant.getScopeLabels().contains("报告摘要"));
        assertTrue(grant.getScopeLabels().contains("评估数据"));
        assertEquals(1, grant.getAccessCount());
        assertTrue(grant.getCanOperate());
        assertEquals(1, grant.getRecentAccesses().size());
        assertFalse(String.valueOf(grant.getRecentAccesses().get(0).get("operatorMask")).contains("xingyu"));

        // 续期：超过总跨度 30 天拒绝；合法续期成功
        FocusParentActionBo over = new FocusParentActionBo();
        over.setConfirm(true);
        over.setAdditionalDays(25);
        ServiceException span = assertThrows(ServiceException.class, () -> parentAppService.renewGrant(g1, GRANT, over));
        assertTrue(span.getMessage().contains("30"));
        FocusParentActionBo renew = new FocusParentActionBo();
        renew.setConfirm(true);
        renew.setAdditionalDays(10);
        FocusParentGrantVo renewed = parentAppService.renewGrant(g1, GRANT, renew);
        assertEquals(1, renewed.getRenewCount());
        assertNotNull(renewed.getLastRenewAt());

        // 非主监护人不可撤回 / 续期 / 注销，但可查看授权列表
        List<FocusParentGrantVo> g2Grants = parentAppService.grants(g2);
        assertEquals(1, g2Grants.size());
        assertFalse(g2Grants.get(0).getCanOperate());
        FocusParentActionBo action = new FocusParentActionBo();
        action.setConfirm(true);
        action.setReason("非主监护人尝试");
        ServiceException denied = assertThrows(ServiceException.class, () -> parentAppService.revokeGrant(g2, GRANT, action));
        assertEquals(40306, denied.getCode());
        ServiceException closeDenied = assertThrows(ServiceException.class, () -> parentAppService.closeAccount(g2, null, action));
        assertEquals(40306, closeDenied.getCode());

        // 主监护人撤回：立即生效 + 评估引用失效 + 留痕
        FocusParentActionBo noConfirm = new FocusParentActionBo();
        noConfirm.setConfirm(false);
        assertThrows(ServiceException.class, () -> parentAppService.revokeGrant(g1, GRANT, noConfirm));
        FocusParentGrantVo revoked = parentAppService.revokeGrant(g1, GRANT, action);
        assertEquals("2", revoked.getStatus());
        assertEquals("已撤销", revoked.getStatusLabel());
        String evalStatus = jdbcTemplate.queryForObject("select status from focus_eval_reference where id = ?", String.class, EVAL_REF);
        assertEquals("2", evalStatus);

        // 消息：含授权访问 / 撤回记录，标记已读
        List<FocusParentMessageVo> msgs = parentAppService.messages(g1, null);
        assertFalse(msgs.isEmpty());
        assertTrue(msgs.stream().anyMatch(m -> "access".equals(m.getType())));
        Map<String, Object> read = parentAppService.readMessage(g1, msgs.get(0).getId());
        assertEquals(Boolean.TRUE, read.get("read"));

        // 主监护人注销：解绑全部、停止推送、账号禁登
        FocusParentActionBo close = new FocusParentActionBo();
        close.setConfirm(true);
        close.setReason("不再使用");
        parentAppService.closeAccount(g1, "Bearer dummy", close);
        assertEquals(1, parentAppService.children(g2).size(), "原主监护人注销后其余监护人绑定保持有效并顺位为主监护人");
        assertTrue(parentAppService.children(g2).get(0).getIsPrimary());
        Integer active = jdbcTemplate.queryForObject(
            "select count(*) from focus_family_binding where guardian_id = ? and status = '1'", Integer.class, g1);
        assertEquals(0, active);
        ServiceException closedLogin;
        RedisUtils.deleteObject(SMS_PREFIX + "limit:" + PHONE1);
        FocusParentSendCodeBo send = new FocusParentSendCodeBo();
        send.setPhone(PHONE1);
        Map<String, Object> sent = parentAppService.sendCode(send);
        FocusParentLoginBo loginBo = new FocusParentLoginBo();
        loginBo.setPhone(PHONE1);
        loginBo.setCode((String) sent.get("devCode"));
        closedLogin = assertThrows(ServiceException.class, () -> parentAppService.login(loginBo));
        assertEquals(40305, closedLogin.getCode());
    }

    @Test
    void consentsReadOnlyAndForeignChildDenied() {
        seedChild(CHILD_A, "C-T31-A", "知情测试儿童");
        seedChild(CHILD_B, "C-T31-B", "未绑定测试儿童");
        FocusParentLoginVo login = login(PHONE3);
        Long g = login.getGuardianId();
        seedCode("TESTCC03", CHILD_A, "2", System.currentTimeMillis() + 3600_000L);
        FocusParentChildVo b = bind(g, "TESTCC03");
        assertEquals("二维码", b.getBindSourceLabel());

        jdbcTemplate.update("insert into focus_consent_record (id, tenant_id, consent_no, child_id, consent_type, scope, version_no, signer_name, signer_relation, sign_type, sign_time, expire_date, status, del_flag, create_time) "
                + "values (?, ?, 'CT-T31-1', ?, '1', 72, 'v2.0', '张爸爸', '父亲', '1', now(), date_add(curdate(), interval 1 year), '1', '0', now())",
            CONSENT, T, CHILD_A);
        List<Map<String, Object>> consents = parentAppService.consents(g, CHILD_A);
        assertEquals(1, consents.size());
        assertEquals("有效", consents.get(0).get("statusLabel"));
        List<?> labels = (List<?>) consents.get(0).get("scopeLabels");
        assertTrue(labels.contains("筛查视频"));
        assertTrue(labels.contains("家庭任务与打卡"));

        ServiceException denied = assertThrows(ServiceException.class, () -> parentAppService.consents(g, CHILD_B));
        assertEquals(40303, denied.getCode());
        FocusParentActionBo action = new FocusParentActionBo();
        action.setConfirm(true);
        assertThrows(ServiceException.class, () -> parentAppService.unbind(g, 999L, action));
        assertNotNull(parentAppService.me(g).getPrivacyPolicyVersion());
    }
}