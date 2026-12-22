package org.dromara.focus.service.impl;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.focus.constant.FocusConstants;
import org.dromara.focus.constant.FocusErrorCode;
import org.dromara.focus.domain.FocusChild;
import org.dromara.focus.domain.FocusRescueRecord;
import org.dromara.focus.domain.FocusServiceLog;
import org.dromara.focus.domain.bo.FocusServiceLogBo;
import org.dromara.focus.domain.service.ChildScopeService;
import org.dromara.focus.domain.vo.FocusServiceLogVo;
import org.dromara.focus.domain.vo.FocusServiceSummaryVo;
import org.dromara.focus.mapper.FocusChildMapper;
import org.dromara.focus.mapper.FocusRescueRecordMapper;
import org.dromara.focus.mapper.FocusServiceLogMapper;
import org.dromara.focus.service.AuditRecorder;
import org.dromara.focus.service.IFocusServiceLogService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 救助服务记录服务实现（F9.2 / T23）。
 *
 * <p>服务记录必须挂在已备案（2）或服务中（3）的救助记录下；首次录入服务记录时救助状态自动由
 * 已备案推进为服务中；监护人确认后不可再修改，确认动作单独留痕。</p>
 *
 * @author aiep-focus
 */
@Service
@RequiredArgsConstructor
public class FocusServiceLogServiceImpl implements IFocusServiceLogService {

    private static final int AUDIT_JSON_MAX = 2000;
    private static final Set<String> ADDABLE_RESCUE_STATUS = Set.of(
        FocusConstants.RESCUE_STATUS_FILED, FocusConstants.RESCUE_STATUS_SERVING);

    private final FocusServiceLogMapper logMapper;
    private final FocusRescueRecordMapper rescueMapper;
    private final FocusChildMapper childMapper;
    private final ChildScopeService scopeService;
    private final AuditRecorder auditRecorder;
    private final JdbcTemplate jdbcTemplate;

    @Override
    public TableDataInfo<FocusServiceLogVo> queryPageList(FocusServiceLogBo bo, PageQuery pageQuery) {
        FocusServiceLogBo q = bo == null ? new FocusServiceLogBo() : bo;
        PageQuery pq = pageQuery == null ? new PageQuery(1, 10) : pageQuery;
        String tenantId = tenantId();
        List<Long> visible = scopeService.listVisibleChildIds();
        if (visible != null && visible.isEmpty()) {
            return emptyPage(pq);
        }
        if (q.getFrom() != null && q.getTo() != null && q.getFrom().isAfter(q.getTo())) {
            throw FocusErrorCode.TIME_RANGE_INVALID.exception("开始日期不能晚于结束日期");
        }
        List<Long> childFilter = null;
        if (q.getChildId() != null) {
            childFilter = new ArrayList<>();
            childFilter.add(q.getChildId());
        }
        if (q.getRescueId() != null) {
            FocusRescueRecord r = rescueMapper.selectOne(Wrappers.<FocusRescueRecord>lambdaQuery()
                .eq(FocusRescueRecord::getTenantId, tenantId).eq(FocusRescueRecord::getId, q.getRescueId()));
            if (r == null) {
                return emptyPage(pq);
            }
            if (childFilter == null) {
                childFilter = new ArrayList<>();
                childFilter.add(r.getChildId());
            } else {
                childFilter.retainAll(List.of(r.getChildId()));
            }
        }
        if (StrUtil.isNotBlank(q.getChildName())) {
            List<FocusChild> children = childMapper.selectList(Wrappers.<FocusChild>lambdaQuery()
                .select(FocusChild::getId).like(FocusChild::getName, q.getChildName().trim()));
            Set<Long> ids = children.stream().map(FocusChild::getId).collect(Collectors.toSet());
            if (ids.isEmpty()) {
                return emptyPage(pq);
            }
            if (childFilter == null) {
                childFilter = new ArrayList<>(ids);
            } else {
                childFilter.retainAll(ids);
            }
        }
        if (visible != null) {
            if (childFilter == null) {
                childFilter = new ArrayList<>(visible);
            } else {
                childFilter.retainAll(visible);
            }
        }
        if (childFilter != null && childFilter.isEmpty()) {
            return emptyPage(pq);
        }
        LambdaQueryWrapper<FocusServiceLog> lqw = Wrappers.lambdaQuery();
        lqw.eq(FocusServiceLog::getTenantId, tenantId)
            .eq(q.getRescueId() != null, FocusServiceLog::getRescueId, q.getRescueId())
            .in(childFilter != null, FocusServiceLog::getChildId, childFilter)
            .eq(StrUtil.isNotBlank(q.getGuardianConfirmed()), FocusServiceLog::getGuardianConfirmed,
                q.getGuardianConfirmed())
            .ge(q.getFrom() != null, FocusServiceLog::getServiceDate, q.getFrom())
            .le(q.getTo() != null, FocusServiceLog::getServiceDate, q.getTo())
            .like(StrUtil.isNotBlank(q.getServiceItem()), FocusServiceLog::getServiceItem,
                StrUtil.trim(q.getServiceItem()))
            .orderByDesc(FocusServiceLog::getServiceDate)
            .orderByDesc(FocusServiceLog::getId);
        Page<FocusServiceLog> page = logMapper.selectPage(pq.build(), lqw);
        Map<Long, FocusRescueRecord> rescueMap = loadRescues(page.getRecords());
        Map<Long, FocusChild> childMap = loadChildren(page.getRecords());
        Map<Long, String> userMap = loadUserNames(page.getRecords());
        List<FocusServiceLogVo> vos = page.getRecords().stream()
            .map(r -> toVo(r, rescueMap.get(r.getRescueId()), childMap.get(r.getChildId()),
                userMap.get(r.getImplementerId())))
            .collect(Collectors.toList());
        Page<FocusServiceLogVo> voPage = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        voPage.setRecords(vos);
        return TableDataInfo.build(voPage);
    }

