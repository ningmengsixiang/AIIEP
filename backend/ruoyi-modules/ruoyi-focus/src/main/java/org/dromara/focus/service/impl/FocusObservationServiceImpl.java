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
import org.dromara.focus.domain.FocusObservation;
import org.dromara.focus.domain.FocusTrainingSession;
import org.dromara.focus.domain.bo.FocusObservationBo;
import org.dromara.focus.domain.service.ChildScopeService;
import org.dromara.focus.domain.service.ConsentGuard;
import org.dromara.focus.domain.service.GoalQuantifyValidator;
import org.dromara.focus.domain.vo.FocusObservationVo;
import org.dromara.focus.mapper.FocusChildMapper;
import org.dromara.focus.mapper.FocusObservationMapper;
import org.dromara.focus.mapper.FocusTrainingSessionMapper;
import org.dromara.focus.service.AuditRecorder;
import org.dromara.focus.service.IFocusObservationService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 观察记录聚合服务实现（ObservationRecord，F7.2 / R01 / T20）。
 *
 * <ul>
 *   <li>新增 / 修改前校验儿童数据范围与 {@link ConsentGuard}（评估与训练数据，scope bit 1）；
 *       无有效同意抛 40301；</li>
 *   <li>修改：仅记录人本人且创建后 24 小时内可改，超过窗口抛 40904（超时须走更正说明）；
 *       儿童不可更换；</li>
 *   <li>删除：软删（del_flag=1），必须填写删除原因并写审计，保留原始记录；</li>
 *   <li>标签使用字典 focus_obs_tag 编码（1 注意力 / 2 情绪 / 3 配合度 / 4 主动沟通 / 5 运动表现 / 6 其他），
 *       DB 以逗号分隔存储，接口返回数组。</li>
 * </ul>
 *
 * @author aiep-focus
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class FocusObservationServiceImpl implements IFocusObservationService {

    private static final Set<String> SCENES = Set.of(FocusConstants.OBS_SCENE_CLASS,
        FocusConstants.OBS_SCENE_TRAIN, FocusConstants.OBS_SCENE_FAMILY);
    private static final Set<String> ALLOWED_TAGS = Set.of("1", "2", "3", "4", "5", "6");
    private static final Set<String> DATA_SOURCES = Set.of(FocusConstants.DATA_SOURCE_REAL,
        FocusConstants.DATA_SOURCE_MANUAL, FocusConstants.DATA_SOURCE_DEMO);
    private static final DateTimeFormatter TIME_IN = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter TIME_SHORT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final int AUDIT_JSON_MAX = 2000;
    private static final int CONTENT_MAX = 2000;
    private static final int REMARK_MAX = 500;
    private static final int REASON_MAX = 200;

    private final FocusObservationMapper observationMapper;
    private final FocusChildMapper childMapper;
    private final FocusTrainingSessionMapper sessionMapper;
    private final ChildScopeService scopeService;
    private final ConsentGuard consentGuard;
    private final GoalQuantifyValidator goalQuantifyValidator;
    private final AuditRecorder auditRecorder;
    private final JdbcTemplate jdbcTemplate;

    @Value("${focus.demo-enabled:false}")
    private boolean demoEnabled;

    // ==================== 查询 ====================

    @Override
    public TableDataInfo<FocusObservationVo> queryPageList(Long childId, String scene, String tag,
                                                           String from, String to, String keyword,
                                                           PageQuery pageQuery) {
        PageQuery pq = pageQuery == null ? new PageQuery(1, 10) : pageQuery;
        String tenantId = tenantId();
        String sc = StrUtil.trimToNull(scene);
        if (sc != null && !SCENES.contains(sc)) {
            throw new ServiceException("场景不合法（1课堂 / 2训练 / 3家庭）", 400);
        }
        String tg = normalizeFilterTag(tag);
        LocalDate fromDate = parseDateOnly(from, "开始日期");
        LocalDate toDate = parseDateOnly(to, "结束日期");
        if (fromDate != null && toDate != null && fromDate.isAfter(toDate)) {
            throw FocusErrorCode.TIME_RANGE_INVALID.exception("开始日期不能晚于结束日期");
        }

        List<Long> visible = scopeService.listVisibleChildIds();
        if (visible != null && visible.isEmpty()) {
            return emptyPage(pq);
        }
        if (childId != null && visible != null && !visible.contains(childId)) {
            return emptyPage(pq);
        }

        String kw = StrUtil.trimToNull(keyword);
        List<Long> kwChildIds = new ArrayList<>();
        if (kw != null) {
            List<FocusChild> matched = childMapper.selectList(Wrappers.<FocusChild>lambdaQuery()
                .eq(FocusChild::getTenantId, tenantId)
                .like(FocusChild::getName, kw));
            for (FocusChild c : matched) {
                kwChildIds.add(c.getId());
            }
        }

        Date fromStart = fromDate == null ? null : startOfDay(fromDate);
        Date toEnd = toDate == null ? null : startOfNextDay(toDate);
        LambdaQueryWrapper<FocusObservation> lqw = Wrappers.lambdaQuery();
        lqw.eq(FocusObservation::getTenantId, tenantId)
            .eq(childId != null, FocusObservation::getChildId, childId)
            .eq(sc != null, FocusObservation::getScene, sc)
            .ge(fromDate != null, FocusObservation::getObsTime, fromStart)
            .lt(toDate != null, FocusObservation::getObsTime, toEnd);
        if (tg != null) {
            lqw.and(w -> w.eq(FocusObservation::getTags, tg)
                .or().likeRight(FocusObservation::getTags, tg + ",")
                .or().like(FocusObservation::getTags, "," + tg + ",")
                .or().likeLeft(FocusObservation::getTags, "," + tg));
        }
        if (kw != null) {
            lqw.and(w -> {
                w.like(FocusObservation::getContent, kw);
                if (!kwChildIds.isEmpty()) {
                    w.or().in(FocusObservation::getChildId, kwChildIds);
                }
            });
        }
        if (childId == null && visible != null) {
            lqw.in(FocusObservation::getChildId, visible);
        }
        lqw.orderByDesc(FocusObservation::getObsTime).orderByDesc(FocusObservation::getId);
        Page<FocusObservation> page = observationMapper.selectPage(pq.build(), lqw);
        Page<FocusObservationVo> voPage = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        voPage.setRecords(toVos(tenantId, page.getRecords()));
        return TableDataInfo.build(voPage);
    }

    @Override
    public FocusObservationVo queryDetail(Long id) {
        String tenantId = tenantId();
        FocusObservation observation = requireObservation(tenantId, id);
        requireAccessibleChild(tenantId, observation.getChildId());
        return toVos(tenantId, List.of(observation)).get(0);
    }

    // ==================== 新增 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FocusObservationVo add(FocusObservationBo bo) {
        if (bo == null) {
            throw new ServiceException("观察记录信息不能为空", 400);
        }
        String tenantId = tenantId();
        Long userId = currentUserId();
        FocusChild child = requireCollectibleChild(tenantId, bo.getChildId());
        Normalized n = normalize(tenantId, child.getId(), bo, null);
        Date now = new Date();
        FocusObservation observation = new FocusObservation();
        observation.setTenantId(tenantId);
        observation.setChildId(child.getId());
        observation.setScene(n.scene);
        observation.setTags(n.tags);
        observation.setContent(n.content);
        observation.setObsTime(n.obsTime);
        observation.setSessionId(n.sessionId);
        observation.setRecorderId(userId);
        observation.setDataSource(n.dataSource);
        observation.setRemark(n.remark);
        observation.setDelFlag(FocusConstants.DEL_FLAG_NORMAL);
        observation.setCreateBy(userId);
        observation.setCreateTime(now);
        observation.setUpdateBy(userId);
        observation.setUpdateTime(now);
        observationMapper.insert(observation);
        audit(tenantId, "add", observation, null, snapshot(observation));
        return toVos(tenantId, List.of(observation)).get(0);
    }

    // ==================== 修改 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FocusObservationVo update(Long id, FocusObservationBo bo) {
        if (bo == null) {
            throw new ServiceException("观察记录信息不能为空", 400);
        }
        String tenantId = tenantId();
        Long userId = currentUserId();
        FocusObservation existing = requireObservation(tenantId, id);
        if (StrUtil.isNotBlank(existing.getMirrorFromType())) {
            throw new ServiceException("家庭/学校观察镜像记录只读，不可修改", 40904);
        }
        requireAccessibleChild(tenantId, existing.getChildId());
        consentGuard.check(existing.getChildId(), FocusConstants.CONSENT_SCOPE_ASSESS_TRAIN);
        if (bo.getChildId() != null && !Objects.equals(bo.getChildId(), existing.getChildId())) {
            throw new ServiceException("观察记录不可更换儿童", 400);
        }
        if (!Objects.equals(existing.getRecorderId(), userId)) {
            throw new ServiceException("仅记录人本人可修改观察记录", 403);
        }
        Date created = existing.getCreateTime();
        Date deadline = created == null ? null : new Date(created.getTime()
            + FocusConstants.OBS_EDIT_WINDOW_HOURS * 3600_000L);
        if (deadline == null || new Date().after(deadline)) {
            throw new ServiceException("观察记录超过 24 小时修改窗口，超时须走更正说明", 40904);
        }
        Normalized n = normalize(tenantId, existing.getChildId(), bo, existing);
        String before = snapshot(existing);
        Date now = new Date();
        int rows = observationMapper.update(null, Wrappers.<FocusObservation>lambdaUpdate()
            .eq(FocusObservation::getId, id)
            .eq(FocusObservation::getTenantId, tenantId)
            .eq(FocusObservation::getRecorderId, userId)
            .eq(FocusObservation::getDelFlag, FocusConstants.DEL_FLAG_NORMAL)
            .set(FocusObservation::getScene, n.scene)
            .set(FocusObservation::getTags, n.tags)
            .set(FocusObservation::getContent, n.content)
            .set(FocusObservation::getObsTime, n.obsTime)
            .set(FocusObservation::getSessionId, n.sessionId)
            .set(FocusObservation::getDataSource, n.dataSource)
            .set(FocusObservation::getRemark, n.remark)
            .set(FocusObservation::getUpdateBy, userId)
            .set(FocusObservation::getUpdateTime, now));
        if (rows == 0) {
            throw new ServiceException("观察记录状态已变化，请刷新后重试", 40904);
        }
        existing.setScene(n.scene);
        existing.setTags(n.tags);
        existing.setContent(n.content);
        existing.setObsTime(n.obsTime);
        existing.setSessionId(n.sessionId);
        existing.setDataSource(n.dataSource);
        existing.setRemark(n.remark);
        existing.setUpdateBy(userId);
        existing.setUpdateTime(now);
        audit(tenantId, "edit", existing, before, snapshot(existing));
        return toVos(tenantId, List.of(existing)).get(0);
    }

    // ==================== 删除 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void remove(Long id, String reason) {
        String tenantId = tenantId();
        Long userId = currentUserId();
        FocusObservation existing = requireObservation(tenantId, id);
        if (StrUtil.isNotBlank(existing.getMirrorFromType())) {
            throw new ServiceException("家庭/学校观察镜像记录只读，不可删除", 40904);
        }
        requireAccessibleChild(tenantId, existing.getChildId());
        consentGuard.check(existing.getChildId(), FocusConstants.CONSENT_SCOPE_ASSESS_TRAIN);
        if (!Objects.equals(existing.getRecorderId(), userId) && !scopeService.isAdmin()) {
            throw new ServiceException("仅记录人或管理员可删除观察记录", 403);
        }
        String text = StrUtil.trimToNull(reason);
        if (text == null) {
            throw new ServiceException("删除原因不能为空", 400);
        }
        if (text.length() > REASON_MAX) {
            throw new ServiceException("删除原因不能超过 200 字", 400);
        }
        goalQuantifyValidator.assertTextClean(text);
        String before = snapshot(existing);
        Date now = new Date();
        int rows = observationMapper.update(null, Wrappers.<FocusObservation>lambdaUpdate()
            .eq(FocusObservation::getId, id)
            .eq(FocusObservation::getTenantId, tenantId)
            .eq(FocusObservation::getDelFlag, FocusConstants.DEL_FLAG_NORMAL)
            .set(FocusObservation::getDelFlag, FocusConstants.DEL_FLAG_DELETED)
            .set(FocusObservation::getRemark, text)
            .set(FocusObservation::getUpdateBy, userId)
            .set(FocusObservation::getUpdateTime, now));
        if (rows == 0) {
            throw new ServiceException("观察记录不存在或已删除", 404);
        }
        existing.setDelFlag(FocusConstants.DEL_FLAG_DELETED);
        existing.setRemark(text);
        existing.setUpdateBy(userId);
        existing.setUpdateTime(now);
        String after = snapshot(existing) + " \"deleteReason\":\"" + text + "\"";
        audit(tenantId, "remove", existing, before, after);
    }

    // ==================== 规范化与校验 ====================

    private Normalized normalize(String tenantId, Long childId, FocusObservationBo bo, FocusObservation existing) {
        Normalized n = new Normalized();
        String scene = StrUtil.trimToNull(bo.getScene());
        if (scene == null && existing != null) {
            scene = existing.getScene();
        }
        if (scene == null || !SCENES.contains(scene)) {
            throw new ServiceException("场景不能为空且须为 1课堂 / 2训练 / 3家庭", 400);
        }
        n.scene = scene;

        List<String> tags = bo.getTags() == null && existing != null ? splitTags(existing.getTags()) : bo.getTags();
        if (CollUtil.isEmpty(tags)) {
            throw new ServiceException("请至少选择一个观察标签", 400);
        }
        LinkedHashSet<String> normalizedTags = new LinkedHashSet<>();
        for (String raw : tags) {
            String code = StrUtil.trimToNull(raw);
            if (code == null || !ALLOWED_TAGS.contains(code)) {
                throw new ServiceException("观察标签不合法（可选 1–6）", 400);
            }
            normalizedTags.add(code);
        }
        if (normalizedTags.size() > 6) {
            throw new ServiceException("观察标签最多选择 6 项", 400);
        }
        String joined = String.join(",", normalizedTags);
        if (joined.length() > 200) {
            throw new ServiceException("观察标签总长度超限", 400);
        }
        n.tags = joined;

        String content = bo.getContent() == null && existing != null ? existing.getContent()
            : StrUtil.trim(bo.getContent());
        if (StrUtil.isBlank(content)) {
            throw new ServiceException("观察描述不能为空", 400);
        }
        if (content.length() > CONTENT_MAX) {
            throw new ServiceException("观察描述不能超过 2000 字", 400);
        }
        n.content = content;

        String obsTimeRaw = bo.getObsTime() == null && existing != null ? null : bo.getObsTime();
        if (obsTimeRaw == null && existing == null) {
            throw new ServiceException("观察时间不能为空", 400);
        }
        n.obsTime = obsTimeRaw == null ? existing.getObsTime() : parseRequiredTime(obsTimeRaw, "观察时间");

        String sessionId = bo.getSessionId() == null && existing != null ? existing.getSessionId()
            : StrUtil.trimToNull(bo.getSessionId());
        n.sessionId = validateSession(tenantId, childId, sessionId);

        String dataSource = StrUtil.trimToNull(bo.getDataSource());
        if (dataSource == null) {
            dataSource = existing == null ? FocusConstants.OBS_DATA_SOURCE_PRO : existing.getDataSource();
        }
        if (!DATA_SOURCES.contains(dataSource)) {
            throw new ServiceException("数据来源不合法（1设备 2专业观察 3模拟数据）", 400);
        }
        if (FocusConstants.DATA_SOURCE_DEMO.equals(dataSource) && !demoEnabled) {
            throw FocusErrorCode.DEMO_DATA_FORBIDDEN.exception();
        }
        n.dataSource = dataSource;

        String remark = bo.getRemark() == null && existing != null ? existing.getRemark()
            : StrUtil.trimToNull(bo.getRemark());
        if (remark != null && remark.length() > REMARK_MAX) {
            throw new ServiceException("备注不能超过 500 字", 400);
        }
        n.remark = remark;
        goalQuantifyValidator.assertTextClean(n.content, n.remark);
        return n;
    }

    private String validateSession(String tenantId, Long childId, String sessionId) {
        if (sessionId == null) {
            return null;
        }
        if (sessionId.length() > 64) {
            throw new ServiceException("关联场次ID不能超过 64 字符", 400);
        }
        FocusTrainingSession session = sessionMapper.selectOne(Wrappers.<FocusTrainingSession>lambdaQuery()
            .eq(FocusTrainingSession::getTenantId, tenantId)
            .eq(FocusTrainingSession::getSessionId, sessionId)
            .last("limit 1"));
        if (session == null || !Objects.equals(session.getChildId(), childId)) {
            throw new ServiceException("关联训练场次不存在或不属于该儿童", 400);
        }
        return sessionId;
    }

    // ==================== 数据范围与视图 ====================

    private FocusChild requireAccessibleChild(String tenantId, Long childId) {
        FocusChild child = childId == null ? null : childMapper.selectOne(Wrappers.<FocusChild>lambdaQuery()
            .eq(FocusChild::getTenantId, tenantId)
            .eq(FocusChild::getId, childId)
            .eq(FocusChild::getDelFlag, FocusConstants.DEL_FLAG_NORMAL));
        if (child == null) {
            scopeService.recordDenied(childId, "儿童档案不存在或跨租户访问被拒绝");
            throw new ServiceException("儿童档案不存在", 404);
        }
        scopeService.assertAccess(child);
        return child;
    }

    private FocusChild requireCollectibleChild(String tenantId, Long childId) {
        if (childId == null) {
            throw new ServiceException("儿童不能为空", 400);
        }
        FocusChild child = requireAccessibleChild(tenantId, childId);
        if (!"1".equals(child.getStatus())) {
            throw new ServiceException("仅「在训」儿童可新增观察记录", 40904);
        }
        consentGuard.check(child.getId(), FocusConstants.CONSENT_SCOPE_ASSESS_TRAIN);
        return child;
    }

    private FocusObservation requireObservation(String tenantId, Long id) {
        FocusObservation observation = id == null ? null : observationMapper.selectOne(
            Wrappers.<FocusObservation>lambdaQuery()
                .eq(FocusObservation::getTenantId, tenantId)
                .eq(FocusObservation::getId, id));
        if (observation == null) {
            throw new ServiceException("观察记录不存在", 404);
        }
        return observation;
    }

    private List<FocusObservationVo> toVos(String tenantId, List<FocusObservation> observations) {
        if (CollUtil.isEmpty(observations)) {
            return new ArrayList<>();
        }
        Set<Long> childIds = observations.stream().map(FocusObservation::getChildId).filter(Objects::nonNull)
            .collect(Collectors.toCollection(LinkedHashSet::new));
        Set<Long> recorderIds = observations.stream().map(FocusObservation::getRecorderId).filter(Objects::nonNull)
            .collect(Collectors.toCollection(LinkedHashSet::new));
        Set<String> sessionIds = observations.stream().map(FocusObservation::getSessionId)
            .filter(StrUtil::isNotBlank).collect(Collectors.toCollection(LinkedHashSet::new));

        Map<Long, FocusChild> children = new HashMap<>();
        if (!childIds.isEmpty()) {
            for (FocusChild c : childMapper.selectList(Wrappers.<FocusChild>lambdaQuery()
                .eq(FocusChild::getTenantId, tenantId).in(FocusChild::getId, childIds))) {
                children.put(c.getId(), c);
            }
        }
        Map<Long, String> recorderNames = userNames(tenantId, recorderIds);
        Map<String, FocusTrainingSession> sessions = new HashMap<>();
        if (!sessionIds.isEmpty()) {
            for (FocusTrainingSession s : sessionMapper.selectList(Wrappers.<FocusTrainingSession>lambdaQuery()
                .eq(FocusTrainingSession::getTenantId, tenantId).in(FocusTrainingSession::getSessionId, sessionIds))) {
                sessions.put(s.getSessionId(), s);
            }
        }
        Long currentUserId = currentUserId();
        Date now = new Date();
        List<FocusObservationVo> result = new ArrayList<>();
        for (FocusObservation o : observations) {
            FocusObservationVo vo = new FocusObservationVo();
            BeanUtil.copyProperties(o, vo, "tags", "delFlag");
            FocusChild child = children.get(o.getChildId());
            if (child != null) {
                vo.setChildNo(child.getChildNo());
                vo.setChildName(child.getName());
            }
            vo.setTags(splitTags(o.getTags()));
            vo.setRecorderName(recorderNames.get(o.getRecorderId()));
            FocusTrainingSession session = o.getSessionId() == null ? null : sessions.get(o.getSessionId());
            if (session != null) {
                vo.setSessionStatus(session.getStatus());
                vo.setSessionStartTime(session.getStartTime());
            }
            Date deadline = o.getCreateTime() == null ? null : new Date(o.getCreateTime().getTime()
                + FocusConstants.OBS_EDIT_WINDOW_HOURS * 3600_000L);
            vo.setMirrorFromType(o.getMirrorFromType());
            vo.setMirrorFromId(o.getMirrorFromId());
            vo.setMirrorReadonly(StrUtil.isNotBlank(o.getMirrorFromType()));
            vo.setDataSourceLabel(dataSourceLabel(o));
            vo.setEditable(StrUtil.isBlank(o.getMirrorFromType()) && Objects.equals(o.getRecorderId(), currentUserId)
                && deadline != null && !now.after(deadline));
            result.add(vo);
        }
        return result;
    }

    private String dataSourceLabel(FocusObservation o) {
        if ("4".equals(o.getMirrorFromType()) || "4".equals(o.getDataSource())) {
            return "家庭";
        }
        if ("5".equals(o.getMirrorFromType()) || "5".equals(o.getDataSource())) {
            return "学校";
        }
        if (FocusConstants.OBS_DATA_SOURCE_DEVICE.equals(o.getDataSource())) {
            return "设备采集";
        }
        if (FocusConstants.OBS_DATA_SOURCE_PRO.equals(o.getDataSource())) {
            return "专业观察";
        }
        if ("3".equals(o.getDataSource())) {
            return "模拟数据";
        }
        return o.getDataSource();
    }

    private Map<Long, String> userNames(String tenantId, Collection<Long> userIds) {
        Map<Long, String> map = new HashMap<>();
        if (userIds == null || userIds.isEmpty()) {
            return map;
        }
        String in = userIds.stream().map(id -> "?").collect(Collectors.joining(","));
        List<Object> args = new ArrayList<>();
        args.add(tenantId);
        args.addAll(userIds);
        jdbcTemplate.query("select user_id, nick_name, user_name from sys_user where tenant_id = ? "
            + "and user_id in (" + in + ")", rs -> {
                String nick = rs.getString("nick_name");
                map.put(rs.getLong("user_id"), StrUtil.isNotBlank(nick) ? nick : rs.getString("user_name"));
            }, args.toArray());
        return map;
    }

    private void audit(String tenantId, String action, FocusObservation o, String before, String after) {
        auditRecorder.record(tenantId, "observation", action, "observation", String.valueOf(o.getId()),
            StrUtil.subPre(StrUtil.maxLength(o.getContent(), 20), 100),
            before == null ? null : StrUtil.subPre(before, AUDIT_JSON_MAX),
            after == null ? null : StrUtil.subPre(after, AUDIT_JSON_MAX), "1", null);
    }

    private String snapshot(FocusObservation o) {
        return JSONUtil.toJsonStr(Map.of(
            "childId", o.getChildId() == null ? "" : o.getChildId(),
            "scene", StrUtil.nullToEmpty(o.getScene()),
            "tags", StrUtil.nullToEmpty(o.getTags()),
            "content", StrUtil.nullToEmpty(o.getContent()),
            "obsTime", o.getObsTime() == null ? "" : o.getObsTime().getTime(),
            "sessionId", StrUtil.nullToEmpty(o.getSessionId()),
            "dataSource", StrUtil.nullToEmpty(o.getDataSource())));
    }

    // ==================== 工具 ====================

    private TableDataInfo<FocusObservationVo> emptyPage(PageQuery pq) {
        Page<FocusObservationVo> page = new Page<>(pq.getPageNum(), pq.getPageSize(), 0);
        page.setRecords(new ArrayList<>());
        return TableDataInfo.build(page);
    }

    private List<String> splitTags(String raw) {
        if (StrUtil.isBlank(raw)) {
            return new ArrayList<>();
        }
        return Arrays.stream(raw.split(",")).map(String::trim).filter(StrUtil::isNotBlank)
            .collect(Collectors.toList());
    }

    private String normalizeFilterTag(String tag) {
        String tg = StrUtil.trimToNull(tag);
        if (tg != null && !ALLOWED_TAGS.contains(tg)) {
            throw new ServiceException("观察标签不合法（可选 1–6）", 400);
        }
        return tg;
    }

    private Date parseRequiredTime(String raw, String field) {
        String text = StrUtil.trimToNull(raw);
        if (text == null) {
            throw new ServiceException(field + "不能为空", 400);
        }
        try {
            LocalDateTime ldt;
            if (text.contains("T")) {
                ldt = LocalDateTime.parse(text, DateTimeFormatter.ISO_LOCAL_DATE_TIME);
            } else if (text.length() <= 16) {
                ldt = LocalDateTime.parse(text, TIME_SHORT);
            } else {
                ldt = LocalDateTime.parse(text, TIME_IN);
            }
            return Date.from(ldt.truncatedTo(ChronoUnit.SECONDS).atZone(ZoneId.systemDefault()).toInstant());
        } catch (DateTimeParseException e) {
            throw new ServiceException(field + "格式不合法（yyyy-MM-dd HH:mm:ss）", 400);
        }
    }

    private LocalDate parseDateOnly(String raw, String field) {
        String text = StrUtil.trimToNull(raw);
        if (text == null) {
            return null;
        }
        try {
            return LocalDate.parse(text, DateTimeFormatter.ISO_LOCAL_DATE);
        } catch (DateTimeParseException e) {
            throw new ServiceException(field + "格式不合法（yyyy-MM-dd）", 400);
        }
    }

    private Date startOfDay(LocalDate date) {
        return Date.from(date.atStartOfDay(ZoneId.systemDefault()).toInstant());
    }

    private Date startOfNextDay(LocalDate date) {
        return Date.from(date.plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant());
    }

    private String tenantId() {
        String tenantId = TenantHelper.getTenantId();
        if (StrUtil.isBlank(tenantId)) {
            throw new ServiceException("租户上下文缺失", 403);
        }
        return tenantId;
    }

    private Long currentUserId() {
        Long userId = LoginHelper.getUserId();
        if (userId == null) {
            throw new ServiceException("登录用户缺失", 401);
        }
        return userId;
    }

    private static final class Normalized {
        private String scene;
        private String tags;
        private String content;
        private Date obsTime;
        private String sessionId;
        private String dataSource;
        private String remark;
    }
}