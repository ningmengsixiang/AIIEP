package org.dromara.focus.service;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.redis.utils.RedisUtils;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.focus.domain.bo.FocusFamilyObservationBo;
import org.dromara.focus.domain.bo.FocusFamilyObservationReviewBo;
import org.dromara.focus.domain.bo.FocusGuidanceContentBo;
import org.dromara.focus.domain.bo.FocusObservationBo;
import org.dromara.focus.domain.bo.FocusParentLoginBo;
import org.dromara.focus.domain.bo.FocusParentSendCodeBo;
import org.dromara.focus.domain.service.GlobalIndexMatchService;
import org.dromara.focus.domain.vo.FocusFamilyObservationVo;
import org.dromara.focus.domain.vo.FocusGuidanceContentVo;
import org.dromara.focus.domain.vo.FocusObservationVo;
import org.dromara.focus.domain.vo.FocusParentGuidanceVo;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockStatic;

/**
 * T33 居家干预指导库（审核上架 / 下架、家长仅已上架、标签筛选）与家庭观察（提交、只读镜像、复核 / 退回、同意校验）。
 */
@Tag("dev")
@SpringBootTest(properties = {
    "snail-job.enabled=false",
    "captcha.enable=false",
    "focus.parent.sms.expose-code=true"
})
@DisplayName("居家指导库与家庭观察")
class FamilySupportServiceTest {

    private static final String T = "990051";
    private static final long CHILD_A = 9900510001L;
    private static final long CHILD_B = 9900510002L;
    private static final long CONSENT_A = 9900510101L;
    private static final long CONSENT_B = 9900510102L;
    private static final long AUTHOR = 1001L;
    private static final long REVIEWER = 1002L;
    private static final long OBS_REVIEWER = 2001L;
    private static final String PHONE = "13900005101";
    private static final String SMS_PREFIX = "focus:parent:sms:";

    @Autowired
    private IFocusFamilySupportService supportService;
    @Autowired
    private IFocusParentAppService parentAppService;
    @Autowired
    private IFocusObservationService observationService;
    @Autowired
    private GlobalIndexMatchService matchService;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    private long guardianId;

    @BeforeEach
    @AfterEach
    void cleanup() {
        jdbcTemplate.update("delete from focus_audit_log where tenant_id in (?, '000000') and (action like 'family_obs%' or action like 'guidance%' or action = 'view_guidance')", T);
        jdbcTemplate.update("delete from focus_observation where tenant_id = ?", T);
        jdbcTemplate.update("delete from focus_family_observation where tenant_id = ?", T);
        jdbcTemplate.update("delete from focus_guidance_content where tenant_id = ?", T);
        jdbcTemplate.update("delete from focus_consent_record where id in (?, ?)", CONSENT_A, CONSENT_B);
        jdbcTemplate.update("delete from focus_family_binding where child_id in (?, ?)", CHILD_A, CHILD_B);
        jdbcTemplate.update("delete from focus_family_guardian where phone_hash = ?", matchService.phoneHash(PHONE));
        jdbcTemplate.update("delete from focus_child where id in (?, ?)", CHILD_A, CHILD_B);
        RedisUtils.deleteObject(SMS_PREFIX + "limit:" + PHONE);
        RedisUtils.deleteObject(SMS_PREFIX + "code:" + PHONE);
    }