    @Override
    public FocusServiceLogVo queryById(Long id) {
        String tenantId = tenantId();
        FocusServiceLog log = requireLog(tenantId, id);
        FocusChild child = requireChild(tenantId, log.getChildId());
        scopeService.assertAccess(child);
        FocusRescueRecord r = rescueMapper.selectOne(Wrappers.<FocusRescueRecord>lambdaQuery()
            .eq(FocusRescueRecord::getTenantId, tenantId).eq(FocusRescueRecord::getId, log.getRescueId()));
        Map<Long, String> userMap = loadUserNames(List.of(log));
        return toVo(log, r, child, userMap.get(log.getImplementerId()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long add(FocusServiceLogBo bo) {
        if (bo == null) {
            throw new ServiceException("服务记录不能为空", 400);
        }
        String tenantId = tenantId();
        FocusRescueRecord rescue = requireRescue(tenantId, bo.getRescueId());
        FocusChild child = requireChild(tenantId, rescue.getChildId());
        scopeService.assertAccess(child);
        if (!ADDABLE_RESCUE_STATUS.contains(rescue.getStatus())) {
            throw FocusErrorCode.STATE_NOT_ALLOWED.exception("仅已备案或服务中的救助对象可登记服务记录");
        }
        Validated v = validate(bo);
        FocusServiceLog entity = new FocusServiceLog();
        entity.setTenantId(tenantId);
        entity.setRescueId(rescue.getId());
        entity.setChildId(rescue.getChildId());
        entity.setServiceDate(v.serviceDate);
        entity.setServiceItem(v.serviceItem);
        entity.setDurationMin(v.durationMin);
        entity.setImplementerId(v.implementerId);
        entity.setGuardianConfirmed("0");
        entity.setRemark(v.remark);
        entity.setDelFlag("0");
        logMapper.insert(entity);

        if (FocusConstants.RESCUE_STATUS_FILED.equals(rescue.getStatus())) {
            rescueMapper.update(null, Wrappers.<FocusRescueRecord>lambdaUpdate()
                .eq(FocusRescueRecord::getTenantId, tenantId)
                .eq(FocusRescueRecord::getId, rescue.getId())
                .eq(FocusRescueRecord::getStatus, FocusConstants.RESCUE_STATUS_FILED)
                .set(FocusRescueRecord::getStatus, FocusConstants.RESCUE_STATUS_SERVING)
                .set(FocusRescueRecord::getUpdateTime, new Date()));
        }
        Map<String, Object> after = snapshot(entity);
        after.put("rescueNo", rescue.getRescueNo());
        after.put("childId", child.getId());
        after.put("childName", child.getName());
        auditRecorder.record(tenantId, "serviceLog", "add", "serviceLog", String.valueOf(entity.getId()),
            rescue.getRescueNo(), null, truncate(JSONUtil.toJsonStr(after)), "1", null);
        return entity.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void edit(FocusServiceLogBo bo) {
        if (bo == null || bo.getId() == null) {
            throw new ServiceException("服务记录ID不能为空", 400);
        }
        String tenantId = tenantId();
        FocusServiceLog record = requireLog(tenantId, bo.getId());
        FocusChild child = requireChild(tenantId, record.getChildId());
        scopeService.assertAccess(child);
        if ("1".equals(record.getGuardianConfirmed())) {
            throw FocusErrorCode.STATE_NOT_ALLOWED.exception("监护人已确认的服务记录不可修改");
        }
        if (bo.getRescueId() != null && !Objects.equals(bo.getRescueId(), record.getRescueId())) {
            throw new ServiceException("不允许修改关联救助记录", 400);
        }
        if (bo.getChildId() != null && !Objects.equals(bo.getChildId(), record.getChildId())) {
            throw new ServiceException("不允许修改关联儿童", 400);
        }
        FocusServiceLogBo merged = new FocusServiceLogBo();
        merged.setServiceDate(bo.getServiceDate() != null ? bo.getServiceDate() : record.getServiceDate());
        merged.setServiceItem(bo.getServiceItem() != null ? bo.getServiceItem() : record.getServiceItem());
        merged.setDurationMin(bo.getDurationMin() != null ? bo.getDurationMin() : record.getDurationMin());
        merged.setImplementerId(bo.getImplementerId() != null ? bo.getImplementerId() : record.getImplementerId());
        merged.setRemark(bo.getRemark() != null ? bo.getRemark() : record.getRemark());
        Validated v = validate(merged);
        Map<String, Object> before = snapshot(record);
        record.setServiceDate(v.serviceDate);
        record.setServiceItem(v.serviceItem);
        record.setDurationMin(v.durationMin);
        record.setImplementerId(v.implementerId);
        record.setRemark(v.remark);
        logMapper.updateById(record);
        auditRecorder.record(tenantId, "serviceLog", "edit", "serviceLog", String.valueOf(record.getId()),
            null, truncate(JSONUtil.toJsonStr(before)), truncate(JSONUtil.toJsonStr(snapshot(record))), "1", null);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FocusServiceLogVo confirm(Long id) {
        String tenantId = tenantId();
        FocusServiceLog record = requireLog(tenantId, id);
        FocusChild child = requireChild(tenantId, record.getChildId());
        scopeService.assertAccess(child);
        if ("1".equals(record.getGuardianConfirmed())) {
            throw FocusErrorCode.STATE_NOT_ALLOWED.exception("该服务记录已由监护人确认，请勿重复确认");
        }
        Map<String, Object> before = snapshot(record);
        record.setGuardianConfirmed("1");
        record.setConfirmTime(new Date());
        logMapper.updateById(record);
        FocusRescueRecord r = rescueMapper.selectOne(Wrappers.<FocusRescueRecord>lambdaQuery()
            .eq(FocusRescueRecord::getTenantId, tenantId).eq(FocusRescueRecord::getId, record.getRescueId()));
        auditRecorder.record(tenantId, "serviceLog", "confirm", "serviceLog", String.valueOf(record.getId()),
            r == null ? null : r.getRescueNo(), truncate(JSONUtil.toJsonStr(before)),
            truncate(JSONUtil.toJsonStr(snapshot(record))), "1", null);
        Map<Long, String> userMap = loadUserNames(List.of(record));
        return toVo(record, r, child, userMap.get(record.getImplementerId()));
    }

    @Override
    public FocusServiceSummaryVo querySummary(Long rescueId, String period) {
        String tenantId = tenantId();
        FocusRescueRecord rescue = requireRescue(tenantId, rescueId);
        FocusChild child = requireChild(tenantId, rescue.getChildId());
        scopeService.assertAccess(child);
        String p = StrUtil.isBlank(period) ? YearMonth.now().format(DateTimeFormatter.ofPattern("yyyyMM"))
            : period.trim();
        YearMonth ym = parsePeriod(p);
        LocalDate from = ym.atDay(1);
        LocalDate to = ym.atEndOfMonth();
        Map<String, Object> row = jdbcTemplate.queryForMap(
            "select count(*) as cnt, coalesce(sum(duration_min), 0) as mins, "
                + "coalesce(sum(case when guardian_confirmed = '1' then 1 else 0 end), 0) as confirmed, "
                + "coalesce(sum(case when guardian_confirmed = '0' then 1 else 0 end), 0) as unconfirmed "
                + "from focus_service_log where tenant_id = ? and rescue_id = ? and del_flag = '0' "
                + "and service_date between ? and ?", tenantId, rescueId, from, to);
        FocusServiceSummaryVo vo = new FocusServiceSummaryVo();
        vo.setPeriod(p);
        vo.setServiceCount(intVal(row.get("cnt")));
        vo.setTotalMinutes(intVal(row.get("mins")));
        vo.setConfirmedCount(intVal(row.get("confirmed")));
        vo.setUnconfirmedCount(intVal(row.get("unconfirmed")));
        return vo;
    }

    // ==================== 内部 ====================

    private Validated validate(FocusServiceLogBo bo) {
        if (bo.getServiceDate() == null) {
            throw new ServiceException("服务日期不能为空", 400);
        }
        if (bo.getServiceDate().isAfter(LocalDate.now())) {
            throw new ServiceException("服务日期不能晚于今天", 400);
        }
        String item = StrUtil.trimToNull(bo.getServiceItem());
        if (item == null) {
            throw new ServiceException("服务项目不能为空", 400);
        }
        if (item.length() > 100) {
            throw new ServiceException("服务项目不能超过 100 字", 400);
        }
        if (bo.getDurationMin() == null) {
            throw new ServiceException("服务时长不能为空", 400);
        }
        if (bo.getDurationMin() < 1 || bo.getDurationMin() > 480) {
            throw new ServiceException("服务时长应在 1–480 分钟之间", 400);
        }
        Long implementerId = bo.getImplementerId() == null ? LoginHelper.getUserId() : bo.getImplementerId();
        String remark = StrUtil.trimToNull(bo.getRemark());
        if (remark != null && remark.length() > 500) {
            throw new ServiceException("备注不能超过 500 字", 400);
        }
        return new Validated(bo.getServiceDate(), item, bo.getDurationMin(), implementerId, remark);
    }

    private FocusServiceLog requireLog(String tenantId, Long id) {
        if (id == null) {
            throw new ServiceException("服务记录ID不能为空", 400);
        }
        FocusServiceLog l = logMapper.selectOne(Wrappers.<FocusServiceLog>lambdaQuery()
            .eq(FocusServiceLog::getTenantId, tenantId).eq(FocusServiceLog::getId, id));
        if (l == null) {
            throw new ServiceException("服务记录不存在", 404);
        }
        return l;
    }

    private FocusRescueRecord requireRescue(String tenantId, Long id) {
        if (id == null) {
            throw new ServiceException("救助记录不能为空", 400);
        }
        FocusRescueRecord r = rescueMapper.selectOne(Wrappers.<FocusRescueRecord>lambdaQuery()
            .eq(FocusRescueRecord::getTenantId, tenantId).eq(FocusRescueRecord::getId, id));
        if (r == null) {
            throw new ServiceException("救助记录不存在", 404);
        }
        return r;
    }

    private FocusChild requireChild(String tenantId, Long childId) {
        FocusChild c = childMapper.selectOne(Wrappers.<FocusChild>lambdaQuery()
            .eq(FocusChild::getTenantId, tenantId).eq(FocusChild::getId, childId));
        if (c == null) {
            throw new ServiceException("儿童不存在", 404);
        }
        return c;
    }

    private Map<Long, FocusRescueRecord> loadRescues(List<FocusServiceLog> rows) {
        Set<Long> ids = rows.stream().map(FocusServiceLog::getRescueId).filter(Objects::nonNull)
            .collect(Collectors.toSet());
        if (ids.isEmpty()) {
            return Map.of();
        }
        return rescueMapper.selectList(Wrappers.<FocusRescueRecord>lambdaQuery().in(FocusRescueRecord::getId, ids))
            .stream().collect(Collectors.toMap(FocusRescueRecord::getId, r -> r));
    }

    private Map<Long, FocusChild> loadChildren(List<FocusServiceLog> rows) {
        Set<Long> ids = rows.stream().map(FocusServiceLog::getChildId).filter(Objects::nonNull)
            .collect(Collectors.toSet());
        if (ids.isEmpty()) {
            return Map.of();
        }
        return childMapper.selectList(Wrappers.<FocusChild>lambdaQuery().in(FocusChild::getId, ids))
            .stream().collect(Collectors.toMap(FocusChild::getId, c -> c));
    }

    private Map<Long, String> loadUserNames(List<FocusServiceLog> rows) {
        Set<Long> ids = rows.stream().map(FocusServiceLog::getImplementerId).filter(Objects::nonNull)
            .collect(Collectors.toSet());
        if (ids.isEmpty()) {
            return Map.of();
        }
        String marks = ids.stream().map(id -> "?").collect(Collectors.joining(","));
        Map<Long, String> map = new LinkedHashMap<>();
        jdbcTemplate.query("select user_id, coalesce(nullif(nick_name, ''), user_name) as name "
                + "from sys_user where user_id in (" + marks + ")",
            rs -> {
                map.put(rs.getLong(1), rs.getString(2));
            }, ids.toArray());
        return map;
    }

    private FocusServiceLogVo toVo(FocusServiceLog l, FocusRescueRecord rescue, FocusChild child, String implementer) {
        FocusServiceLogVo vo = new FocusServiceLogVo();
        vo.setId(l.getId());
        vo.setRescueId(l.getRescueId());
        vo.setRescueNo(rescue == null ? null : rescue.getRescueNo());
        vo.setChildId(l.getChildId());
        vo.setChildNo(child == null ? null : child.getChildNo());
        vo.setChildName(child == null ? null : child.getName());
        vo.setServiceDate(l.getServiceDate());
        vo.setServiceItem(l.getServiceItem());
        vo.setDurationMin(l.getDurationMin());
        vo.setImplementerId(l.getImplementerId());
        vo.setImplementerName(implementer);
        vo.setGuardianConfirmed(l.getGuardianConfirmed());
        vo.setConfirmTime(l.getConfirmTime());
        vo.setRemark(l.getRemark());
        vo.setCreateTime(l.getCreateTime());
        return vo;
    }

    private YearMonth parsePeriod(String p) {
        try {
            return YearMonth.parse(p, DateTimeFormatter.ofPattern("yyyyMM"));
        } catch (DateTimeParseException e) {
            throw new ServiceException("结算周期格式应为 YYYYMM", 400);
        }
    }

    private int intVal(Object o) {
        return o == null ? 0 : ((Number) o).intValue();
    }

    private Map<String, Object> snapshot(FocusServiceLog l) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("rescueId", l.getRescueId());
        m.put("childId", l.getChildId());
        m.put("serviceDate", l.getServiceDate() == null ? null : l.getServiceDate().toString());
        m.put("serviceItem", l.getServiceItem());
        m.put("durationMin", l.getDurationMin());
        m.put("implementerId", l.getImplementerId());
        m.put("guardianConfirmed", l.getGuardianConfirmed());
        return m;
    }

    private String truncate(String json) {
        return StrUtil.sub(json, 0, AUDIT_JSON_MAX);
    }

    private String tenantId() {
        return LoginHelper.getTenantId();
    }

    private <T> TableDataInfo<T> emptyPage(PageQuery pq) {
        PageQuery p = pq == null ? new PageQuery(1, 10) : pq;
        Page<T> page = new Page<>(p.getPageNum() == null ? 1 : p.getPageNum(),
            p.getPageSize() == null ? 10 : p.getPageSize(), 0);
        page.setRecords(List.of());
        return TableDataInfo.build(page);
    }

    private record Validated(LocalDate serviceDate, String serviceItem, Integer durationMin, Long implementerId,
                             String remark) {
    }
}