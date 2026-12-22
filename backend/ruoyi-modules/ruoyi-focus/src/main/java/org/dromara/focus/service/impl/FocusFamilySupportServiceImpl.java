package org.dromara.focus.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.focus.constant.FocusConstants;
import org.dromara.focus.constant.FocusErrorCode;
import org.dromara.focus.domain.FocusChild;
import org.dromara.focus.domain.FocusFamilyBinding;
import org.dromara.focus.domain.FocusFamilyGuardian;
import org.dromara.focus.domain.FocusFamilyObservation;
import org.dromara.focus.domain.FocusGuidanceContent;
import org.dromara.focus.domain.FocusObservation;
import org.dromara.focus.domain.bo.FocusFamilyObservationBo;
import org.dromara.focus.domain.bo.FocusFamilyObservationReviewBo;
import org.dromara.focus.domain.bo.FocusGuidanceContentBo;
import org.dromara.focus.domain.service.ChildScopeService;
import org.dromara.focus.domain.service.ConsentGuard;
import org.dromara.focus.domain.vo.FocusFamilyObservationVo;
import org.dromara.focus.domain.vo.FocusGuidanceContentVo;
import org.dromara.focus.domain.vo.FocusParentGuidanceVo;
import org.dromara.focus.mapper.FocusChildMapper;
import org.dromara.focus.mapper.FocusFamilyBindingMapper;
import org.dromara.focus.mapper.FocusFamilyGuardianMapper;
import org.dromara.focus.mapper.FocusFamilyObservationMapper;
import org.dromara.focus.mapper.FocusGuidanceContentMapper;
import org.dromara.focus.mapper.FocusObservationMapper;
import org.dromara.focus.service.AuditRecorder;
import org.dromara.focus.service.BizNoGenerator;
import org.dromara.focus.service.IFocusFamilySupportService;
import org.dromara.focus.service.LocalMediaService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 居家干预指导库与家庭观察服务实现（T33）。
 *
 * <ul>
 *   <li>指导库状态机：0 草稿 → 1 待审 → 2 已上架 → 3 已下架；编辑仅限草稿 / 待审 / 已下架，
 *       审核人不能是作者；仅已上架内容家长端可见；</li>
 *   <li>家庭观察：仅绑定家长可提交，需同意位 64；提交后同事务镜像 focus_observation
 *       （mirror_from_type=4 家庭 / data_source=4，只读摘要，不进评估分）；</li>
 *   <li>管理端复核 / 退回只改复核状态与意见，不改家长原文；退回后家长可重新提交新记录，旧记录保留。</li>
 * </ul>
 *
 * @author aiep-focus
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class FocusFamilySupportServiceImpl implements IFocusFamilySupportService {

    private static final Set<String> DIMENSIONS = Set.of("专注", "情绪", "社交", "语言", "生活自理");
    private static final Set<String> SCENES = Set.of("家庭", "外出");
    private static final Set<String> OBS_SCENES = Set.of("1", "2");
    private static final Set<String> OBS_TAGS = Set.of("1", "2", "3", "4", "5", "6");
    private static final Map<String, String> OBS_TAG_LABELS = Map.of(
        "1", "注意力", "2", "情绪", "3", "配合度", "4", "主动沟通", "5", "运动表现", "6", "其他");
    private static final Map<String, String> GUIDANCE_STATUS = Map.of(
        "0", "草稿", "1", "待审", "2", "已上架", "3", "已下架");
    private static final Map<String, String> OBS_STATUS = Map.of(
        "1", "已提交", "2", "已复核", "3", "已退回");
    private static final String ST_DRAFT = "0";
    private static final String ST_PENDING = "1";
    private static final String ST_PUBLISHED = "2";
    private static final String ST_OFFLINE = "3";
    private static final String OBS_SUBMITTED = "1";
    private static final String OBS_REVIEWED = "2";
    private static final String OBS_REJECTED = "3";

    private final FocusGuidanceContentMapper guidanceMapper;
    private final FocusFamilyObservationMapper familyObsMapper;
    private final FocusObservationMapper observationMapper;
    private final FocusChildMapper childMapper;
    private final FocusFamilyGuardianMapper guardianMapper;
    private final FocusFamilyBindingMapper bindingMapper;
    private final ChildScopeService scopeService;
    private final ConsentGuard consentGuard;
    private final LocalMediaService localMediaService;
    private final BizNoGenerator bizNoGenerator;
    private final AuditRecorder auditRecorder;
    private final JdbcTemplate jdbcTemplate;

    // ==================== 管理端指导库 ====================

    @Override
    public TableDataInfo<FocusGuidanceContentVo> guidanceList(String dimension, Integer age, String scene,
                                                              String status, String keyword, PageQuery pageQuery) {
        PageQuery pq = pageQuery == null ? new PageQuery(1, 10) : pageQuery;
        String tenantId = currentTenant();
        String dim = StrUtil.trimToNull(dimension);
        if (dim != null && !DIMENSIONS.contains(dim)) {
            throw new ServiceException("维度不合法", 400);
        }
        String sc = StrUtil.trimToNull(scene);
        if (sc != null && !SCENES.contains(sc)) {
            throw new ServiceException("场景标签不合法（家庭 / 外出）", 400);
        }
        String st = StrUtil.trimToNull(status);
        if (st != null && !GUIDANCE_STATUS.containsKey(st)) {
            throw new ServiceException("状态不合法", 400);
        }
        LambdaQueryWrapper<FocusGuidanceContent> lqw = Wrappers.lambdaQuery();
        lqw.eq(FocusGuidanceContent::getTenantId, tenantId)
            .eq(dim != null, FocusGuidanceContent::getDimension, dim)
            .eq(st != null, FocusGuidanceContent::getStatus, st);
        if (sc != null) {
            lqw.like(FocusGuidanceContent::getSceneTagsJson, sc);
        }
        if (age != null) {
            lqw.and(w -> w.isNull(FocusGuidanceContent::getAgeMin).or().le(FocusGuidanceContent::getAgeMin, age))
                .and(w -> w.isNull(FocusGuidanceContent::getAgeMax).or().ge(FocusGuidanceContent::getAgeMax, age));
        }
        String kw = StrUtil.trimToNull(keyword);
        if (kw != null) {
            lqw.and(w -> w.like(FocusGuidanceContent::getTitle, kw).or().like(FocusGuidanceContent::getBody, kw));
        }
        lqw.orderByDesc(FocusGuidanceContent::getUpdateTime).orderByDesc(FocusGuidanceContent::getId);
        Page<FocusGuidanceContent> page = guidanceMapper.selectPage(pq.build(), lqw);
        Page<FocusGuidanceContentVo> voPage = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        voPage.setRecords(toGuidanceVos(tenantId, page.getRecords()));
        return TableDataInfo.build(voPage);
    }

    @Override
    public FocusGuidanceContentVo guidanceDetail(Long id) {
        String tenantId = currentTenant();
        return toGuidanceVos(tenantId, List.of(requireGuidance(tenantId, id))).get(0);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FocusGuidanceContentVo guidanceCreate(FocusGuidanceContentBo bo) {
        String tenantId = currentTenant();
        Long userId = currentUserId();
        NormalizedGuidance n = normalizeGuidance(bo);
        Date now = new Date();
        FocusGuidanceContent c = new FocusGuidanceContent();
        c.setTenantId(tenantId);
        c.setContentNo(bizNoGenerator.nextGuidanceNo());
        c.setTitle(n.title);
        c.setDimension(n.dimension);
        c.setAgeMin(n.ageMin);
        c.setAgeMax(n.ageMax);
        c.setSceneTagsJson(JSONUtil.toJsonStr(n.sceneTags));
        c.setContentType(n.contentType);
        c.setMediaIdsJson(JSONUtil.toJsonStr(n.mediaIds));
        c.setBody(n.body);
        c.setStatus(ST_DRAFT);
        c.setAuthorId(userId);
        c.setViewCount(0);
        c.setIsAiGenerated(n.ai);
        c.setAiFlag(n.ai);
        c.setDelFlag(FocusConstants.DEL_FLAG_NORMAL);
        c.setCreateBy(userId);
        c.setCreateTime(now);
        c.setUpdateBy(userId);
        c.setUpdateTime(now);
        guidanceMapper.insert(c);
        audit(tenantId, "guidance_create", "guidance", c.getId(), n.title,
            null, snapshotGuidance(c), null);
        return toGuidanceVos(tenantId, List.of(c)).get(0);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FocusGuidanceContentVo guidanceUpdate(Long id, FocusGuidanceContentBo bo) {
        String tenantId = currentTenant();
        Long userId = currentUserId();
        FocusGuidanceContent existing = requireGuidance(tenantId, id);
        if (ST_PUBLISHED.equals(existing.getStatus())) {
            throw new ServiceException("已上架内容需先下架后再编辑", 40904);
        }
        NormalizedGuidance n = normalizeGuidance(bo);
        String before = snapshotGuidance(existing);
        String targetStatus = ST_DRAFT.equals(existing.getStatus()) || ST_PENDING.equals(existing.getStatus())
            ? existing.getStatus() : ST_DRAFT;
        Date now = new Date();
        guidanceMapper.update(null, Wrappers.<FocusGuidanceContent>lambdaUpdate()
            .eq(FocusGuidanceContent::getId, id)
            .set(FocusGuidanceContent::getTitle, n.title)
            .set(FocusGuidanceContent::getDimension, n.dimension)
            .set(FocusGuidanceContent::getAgeMin, n.ageMin)
            .set(FocusGuidanceContent::getAgeMax, n.ageMax)
            .set(FocusGuidanceContent::getSceneTagsJson, JSONUtil.toJsonStr(n.sceneTags))
            .set(FocusGuidanceContent::getContentType, n.contentType)
            .set(FocusGuidanceContent::getMediaIdsJson, JSONUtil.toJsonStr(n.mediaIds))
            .set(FocusGuidanceContent::getBody, n.body)
            .set(FocusGuidanceContent::getStatus, targetStatus)
            .set(FocusGuidanceContent::getReviewerId, null)
            .set(FocusGuidanceContent::getIsAiGenerated, n.ai)
            .set(FocusGuidanceContent::getAiFlag, n.ai)
            .set(FocusGuidanceContent::getUpdateBy, userId)
            .set(FocusGuidanceContent::getUpdateTime, now));
        existing.setTitle(n.title);
        existing.setDimension(n.dimension);
        existing.setAgeMin(n.ageMin);
        existing.setAgeMax(n.ageMax);
        existing.setSceneTagsJson(JSONUtil.toJsonStr(n.sceneTags));
        existing.setContentType(n.contentType);
        existing.setMediaIdsJson(JSONUtil.toJsonStr(n.mediaIds));
        existing.setBody(n.body);
        existing.setStatus(targetStatus);
        existing.setReviewerId(null);
        existing.setIsAiGenerated(n.ai);
        existing.setAiFlag(n.ai);
        existing.setUpdateTime(now);
        audit(tenantId, "guidance_edit", "guidance", id, n.title, before, snapshotGuidance(existing), null);
        return toGuidanceVos(tenantId, List.of(existing)).get(0);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FocusGuidanceContentVo guidanceSubmit(Long id) {
        String tenantId = currentTenant();
        Long userId = currentUserId();
        FocusGuidanceContent c = requireGuidance(tenantId, id);
        if (!ST_DRAFT.equals(c.getStatus())) {
            throw new ServiceException("仅草稿可提交审核", 40904);
        }
        Date now = new Date();
        guidanceMapper.update(null, Wrappers.<FocusGuidanceContent>lambdaUpdate()
            .eq(FocusGuidanceContent::getId, id)
            .eq(FocusGuidanceContent::getStatus, ST_DRAFT)
            .set(FocusGuidanceContent::getStatus, ST_PENDING)
            .set(FocusGuidanceContent::getUpdateBy, userId)
            .set(FocusGuidanceContent::getUpdateTime, now));
        audit(tenantId, "guidance_submit", "guidance", id, c.getTitle(),
            JSONUtil.toJsonStr(Map.of("status", ST_DRAFT)), JSONUtil.toJsonStr(Map.of("status", ST_PENDING)), null);
        c.setStatus(ST_PENDING);
        c.setUpdateTime(now);
        return toGuidanceVos(tenantId, List.of(c)).get(0);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FocusGuidanceContentVo guidanceApprove(Long id) {
        String tenantId = currentTenant();
        Long userId = currentUserId();
        FocusGuidanceContent c = requireGuidance(tenantId, id);
        if (!ST_PENDING.equals(c.getStatus())) {
            throw new ServiceException("仅待审内容可审核上架", 40904);
        }
        if (userId != null && Objects.equals(userId, c.getAuthorId())) {
            throw new ServiceException("审核人不能是内容作者", 40904);
        }
        Date now = new Date();
        int rows = guidanceMapper.update(null, Wrappers.<FocusGuidanceContent>lambdaUpdate()
            .eq(FocusGuidanceContent::getId, id)
            .eq(FocusGuidanceContent::getStatus, ST_PENDING)
            .set(FocusGuidanceContent::getStatus, ST_PUBLISHED)
            .set(FocusGuidanceContent::getReviewerId, userId)
            .set(FocusGuidanceContent::getUpdateBy, userId)
            .set(FocusGuidanceContent::getUpdateTime, now));
        if (rows == 0) {
            throw new ServiceException("指导内容状态已变化，请刷新后重试", 40904);
        }
        audit(tenantId, "guidance_approve", "guidance", id, c.getTitle(),
            JSONUtil.toJsonStr(Map.of("status", ST_PENDING)), JSONUtil.toJsonStr(Map.of("status", ST_PUBLISHED)), null);
        c.setStatus(ST_PUBLISHED);
        c.setReviewerId(userId);
        c.setUpdateTime(now);
        return toGuidanceVos(tenantId, List.of(c)).get(0);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FocusGuidanceContentVo guidanceOffline(Long id, String reason) {
        String tenantId = currentTenant();
        Long userId = currentUserId();
        FocusGuidanceContent c = requireGuidance(tenantId, id);
        String rs = StrUtil.trimToNull(reason);
        if (StrUtil.isBlank(rs)) {
            throw new ServiceException("下架原因不能为空", 400);
        }
        if (!ST_PUBLISHED.equals(c.getStatus())) {
            throw new ServiceException("仅已上架内容可下架", 40904);
        }
        Date now = new Date();
        guidanceMapper.update(null, Wrappers.<FocusGuidanceContent>lambdaUpdate()
            .eq(FocusGuidanceContent::getId, id)
            .eq(FocusGuidanceContent::getStatus, ST_PUBLISHED)
            .set(FocusGuidanceContent::getStatus, ST_OFFLINE)
            .set(FocusGuidanceContent::getUpdateBy, userId)
            .set(FocusGuidanceContent::getUpdateTime, now));
        audit(tenantId, "guidance_offline", "guidance", id, c.getTitle(),
            JSONUtil.toJsonStr(Map.of("status", ST_PUBLISHED)), JSONUtil.toJsonStr(Map.of("status", ST_OFFLINE)), rs);
        c.setStatus(ST_OFFLINE);
        c.setUpdateTime(now);
        return toGuidanceVos(tenantId, List.of(c)).get(0);
    }

    // ==================== 家长端指导库 ====================

    @Override
    public Map<String, Object> parentLibrary(Long guardianId, String dimension, Integer age, String scene,
                                             String keyword, PageQuery pageQuery) {
        requireGuardian(guardianId);
        Set<String> tenantIds = boundTenantIds(guardianId);
        if (tenantIds.isEmpty()) {
            tenantIds.add(FocusConstants.MASTER_TENANT);
        }
        PageQuery pq = pageQuery == null ? new PageQuery(1, 50) : pageQuery;
        String dim = StrUtil.trimToNull(dimension);
        String sc = StrUtil.trimToNull(scene);
        String kw = StrUtil.trimToNull(keyword);
        LambdaQueryWrapper<FocusGuidanceContent> lqw = Wrappers.lambdaQuery();
        lqw.in(FocusGuidanceContent::getTenantId, tenantIds)
            .eq(FocusGuidanceContent::getStatus, ST_PUBLISHED)
            .eq(dim != null, FocusGuidanceContent::getDimension, dim);
        if (sc != null) {
            lqw.like(FocusGuidanceContent::getSceneTagsJson, sc);
        }
        if (age != null) {
            lqw.and(w -> w.isNull(FocusGuidanceContent::getAgeMin).or().le(FocusGuidanceContent::getAgeMin, age))
                .and(w -> w.isNull(FocusGuidanceContent::getAgeMax).or().ge(FocusGuidanceContent::getAgeMax, age));
        }
        if (kw != null) {
            lqw.and(w -> w.like(FocusGuidanceContent::getTitle, kw).or().like(FocusGuidanceContent::getBody, kw));
        }
        lqw.orderByDesc(FocusGuidanceContent::getUpdateTime).orderByDesc(FocusGuidanceContent::getId);
        Page<FocusGuidanceContent> page = guidanceMapper.selectPage(pq.build(), lqw);
        List<FocusParentGuidanceVo> list = page.getRecords().stream().map(this::toParentGuidanceVo)
            .collect(Collectors.toList());
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("list", list);
        out.put("total", page.getTotal());
        out.put("pageNum", page.getCurrent());
        out.put("pageSize", page.getSize());
        return out;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FocusParentGuidanceVo parentLibraryDetail(Long guardianId, Long id) {
        requireGuardian(guardianId);
        Set<String> tenantIds = boundTenantIds(guardianId);
        if (tenantIds.isEmpty()) {
            tenantIds.add(FocusConstants.MASTER_TENANT);
        }
        FocusGuidanceContent c = id == null ? null : guidanceMapper.selectOne(
            Wrappers.<FocusGuidanceContent>lambdaQuery()
                .eq(FocusGuidanceContent::getId, id)
                .eq(FocusGuidanceContent::getStatus, ST_PUBLISHED)
                .in(FocusGuidanceContent::getTenantId, tenantIds));
        if (c == null) {
            throw new ServiceException("指导内容不存在或已下架", 404);
        }
        guidanceMapper.update(null, Wrappers.<FocusGuidanceContent>lambdaUpdate()
            .eq(FocusGuidanceContent::getId, id)
            .setSql("view_count = view_count + 1")
            .set(FocusGuidanceContent::getUpdateTime, c.getUpdateTime()));
        int before = c.getViewCount() == null ? 0 : c.getViewCount();
        c.setViewCount(before + 1);
        auditParent(c.getTenantId(), "view_guidance", "guidance", String.valueOf(id), c.getTitle(),
            null, JSONUtil.toJsonStr(Map.of("guardianId", guardianId, "childScope", tenantIds.size())),
            "家长查看指导内容");
        return toParentGuidanceVo(c);
    }

    // ==================== 家庭观察 ====================

    @Override
    public List<FocusFamilyObservationVo> parentObservations(Long guardianId, Long childId) {
        requireGuardian(guardianId);
        List<FocusFamilyBinding> bindings = activeBindings(guardianId);
        Set<Long> boundIds = bindings.stream().map(FocusFamilyBinding::getChildId).collect(Collectors.toSet());
        if (childId != null && !boundIds.contains(childId)) {
            throw FocusErrorCode.CHILD_SCOPE_DENIED.exception();
        }
        if (boundIds.isEmpty()) {
            return new ArrayList<>();
        }
        List<FocusFamilyObservation> list = TenantHelper.ignore(() -> familyObsMapper.selectList(
            Wrappers.<FocusFamilyObservation>lambdaQuery()
                .in(FocusFamilyObservation::getChildId, boundIds)
                .eq(FocusFamilyObservation::getGuardianId, guardianId)
                .eq(childId != null, FocusFamilyObservation::getChildId, childId)
                .orderByDesc(FocusFamilyObservation::getCreateTime)
                .orderByDesc(FocusFamilyObservation::getId)
                .last("limit 50")));
        return toObsVos(list);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FocusFamilyObservationVo parentSubmitObservation(Long guardianId, FocusFamilyObservationBo bo) {
        requireGuardian(guardianId);
        if (bo == null || bo.getChildId() == null) {
            throw new ServiceException("儿童ID不能为空", 400);
        }
        FocusFamilyBinding binding = requireBoundChild(guardianId, bo.getChildId());
        String tenantId = binding.getTenantId();
        TenantHelper.ignore(() -> consentGuard.check(bo.getChildId(), FocusConstants.CONSENT_SCOPE_HOME_TASK));
        String scene = StrUtil.trimToNull(bo.getScene());
        if (scene == null || !OBS_SCENES.contains(scene)) {
            throw new ServiceException("场景不合法（1 家庭 / 2 外出）", 400);
        }
        String freq = StrUtil.trimToNull(bo.getFreqOrDuration());
        if (StrUtil.isBlank(freq)) {
            throw new ServiceException("频次或时长不能为空", 400);
        }
        if (freq.length() > 100) {
            throw new ServiceException("频次或时长不能超过100字", 400);
        }
        String desc = StrUtil.trimToNull(bo.getContextDesc());
        if (StrUtil.isBlank(desc)) {
            throw new ServiceException("观察表现不能为空", 400);
        }
        if (desc.length() > 1000) {
            throw new ServiceException("观察表现不能超过1000字", 400);
        }
        List<String> tags = normalizeTags(bo.getBehaviorTags());
        if (tags.isEmpty()) {
            throw new ServiceException("请至少选择 1 个行为标签", 400);
        }
        List<String> photos = normalizeIds(bo.getPhotoFileIds());
        if (photos.size() > 6) {
            throw new ServiceException("照片最多上传 6 张", 400);
        }
        for (String p : photos) {
            if (StrUtil.isBlank(p) || p.contains("/") || p.contains("\\") || p.contains("..")
                || !localMediaService.isImage(p)) {
                throw new ServiceException("照片文件标识不合法", 400);
            }
        }
        Date now = new Date();
        FocusFamilyObservation fo = new FocusFamilyObservation();
        fo.setTenantId(tenantId);
        fo.setChildId(bo.getChildId());
        fo.setGuardianId(guardianId);
        fo.setScene(scene);
        fo.setBehaviorTagsJson(JSONUtil.toJsonStr(tags));
        fo.setFreqOrDuration(freq);
        fo.setContextDesc(desc);
        fo.setPhotoFileIdsJson(JSONUtil.toJsonStr(photos));
        fo.setStatus(OBS_SUBMITTED);
        fo.setDataSource("6");
        fo.setDelFlag(FocusConstants.DEL_FLAG_NORMAL);
        fo.setCreateBy(guardianId);
        fo.setCreateTime(now);
        fo.setUpdateBy(guardianId);
        fo.setUpdateTime(now);
        TenantHelper.ignore(() -> familyObsMapper.insert(fo));

        // 同事务镜像 ObservationRecord：只读摘要 + 来源家庭（mirror_from_type=4 / data_source=4）
        String labels = tags.stream().map(t -> OBS_TAG_LABELS.getOrDefault(t, t)).collect(Collectors.joining("、"));
        String summary = "[家庭观察] 场景：" + ("1".equals(scene) ? "家庭" : "外出")
            + "；频次/时长：" + freq + "；标签：" + labels + "；表现：" + desc;
        if (photos.size() > 0) {
            summary += "；照片 " + photos.size() + " 张";
        }
        FocusObservation mirror = new FocusObservation();
        mirror.setTenantId(tenantId);
        mirror.setChildId(fo.getChildId());
        mirror.setScene(FocusConstants.OBS_SCENE_FAMILY);
        mirror.setTags(String.join(",", tags));
        mirror.setContent(StrUtil.maxLength(summary, 1900));
        mirror.setObsTime(now);
        mirror.setRecorderId(guardianId);
        mirror.setDataSource("4");
        mirror.setRemark("家庭观察回填（只读）");
        mirror.setDelFlag(FocusConstants.DEL_FLAG_NORMAL);
        mirror.setCreateBy(guardianId);
        mirror.setCreateTime(now);
        mirror.setUpdateBy(guardianId);
        mirror.setUpdateTime(now);
        mirror.setMirrorFromType("4");
        mirror.setMirrorFromId(fo.getId());
        TenantHelper.ignore(() -> observationMapper.insert(mirror));
        TenantHelper.ignore(() -> familyObsMapper.update(null, Wrappers.<FocusFamilyObservation>lambdaUpdate()
            .eq(FocusFamilyObservation::getId, fo.getId())
            .set(FocusFamilyObservation::getMirrorObservationId, mirror.getId())));
        fo.setMirrorObservationId(mirror.getId());

        Map<String, Object> after = new LinkedHashMap<>();
        after.put("obsId", fo.getId());
        after.put("childId", fo.getChildId());
        after.put("mirrorObservationId", mirror.getId());
        after.put("scene", scene);
        after.put("photoCount", photos.size());
        auditParent(tenantId, "family_obs_submit", "family_observation", String.valueOf(fo.getId()),
            "FO-" + fo.getId(), null, JSONUtil.toJsonStr(after), "家长提交家庭观察并镜像观察记录");
        return toObsVos(List.of(fo)).get(0);
    }

    @Override
    public TableDataInfo<FocusFamilyObservationVo> familyObsList(Long childId, String status, String scene,
                                                                 String keyword, PageQuery pageQuery) {
        PageQuery pq = pageQuery == null ? new PageQuery(1, 10) : pageQuery;
        String tenantId = currentTenant();
        String st = StrUtil.trimToNull(status);
        if (st != null && !OBS_STATUS.containsKey(st)) {
            throw new ServiceException("复核状态不合法", 400);
        }
        String sc = StrUtil.trimToNull(scene);
        if (sc != null && !OBS_SCENES.contains(sc)) {
            throw new ServiceException("场景不合法", 400);
        }
        List<Long> visible = scopeService.listVisibleChildIds();
        if (visible != null && visible.isEmpty()) {
            return emptyObsPage(pq);
        }
        if (childId != null && visible != null && !visible.contains(childId)) {
            return emptyObsPage(pq);
        }
        LambdaQueryWrapper<FocusFamilyObservation> lqw = Wrappers.lambdaQuery();
        lqw.eq(FocusFamilyObservation::getTenantId, tenantId)
            .eq(childId != null, FocusFamilyObservation::getChildId, childId)
            .eq(st != null, FocusFamilyObservation::getStatus, st)
            .eq(sc != null, FocusFamilyObservation::getScene, sc);
        String kw = StrUtil.trimToNull(keyword);
        if (kw != null) {
            lqw.and(w -> w.like(FocusFamilyObservation::getContextDesc, kw)
                .or().like(FocusFamilyObservation::getFreqOrDuration, kw));
        }
        if (childId == null && visible != null) {
            lqw.in(FocusFamilyObservation::getChildId, visible);
        }
        lqw.orderByDesc(FocusFamilyObservation::getCreateTime).orderByDesc(FocusFamilyObservation::getId);
        Page<FocusFamilyObservation> page = familyObsMapper.selectPage(pq.build(), lqw);
        Page<FocusFamilyObservationVo> voPage = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        voPage.setRecords(toObsVos(page.getRecords()));
        return TableDataInfo.build(voPage);
    }

    @Override
    public FocusFamilyObservationVo familyObsDetail(Long id) {
        String tenantId = currentTenant();
        FocusFamilyObservation fo = requireFamilyObs(tenantId, id);
        requireAccessibleChild(fo.getChildId());
        return toObsVos(List.of(fo)).get(0);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FocusFamilyObservationVo familyObsReview(Long id, FocusFamilyObservationReviewBo bo) {
        String tenantId = currentTenant();
        Long userId = currentUserId();
        FocusFamilyObservation fo = requireFamilyObs(tenantId, id);
        requireAccessibleChild(fo.getChildId());
        if (bo == null || bo.getPass() == null) {
            throw new ServiceException("请选择复核结果", 400);
        }
        String comment = StrUtil.trimToNull(bo.getComment());
        if (StrUtil.isBlank(comment)) {
            throw new ServiceException("复核意见不能为空", 400);
        }
        if (comment.length() > 500) {
            throw new ServiceException("复核意见不能超过500字", 400);
        }
        if (!OBS_SUBMITTED.equals(fo.getStatus())) {
            throw new ServiceException("仅已提交的家庭观察可复核", 40904);
        }
        String target = Boolean.TRUE.equals(bo.getPass()) ? OBS_REVIEWED : OBS_REJECTED;
        Date now = new Date();
        int rows = familyObsMapper.update(null, Wrappers.<FocusFamilyObservation>lambdaUpdate()
            .eq(FocusFamilyObservation::getId, id)
            .eq(FocusFamilyObservation::getStatus, OBS_SUBMITTED)
            .set(FocusFamilyObservation::getStatus, target)
            .set(FocusFamilyObservation::getReviewerId, userId)
            .set(FocusFamilyObservation::getReviewComment, comment)
            .set(FocusFamilyObservation::getUpdateBy, userId)
            .set(FocusFamilyObservation::getUpdateTime, now));
        if (rows == 0) {
            throw new ServiceException("家庭观察状态已变化，请刷新后重试", 40904);
        }
        audit(tenantId, "family_obs_review", "family_observation", id, "FO-" + id,
            JSONUtil.toJsonStr(Map.of("status", OBS_SUBMITTED)),
            JSONUtil.toJsonStr(Map.of("status", target, "pass", Boolean.TRUE.equals(bo.getPass()))), comment);
        fo.setStatus(target);
        fo.setReviewerId(userId);
        fo.setReviewComment(comment);
        fo.setUpdateTime(now);
        return toObsVos(List.of(fo)).get(0);
    }

    // ==================== 归一化与转换 ====================

    private NormalizedGuidance normalizeGuidance(FocusGuidanceContentBo bo) {
        if (bo == null) {
            throw new ServiceException("指导内容不能为空", 400);
        }
        String title = StrUtil.trimToNull(bo.getTitle());
        if (StrUtil.isBlank(title)) {
            throw new ServiceException("标题不能为空", 400);
        }
        if (title.length() > 200) {
            throw new ServiceException("标题不能超过200字", 400);
        }
        String dim = StrUtil.trimToNull(bo.getDimension());
        if (dim == null || !DIMENSIONS.contains(dim)) {
            throw new ServiceException("维度不合法（专注 / 情绪 / 社交 / 语言 / 生活自理）", 400);
        }
        Integer ageMin = bo.getAgeMin();
        Integer ageMax = bo.getAgeMax();
        if ((ageMin != null && (ageMin < 0 || ageMin > 18)) || (ageMax != null && (ageMax < 0 || ageMax > 18))) {
            throw new ServiceException("适用年龄须在 0–18 岁之间", 400);
        }
        if (ageMin != null && ageMax != null && ageMin > ageMax) {
            throw new ServiceException("年龄下限不能大于上限", 400);
        }
        if (CollUtil.isEmpty(bo.getSceneTags())) {
            throw new ServiceException("场景标签至少选择 1 项", 400);
        }
        LinkedHashSet<String> scenes = new LinkedHashSet<>();
        for (String s : bo.getSceneTags()) {
            String v = StrUtil.trimToNull(s);
            if (v == null || !SCENES.contains(v)) {
                throw new ServiceException("场景标签仅支持 家庭 / 外出", 400);
            }
            scenes.add(v);
        }
        String contentType = StrUtil.trimToNull(bo.getContentType());
        if (!"1".equals(contentType) && !"2".equals(contentType)) {
            throw new ServiceException("内容类型不合法（1 图文 / 2 短视频）", 400);
        }
        List<String> mediaIds = normalizeIds(bo.getMediaIds());
        if (mediaIds.size() > 6) {
            throw new ServiceException("媒体文件最多 6 个", 400);
        }
        localMediaService.validateIds(mediaIds);
        if ("2".equals(contentType)) {
            if (mediaIds.isEmpty()) {
                throw new ServiceException("短视频内容至少上传 1 个视频文件", 400);
            }
            boolean hasVideo = mediaIds.stream().anyMatch(localMediaService::isVideo);
            if (!hasVideo) {
                throw new ServiceException("短视频内容至少包含 1 个视频", 400);
            }
        }
        String body = StrUtil.trimToNull(bo.getBody());
        if (StrUtil.isBlank(body)) {
            throw new ServiceException("正文不能为空", 400);
        }
        if (body.length() > 5000) {
            throw new ServiceException("正文不能超过5000字", 400);
        }
        String ai = "1".equals(StrUtil.trimToNull(bo.getIsAiGenerated())) ? "1" : "0";
        return new NormalizedGuidance(title, dim, ageMin, ageMax, new ArrayList<>(scenes), contentType,
            mediaIds, body, ai);
    }

    private List<FocusGuidanceContentVo> toGuidanceVos(String tenantId, List<FocusGuidanceContent> list) {
        if (CollUtil.isEmpty(list)) {
            return new ArrayList<>();
        }
        Set<Long> userIds = new LinkedHashSet<>();
        for (FocusGuidanceContent c : list) {
            if (c.getAuthorId() != null) {
                userIds.add(c.getAuthorId());
            }
            if (c.getReviewerId() != null) {
                userIds.add(c.getReviewerId());
            }
        }
        Map<Long, String> names = userNames(tenantId, userIds);
        Long currentUserId = currentUserId();
        List<FocusGuidanceContentVo> result = new ArrayList<>();
        for (FocusGuidanceContent c : list) {
            FocusGuidanceContentVo vo = new FocusGuidanceContentVo();
            BeanUtil.copyProperties(c, vo, "sceneTagsJson", "mediaIdsJson", "delFlag");
            vo.setDimensionLabel(c.getDimension());
            vo.setSceneTags(parseStringList(c.getSceneTagsJson()));
            List<String> media = parseStringList(c.getMediaIdsJson());
            vo.setMediaIds(media);
            vo.setMediaUrls(media.stream().map(this::mediaUrl).collect(Collectors.toList()));
            vo.setContentTypeLabel("2".equals(c.getContentType()) ? "短视频" : "图文");
            vo.setStatusLabel(GUIDANCE_STATUS.getOrDefault(StrUtil.nullToEmpty(c.getStatus()), "-"));
            vo.setAgeRange(ageRange(c.getAgeMin(), c.getAgeMax()));
            vo.setAuthorName(names.get(c.getAuthorId()));
            vo.setReviewerName(names.get(c.getReviewerId()));
            vo.setCanEdit(ST_DRAFT.equals(c.getStatus()) || ST_PENDING.equals(c.getStatus())
                || ST_OFFLINE.equals(c.getStatus()));
            vo.setCanSubmit(ST_DRAFT.equals(c.getStatus()));
            vo.setCanApprove(ST_PENDING.equals(c.getStatus())
                && (currentUserId == null || !Objects.equals(currentUserId, c.getAuthorId())));
            vo.setCanOffline(ST_PUBLISHED.equals(c.getStatus()));
            result.add(vo);
        }
        return result;
    }

    private FocusParentGuidanceVo toParentGuidanceVo(FocusGuidanceContent c) {
        FocusParentGuidanceVo vo = new FocusParentGuidanceVo();
        vo.setId(c.getId());
        vo.setTitle(c.getTitle());
        vo.setDimension(c.getDimension());
        vo.setDimensionLabel(c.getDimension());
        vo.setAgeMin(c.getAgeMin());
        vo.setAgeMax(c.getAgeMax());
        vo.setAgeRange(ageRange(c.getAgeMin(), c.getAgeMax()));
        vo.setSceneTags(parseStringList(c.getSceneTagsJson()));
        vo.setContentType(c.getContentType());
        vo.setContentTypeLabel("2".equals(c.getContentType()) ? "短视频" : "图文");
        List<String> media = parseStringList(c.getMediaIdsJson());
        vo.setMediaIds(media);
        vo.setMediaUrls(media.stream().map(this::mediaUrl).collect(Collectors.toList()));
        vo.setBody(c.getBody());
        vo.setViewCount(c.getViewCount());
        vo.setIsAiGenerated(c.getIsAiGenerated());
        vo.setAiFlag(c.getAiFlag());
        vo.setUpdateTime(c.getUpdateTime());
        return vo;
    }

    private List<FocusFamilyObservationVo> toObsVos(List<FocusFamilyObservation> list) {
        if (CollUtil.isEmpty(list)) {
            return new ArrayList<>();
        }
        Set<Long> childIds = list.stream().map(FocusFamilyObservation::getChildId).filter(Objects::nonNull)
            .collect(Collectors.toSet());
        Set<Long> userIds = list.stream().map(FocusFamilyObservation::getReviewerId).filter(Objects::nonNull)
            .collect(Collectors.toSet());
        Map<Long, FocusChild> children = new HashMap<>();
        if (!childIds.isEmpty()) {
            for (FocusChild c : TenantHelper.ignore(() -> childMapper.selectBatchIds(childIds))) {
                children.put(c.getId(), c);
            }
        }
        Map<Long, FocusFamilyGuardian> guardians = new HashMap<>();
        Set<Long> guardianIds = list.stream().map(FocusFamilyObservation::getGuardianId).filter(Objects::nonNull)
            .collect(Collectors.toSet());
        if (!guardianIds.isEmpty()) {
            for (FocusFamilyGuardian g : TenantHelper.ignore(() -> guardianMapper.selectBatchIds(guardianIds))) {
                guardians.put(g.getId(), g);
            }
        }
        Map<Long, String> reviewerNames = new HashMap<>();
        if (!userIds.isEmpty()) {
            for (FocusFamilyObservation fo : list) {
                Map<Long, String> map = userNames(fo.getTenantId(), userIds);
                reviewerNames.putAll(map);
            }
        }
        List<FocusFamilyObservationVo> result = new ArrayList<>();
        for (FocusFamilyObservation fo : list) {
            FocusFamilyObservationVo vo = new FocusFamilyObservationVo();
            vo.setId(fo.getId());
            vo.setChildId(fo.getChildId());
            FocusChild child = children.get(fo.getChildId());
            if (child != null) {
                vo.setChildNo(child.getChildNo());
                vo.setChildNameMask(maskName(child.getName()));
            }
            vo.setGuardianId(fo.getGuardianId());
            FocusFamilyGuardian g = guardians.get(fo.getGuardianId());
            vo.setGuardianNameMask(g == null ? "家长" : maskName(g.getName()));
            vo.setScene(fo.getScene());
            vo.setSceneLabel("1".equals(fo.getScene()) ? "家庭" : "外出");
            List<String> tags = normalizeTags(parseStringList(fo.getBehaviorTagsJson()));
            vo.setBehaviorTags(tags);
            vo.setBehaviorLabels(tags.stream().map(t -> OBS_TAG_LABELS.getOrDefault(t, t)).collect(Collectors.toList()));
            vo.setFreqOrDuration(fo.getFreqOrDuration());
            vo.setContextDesc(fo.getContextDesc());
            List<String> photos = parseStringList(fo.getPhotoFileIdsJson());
            vo.setPhotoFileIds(photos);
            vo.setPhotoUrls(photos.stream().map(this::mediaUrl).collect(Collectors.toList()));
            vo.setStatus(fo.getStatus());
            vo.setStatusLabel(OBS_STATUS.getOrDefault(StrUtil.nullToEmpty(fo.getStatus()), "-"));
            vo.setReviewerId(fo.getReviewerId());
            vo.setReviewerName(reviewerNames.get(fo.getReviewerId()));
            vo.setReviewComment(fo.getReviewComment());
            vo.setMirrorObservationId(fo.getMirrorObservationId());
            vo.setDataSource(fo.getDataSource());
            vo.setCanReview(OBS_SUBMITTED.equals(fo.getStatus()));
            vo.setCreateTime(fo.getCreateTime());
            vo.setUpdateTime(fo.getUpdateTime());
            result.add(vo);
        }
        return result;
    }

    // ==================== 校验与工具 ====================

    private FocusGuidanceContent requireGuidance(String tenantId, Long id) {
        FocusGuidanceContent c = id == null ? null : guidanceMapper.selectOne(
            Wrappers.<FocusGuidanceContent>lambdaQuery()
                .eq(FocusGuidanceContent::getTenantId, tenantId)
                .eq(FocusGuidanceContent::getId, id));
        if (c == null) {
            throw new ServiceException("指导内容不存在", 404);
        }
        return c;
    }

    private FocusFamilyObservation requireFamilyObs(String tenantId, Long id) {
        FocusFamilyObservation fo = id == null ? null : familyObsMapper.selectOne(
            Wrappers.<FocusFamilyObservation>lambdaQuery()
                .eq(FocusFamilyObservation::getTenantId, tenantId)
                .eq(FocusFamilyObservation::getId, id));
        if (fo == null) {
            throw new ServiceException("家庭观察记录不存在", 404);
        }
        return fo;
    }

    private void requireAccessibleChild(Long childId) {
        FocusChild child = childId == null ? null : childMapper.selectById(childId);
        if (child == null) {
            throw new ServiceException("儿童不存在", 404);
        }
        scopeService.assertAccess(child);
    }

    private FocusFamilyGuardian requireGuardian(Long guardianId) {
        FocusFamilyGuardian g = guardianId == null ? null
            : TenantHelper.ignore(() -> guardianMapper.selectById(guardianId));
        if (g == null || !"1".equals(g.getStatus())) {
            throw FocusErrorCode.PARENT_ACCOUNT_INVALID.exception();
        }
        return g;
    }

    private List<FocusFamilyBinding> activeBindings(Long guardianId) {
        return TenantHelper.ignore(() -> bindingMapper.selectList(Wrappers.<FocusFamilyBinding>lambdaQuery()
            .eq(FocusFamilyBinding::getGuardianId, guardianId)
            .eq(FocusFamilyBinding::getStatus, "1")
            .orderByDesc(FocusFamilyBinding::getIsPrimary)
            .orderByDesc(FocusFamilyBinding::getBindAt)));
    }

    private FocusFamilyBinding requireBoundChild(Long guardianId, Long childId) {
        if (childId == null) {
            throw new ServiceException("儿童ID不能为空", 400);
        }
        for (FocusFamilyBinding b : activeBindings(guardianId)) {
            if (Objects.equals(b.getChildId(), childId)) {
                return b;
            }
        }
        throw FocusErrorCode.CHILD_SCOPE_DENIED.exception();
    }

    private Set<String> boundTenantIds(Long guardianId) {
        Set<String> ids = new HashSet<>();
        for (FocusFamilyBinding b : activeBindings(guardianId)) {
            if (StrUtil.isNotBlank(b.getTenantId())) {
                ids.add(b.getTenantId());
            }
        }
        return ids;
    }

    private List<String> normalizeTags(List<String> tags) {
        LinkedHashSet<String> set = new LinkedHashSet<>();
        if (tags != null) {
            for (String t : tags) {
                String v = StrUtil.trimToNull(t);
                if (v == null || !OBS_TAGS.contains(v)) {
                    throw new ServiceException("行为标签不合法", 400);
                }
                set.add(v);
            }
        }
        return new ArrayList<>(set);
    }

    private List<String> normalizeIds(List<String> ids) {
        LinkedHashSet<String> set = new LinkedHashSet<>();
        if (ids != null) {
            for (String id : ids) {
                if (StrUtil.isNotBlank(id)) {
                    set.add(id.trim());
                }
            }
        }
        return new ArrayList<>(set);
    }

    private List<String> parseStringList(String json) {
        if (StrUtil.isBlank(json)) {
            return new ArrayList<>();
        }
        try {
            List<String> list = JSONUtil.parseArray(json).toList(String.class);
            return list == null ? new ArrayList<>() : list;
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    private String ageRange(Integer min, Integer max) {
        if (min == null && max == null) {
            return "全年龄";
        }
        if (min != null && max != null) {
            return min + "-" + max + "岁";
        }
        return min != null ? min + "岁以上" : max + "岁以下";
    }

    private String mediaUrl(String fileId) {
        return "/api/media/" + fileId;
    }

    private String maskName(String name) {
        if (StrUtil.isBlank(name)) {
            return "**";
        }
        String n = name.trim();
        return n.charAt(0) + "**";
    }

    private Map<Long, String> userNames(String tenantId, Collection<Long> userIds) {
        Map<Long, String> map = new HashMap<>();
        if (CollUtil.isEmpty(userIds)) {
            return map;
        }
        String in = userIds.stream().map(id -> "?").collect(Collectors.joining(","));
        List<Object> args = new ArrayList<>();
        args.add(tenantId);
        args.addAll(userIds);
        try {
            jdbcTemplate.query("select user_id, nick_name, user_name from sys_user where tenant_id = ? "
                + "and user_id in (" + in + ")", rs -> {
                    String nick = rs.getString("nick_name");
                    map.put(rs.getLong("user_id"), StrUtil.isNotBlank(nick) ? nick : rs.getString("user_name"));
                }, args.toArray());
        } catch (Exception e) {
            log.warn("查询用户名称失败: {}", e.getMessage());
        }
        return map;
    }

    private String snapshotGuidance(FocusGuidanceContent c) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("contentNo", c.getContentNo());
        m.put("title", c.getTitle());
        m.put("dimension", c.getDimension());
        m.put("ageMin", c.getAgeMin());
        m.put("ageMax", c.getAgeMax());
        m.put("sceneTags", c.getSceneTagsJson());
        m.put("contentType", c.getContentType());
        m.put("status", c.getStatus());
        m.put("isAiGenerated", c.getIsAiGenerated());
        return StrUtil.maxLength(JSONUtil.toJsonStr(m), 1900);
    }

    private void audit(String tenantId, String action, String objType, Long objId, String objName,
                       String beforeJson, String afterJson, String reason) {
        auditRecorder.record(StrUtil.blankToDefault(tenantId, currentTenant()), "family", action, objType,
            String.valueOf(objId), StrUtil.maxLength(objName, 100), beforeJson, afterJson, "1", null, reason);
    }

    private void auditParent(String tenantId, String action, String objType, String objId, String objName,
                             String beforeJson, String afterJson, String reason) {
        auditRecorder.recordParent(tenantId, "parent", action, objType, objId, objName,
            beforeJson, afterJson, "1", null, reason);
    }

    private Long currentUserId() {
        try {
            return LoginHelper.getUserId();
        } catch (Exception e) {
            return null;
        }
    }

    private String currentTenant() {
        try {
            String t = TenantHelper.getTenantId();
            return StrUtil.isBlank(t) ? FocusConstants.MASTER_TENANT : t;
        } catch (Exception e) {
            return FocusConstants.MASTER_TENANT;
        }
    }

    private TableDataInfo<FocusFamilyObservationVo> emptyObsPage(PageQuery pq) {
        Page<FocusFamilyObservationVo> page = new Page<>(pq.getPageNum(), pq.getPageSize(), 0);
        page.setRecords(new ArrayList<>());
        return TableDataInfo.build(page);
    }

    private record NormalizedGuidance(String title, String dimension, Integer ageMin, Integer ageMax,
                                      List<String> sceneTags, String contentType, List<String> mediaIds,
                                      String body, String ai) {
    }
}