    private void seedBaseData() {
        jdbcTemplate.update("insert into focus_child (id, tenant_id, child_no, name, gender, birth_date, status, consent_status, rescue_eligible, source, del_flag, create_time) "
            + "values (?, ?, 'C-99051-1', '家庭支持测试儿童甲', '1', '2018-06-01', '1', '1', '0', '1', '0', now())", CHILD_A, T);
        jdbcTemplate.update("insert into focus_child (id, tenant_id, child_no, name, gender, birth_date, status, consent_status, rescue_eligible, source, del_flag, create_time) "
            + "values (?, ?, 'C-99051-2', '家庭支持测试儿童乙', '1', '2018-06-01', '1', '1', '0', '1', '0', now())", CHILD_B, T);
        // 甲：scope 577 含家庭任务与打卡位 64；乙：scope 513 不含 64
        jdbcTemplate.update("insert into focus_consent_record (id, tenant_id, consent_no, child_id, consent_type, scope, version_no, signer_name, signer_relation, sign_type, sign_time, expire_date, status, del_flag, create_time) "
            + "values (?, ?, 'CS-99051-1', ?, '1', 577, 'v2.0-2026-12', '测试家长', '父亲', '1', now(), '2027-06-30', '1', '0', now())", CONSENT_A, T, CHILD_A);
        jdbcTemplate.update("insert into focus_consent_record (id, tenant_id, consent_no, child_id, consent_type, scope, version_no, signer_name, signer_relation, sign_type, sign_time, expire_date, status, del_flag, create_time) "
            + "values (?, ?, 'CS-99051-2', ?, '1', 513, 'v2.0-2026-12', '测试家长', '父亲', '1', now(), '2027-06-30', '1', '0', now())", CONSENT_B, T, CHILD_B);
        FocusParentSendCodeBo send = new FocusParentSendCodeBo();
        send.setPhone(PHONE);
        Map<String, Object> sent = parentAppService.sendCode(send);
        FocusParentLoginBo login = new FocusParentLoginBo();
        login.setPhone(PHONE);
        login.setCode((String) sent.get("devCode"));
        guardianId = parentAppService.login(login).getGuardianId();
        assertTrue(guardianId > 0);
        for (long childId : new long[]{CHILD_A, CHILD_B}) {
            jdbcTemplate.update("insert into focus_family_binding (id, tenant_id, guardian_id, child_id, bind_source, is_primary, status, bind_at, del_flag, create_time) "
                + "values (?, ?, ?, ?, '1', 1, '1', now(), '0', now())", 990051300000000L + childId % 1000, T, guardianId, childId);
        }
    }

    private <R> R as(long userId, boolean tenantAdmin, Supplier<R> action) {
        return TenantHelper.dynamic(T, () -> {
            try (MockedStatic<LoginHelper> mocked = mockStatic(LoginHelper.class)) {
                mocked.when(LoginHelper::getUserId).thenReturn(userId);
                mocked.when(LoginHelper::isSuperAdmin).thenReturn(false);
                mocked.when(LoginHelper::isTenantAdmin).thenReturn(tenantAdmin);
                mocked.when(LoginHelper::getLoginUser).thenReturn(null);
                return action.get();
            }
        });
    }

    private void runAs(long userId, boolean tenantAdmin, Runnable action) {
        as(userId, tenantAdmin, () -> {
            action.run();
            return null;
        });
    }

    private FocusGuidanceContentBo guidanceBo(String title) {
        FocusGuidanceContentBo bo = new FocusGuidanceContentBo();
        bo.setTitle(title);
        bo.setDimension("专注");
        bo.setAgeMin(3);
        bo.setAgeMax(6);
        bo.setSceneTags(List.of("家庭", "外出"));
        bo.setContentType("1");
        bo.setBody("每天 10 分钟亲子游戏：先让孩子等待 5 秒再轮流操作，完成后给予具体表扬。");
        bo.setIsAiGenerated("1");
        return bo;
    }

    private FocusFamilyObservationBo obsBo(long childId, String scene, List<String> tags, String desc) {
        FocusFamilyObservationBo bo = new FocusFamilyObservationBo();
        bo.setChildId(childId);
        bo.setScene(scene);
        bo.setBehaviorTags(tags);
        bo.setFreqOrDuration("T33 每天 1 次 / 10 分钟");
        bo.setContextDesc(desc);
        bo.setPhotoFileIds(List.of());
        return bo;
    }

    private static ServiceException expect(Runnable action) {
        return assertThrows(ServiceException.class, action::run);
    }

    @Test
    @DisplayName("指导库：草稿→提交→审核人非作者→上架→家长可见筛选→下架→编辑重审")
    void guidanceLifecycleAndParentVisibility() {
        seedBaseData();
        FocusGuidanceContentVo draft = as(AUTHOR, true, () -> supportService.guidanceCreate(guidanceBo("T33-专注力等待小游戏")));
        assertNotNull(draft.getId());
        assertTrue(draft.getContentNo().startsWith("GL-"));
        assertEquals("0", draft.getStatus());
        assertEquals("1", draft.getAiFlag());
        assertEquals("专注", draft.getDimensionLabel());
        assertEquals("3-6岁", draft.getAgeRange());
        assertTrue(draft.getCanEdit());
        assertTrue(draft.getCanSubmit());
        assertFalse(draft.getCanApprove());

        // 家长不可见草稿
        Map<String, Object> lib0 = supportService.parentLibrary(guardianId, null, null, null, "T33", null);
        assertEquals(0L, ((Number) lib0.get("total")).longValue());
        expect(() -> supportService.parentLibraryDetail(guardianId, draft.getId()));

        FocusGuidanceContentVo submitted = as(AUTHOR, true, () -> supportService.guidanceSubmit(draft.getId()));
        assertEquals("1", submitted.getStatus());
        assertFalse(submitted.getCanSubmit());
        assertFalse(submitted.getCanApprove(), "作者视角不可审核自己内容");

        // 作者不能审核自己的内容
        ServiceException sameAuthor = as(AUTHOR, true, () -> expect(() -> supportService.guidanceApprove(draft.getId())));
        assertEquals(40904, sameAuthor.getCode());
        assertTrue(sameAuthor.getMessage().contains("审核人不能是内容作者"));

        // 已上架前家长仍不可见
        assertEquals(0L, ((Number) supportService.parentLibrary(guardianId, null, null, null, "T33", null).get("total")).longValue());

        FocusGuidanceContentVo published = as(REVIEWER, true, () -> supportService.guidanceApprove(draft.getId()));
        assertEquals("2", published.getStatus());
        assertEquals(REVIEWER, published.getReviewerId());
        assertEquals("已上架", published.getStatusLabel());
        assertTrue(published.getCanOffline());
        assertFalse(published.getCanEdit());

        // 上架后不可编辑，重复审核 40904
        ServiceException editPublished = as(AUTHOR, true, () -> expect(() -> supportService.guidanceUpdate(draft.getId(), guidanceBo("改名"))));
        assertEquals(40904, editPublished.getCode());
        ServiceException again = as(REVIEWER, true, () -> expect(() -> supportService.guidanceApprove(draft.getId())));
        assertEquals(40904, again.getCode());

        // 家长端仅可见已上架，按维度 / 场景 / 关键词 / 年龄筛选
        Map<String, Object> lib1 = supportService.parentLibrary(guardianId, "专注", 5, "外出", "等待", null);
        assertEquals(1L, ((Number) lib1.get("total")).longValue());
        @SuppressWarnings("unchecked")
        List<FocusParentGuidanceVo> list = (List<FocusParentGuidanceVo>) lib1.get("list");
        assertEquals(1, list.size());
        assertEquals("T33-专注力等待小游戏", list.get(0).getTitle());
        assertFalse(JSONLike.hasInternalFields(lib1));
        assertEquals(0L, ((Number) supportService.parentLibrary(guardianId, "情绪", null, null, null, null).get("total")).longValue());
        assertEquals(0L, ((Number) supportService.parentLibrary(guardianId, null, 9, null, null, null).get("total")).longValue());
        assertEquals(0L, ((Number) supportService.parentLibrary(guardianId, null, null, "家庭", "不存在的词", null).get("total")).longValue());

        // 浏览计数递增
        FocusParentGuidanceVo d1 = supportService.parentLibraryDetail(guardianId, draft.getId());
        FocusParentGuidanceVo d2 = supportService.parentLibraryDetail(guardianId, draft.getId());
        assertNotNull(d1.getBody());
        assertEquals(d1.getViewCount() + 1, d2.getViewCount().intValue());
        assertEquals("1", d2.getAiFlag());

        // 下架需填写原因，下架后家长不可见
        ServiceException blankReason = as(AUTHOR, true, () -> expect(() -> supportService.guidanceOffline(draft.getId(), " ")));
        assertEquals(400, blankReason.getCode());
        FocusGuidanceContentVo offline = as(AUTHOR, true, () -> supportService.guidanceOffline(draft.getId(), "T33 内容更新，先下架"));
        assertEquals("3", offline.getStatus());
        assertTrue(offline.getCanEdit());
        assertEquals(0L, ((Number) supportService.parentLibrary(guardianId, null, null, null, "T33", null).get("total")).longValue());
        expect(() -> supportService.parentLibraryDetail(guardianId, draft.getId()));

        // 下架后可编辑→回到草稿→重审上架
        FocusGuidanceContentVo edited = as(AUTHOR, true, () -> supportService.guidanceUpdate(draft.getId(), guidanceBo("T33-专注力等待小游戏（修订）")));
        assertEquals("0", edited.getStatus());
        assertNull(edited.getReviewerId());
        as(AUTHOR, true, () -> supportService.guidanceSubmit(draft.getId()));
        FocusGuidanceContentVo republished = as(REVIEWER, true, () -> supportService.guidanceApprove(draft.getId()));
        assertEquals("2", republished.getStatus());
        assertEquals("T33-专注力等待小游戏（修订）", republished.getTitle());
    }

    private static final class JSONLike {
        static boolean hasInternalFields(Map<String, Object> map) {
            @SuppressWarnings("unchecked")
            List<FocusParentGuidanceVo> list = (List<FocusParentGuidanceVo>) map.get("list");
            if (list.isEmpty()) {
                return false;
            }
            try {
                String json = cn.hutool.json.JSONUtil.toJsonStr(list.get(0));
                return json.contains("author") || json.contains("reviewer") || json.contains("statusLabel");
            } catch (Exception e) {
                return false;
            }
        }
    }

    @Test
    @DisplayName("指导库入参校验：标题/维度/年龄/场景/内容类型视频/正文")
    void guidanceValidation() {
        seedBaseData();
        as(AUTHOR, true, () -> {
            FocusGuidanceContentBo b1 = guidanceBo(" ");
            assertEquals(400, expect(() -> supportService.guidanceCreate(b1)).getCode());

            FocusGuidanceContentBo b2 = guidanceBo("T33-非法维度");
            b2.setDimension("未知");
            assertEquals(400, expect(() -> supportService.guidanceCreate(b2)).getCode());

            FocusGuidanceContentBo b3 = guidanceBo("T33-非法年龄");
            b3.setAgeMin(8);
            b3.setAgeMax(4);
            assertEquals(400, expect(() -> supportService.guidanceCreate(b3)).getCode());

            FocusGuidanceContentBo b4 = guidanceBo("T33-非法场景");
            b4.setSceneTags(List.of("厨房"));
            assertEquals(400, expect(() -> supportService.guidanceCreate(b4)).getCode());

            FocusGuidanceContentBo b5 = guidanceBo("T33-空正文");
            b5.setBody(" ");
            assertEquals(400, expect(() -> supportService.guidanceCreate(b5)).getCode());

            FocusGuidanceContentBo b6 = guidanceBo("T33-短视频缺视频");
            b6.setContentType("2");
            assertEquals(400, expect(() -> supportService.guidanceCreate(b6)).getCode());

            return null;
        });
    }

    @Test
    @DisplayName("家庭观察：提交同事务镜像只读观察记录、复核通过/退回、重提保留旧记录")
    void familyObservationSubmitMirrorAndReview() {
        seedBaseData();
        FocusFamilyObservationVo created = supportService.parentSubmitObservation(guardianId,
            obsBo(CHILD_A, "1", List.of("1", "2"), "T33 第一次观察：拼图时能专注 8 分钟，中途提醒后继续完成"));
        assertNotNull(created.getId());
        assertEquals("1", created.getStatus());
        assertEquals("已提交", created.getStatusLabel());
        assertEquals("家庭", created.getSceneLabel());
        assertEquals(List.of("注意力", "情绪"), created.getBehaviorLabels());
        assertEquals("家**", created.getChildNameMask());
        assertNotNull(created.getMirrorObservationId());

        Long obsId = created.getMirrorObservationId();
        Map<String, Object> mirror = jdbcTemplate.queryForMap(
            "select id, child_id, scene, tags, content, data_source, mirror_from_type, mirror_from_id, remark from focus_observation where id = ?", obsId);
        assertEquals(CHILD_A, ((Number) mirror.get("child_id")).longValue());
        assertEquals("3", mirror.get("scene"));
        assertEquals("1,2", mirror.get("tags"));
        assertEquals("4", mirror.get("data_source"));
        assertEquals("4", mirror.get("mirror_from_type"));
        assertEquals(created.getId(), ((Number) mirror.get("mirror_from_id")).longValue());
        assertTrue(String.valueOf(mirror.get("content")).contains("T33 第一次观察"));
        assertTrue(String.valueOf(mirror.get("content")).contains("注意力"));

        // 镜像记录只读，不可经 ObservationRecord 更新或删除
        ServiceException editMirror = as(OBS_REVIEWER, true,
            () -> expect(() -> observationService.update(obsId, new FocusObservationBo())));
        assertEquals(40904, editMirror.getCode());
        ServiceException delMirror = as(OBS_REVIEWER, true,
            () -> expect(() -> observationService.remove(obsId, "T33 尝试删除")));
        assertEquals(40904, delMirror.getCode());

        // 管理端列表 / 详情 / 复核意见必填
        Map<String, Object> listData = as(OBS_REVIEWER, true, () -> {
            @SuppressWarnings("unchecked")
            var page = supportService.familyObsList(CHILD_A, "1", "1", "T33", null);
            return Map.of("total", page.getTotal(), "rows", page.getRows());
        });
        assertEquals(1L, ((Number) listData.get("total")).longValue());
        ServiceException blankComment = as(OBS_REVIEWER, true, () -> {
            FocusFamilyObservationReviewBo rb = new FocusFamilyObservationReviewBo();
            rb.setPass(true);
            rb.setComment(" ");
            return expect(() -> supportService.familyObsReview(created.getId(), rb));
        });
        assertEquals(400, blankComment.getCode());

        FocusFamilyObservationReviewBo passBo = new FocusFamilyObservationReviewBo();
        passBo.setPass(true);
        passBo.setComment("T33 观察很具体，可继续记录持续时间");
        FocusFamilyObservationVo reviewed = as(OBS_REVIEWER, true,
            () -> supportService.familyObsReview(created.getId(), passBo));
        assertEquals("2", reviewed.getStatus());
        assertEquals("已复核", reviewed.getStatusLabel());
        assertEquals(OBS_REVIEWER, reviewed.getReviewerId());
        assertEquals("T33 观察很具体，可继续记录持续时间", reviewed.getReviewComment());
        assertEquals(created.getContextDesc(), reviewed.getContextDesc());
        assertNotNull(reviewed.getMirrorObservationId());

        ServiceException reviewAgain = as(OBS_REVIEWER, true, () -> {
            FocusFamilyObservationReviewBo rb = new FocusFamilyObservationReviewBo();
            rb.setPass(false);
            rb.setComment("重复复核");
            return expect(() -> supportService.familyObsReview(created.getId(), rb));
        });
        assertEquals(40904, reviewAgain.getCode());

        // 第二条：退回；家长端看到已提交 / 已复核 / 已退回及意见，可重新提交新记录且旧记录保留
        FocusFamilyObservationVo second = supportService.parentSubmitObservation(guardianId,
            obsBo(CHILD_A, "2", List.of("3"), "T33 第二次观察：外出排队时能等待但需要口头提醒"));
        FocusFamilyObservationReviewBo rejectBo = new FocusFamilyObservationReviewBo();
        rejectBo.setPass(false);
        rejectBo.setComment("T33 请补充等待了多久");
        FocusFamilyObservationVo rejected = as(OBS_REVIEWER, true,
            () -> supportService.familyObsReview(second.getId(), rejectBo));
        assertEquals("3", rejected.getStatus());
        assertEquals("已退回", rejected.getStatusLabel());
        assertEquals("T33 请补充等待了多久", rejected.getReviewComment());

        FocusFamilyObservationVo third = supportService.parentSubmitObservation(guardianId,
            obsBo(CHILD_A, "2", List.of("3", "4"), "T33 第三次观察：外出排队等待约 6 分钟，提醒 1 次"));
        assertEquals("1", third.getStatus());
        List<FocusFamilyObservationVo> mine = supportService.parentObservations(guardianId, CHILD_A);
        assertEquals(3, mine.size());
        assertTrue(mine.stream().anyMatch(o -> "2".equals(o.getStatus()) && "T33 观察很具体，可继续记录持续时间".equals(o.getReviewComment())));
        assertTrue(mine.stream().anyMatch(o -> "3".equals(o.getStatus()) && "T33 请补充等待了多久".equals(o.getReviewComment())));
        // 镜像保留：共 3 条家庭镜像
        Integer mirrorCount = jdbcTemplate.queryForObject(
            "select count(*) from focus_observation where tenant_id = ? and mirror_from_type = '4'", Integer.class, T);
        assertEquals(3, mirrorCount);
        // 原始家庭观察 3 条均未被删除
        Integer rawCount = jdbcTemplate.queryForObject(
            "select count(*) from focus_family_observation where tenant_id = ? and del_flag = '0'", Integer.class, T);
        assertEquals(3, rawCount);
    }

    @Test
    @DisplayName("家庭观察：同意 scope 缺失 40302、未绑定儿童 40303、入参校验与家长列表范围")
    void familyObservationConsentScopeAndValidation() {
        seedBaseData();
        // 乙儿童同意 scope 513 不含 64，提交应拒绝 40302
        ServiceException noConsent = assertThrows(ServiceException.class,
            () -> supportService.parentSubmitObservation(guardianId,
                obsBo(CHILD_B, "1", List.of("1"), "T33 无同意测试")));
        assertEquals(40302, noConsent.getCode());
        Integer cnt = jdbcTemplate.queryForObject("select count(*) from focus_family_observation where tenant_id = ?", Integer.class, T);
        assertEquals(0, cnt);
        Integer mirrorCnt = jdbcTemplate.queryForObject("select count(*) from focus_observation where tenant_id = ?", Integer.class, T);
        assertEquals(0, mirrorCnt);

        // 入参校验
        assertEquals(400, assertThrows(ServiceException.class,
            () -> supportService.parentSubmitObservation(guardianId, obsBo(CHILD_A, "9", List.of("1"), "T33 非法场景"))).getCode());
        assertEquals(400, assertThrows(ServiceException.class,
            () -> supportService.parentSubmitObservation(guardianId, obsBo(CHILD_A, "1", List.of(), "T33 无标签"))).getCode());
        assertEquals(400, assertThrows(ServiceException.class,
            () -> supportService.parentSubmitObservation(guardianId, obsBo(CHILD_A, "1", List.of("9"), "T33 非法标签"))).getCode());
        FocusFamilyObservationBo blankFreq = obsBo(CHILD_A, "1", List.of("1"), "T33 空频次");
        blankFreq.setFreqOrDuration(" ");
        assertEquals(400, assertThrows(ServiceException.class,
            () -> supportService.parentSubmitObservation(guardianId, blankFreq)).getCode());
        FocusFamilyObservationBo blankDesc = obsBo(CHILD_A, "1", List.of("1"), " ");
        assertEquals(400, assertThrows(ServiceException.class,
            () -> supportService.parentSubmitObservation(guardianId, blankDesc)).getCode());
        FocusFamilyObservationBo tooManyPhotos = obsBo(CHILD_A, "1", List.of("1"), "T33 超6照片");
        tooManyPhotos.setPhotoFileIds(List.of("a.png", "b.png", "c.png", "d.png", "e.png", "f.png", "g.png"));
        assertEquals(400, assertThrows(ServiceException.class,
            () -> supportService.parentSubmitObservation(guardianId, tooManyPhotos)).getCode());
        FocusFamilyObservationBo badPhoto = obsBo(CHILD_A, "1", List.of("1"), "T33 非法照片");
        badPhoto.setPhotoFileIds(List.of("../x.png"));
        assertEquals(400, assertThrows(ServiceException.class,
            () -> supportService.parentSubmitObservation(guardianId, badPhoto)).getCode());

        // 未绑定儿童不在家长绑定范围（使用不存在的儿童 ID）→ 40303
        ServiceException unbound = assertThrows(ServiceException.class,
            () -> supportService.parentSubmitObservation(guardianId,
                obsBo(9900519999L, "1", List.of("1"), "T33 未绑定儿童")));
        assertEquals(40303, unbound.getCode());
        ServiceException crossChild = assertThrows(ServiceException.class,
            () -> supportService.parentObservations(guardianId, 9900519999L));
        assertEquals(40303, crossChild.getCode());

        // 提交一条合法观察后，家长端按儿童过滤可见
        supportService.parentSubmitObservation(guardianId,
            obsBo(CHILD_A, "1", List.of("1"), "T33 合法记录用于列表"));
        assertEquals(1, supportService.parentObservations(guardianId, CHILD_A).size());
        assertTrue(supportService.parentObservations(guardianId, null).size() >= 1);
    }
}
