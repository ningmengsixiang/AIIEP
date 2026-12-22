package org.dromara.focus.service.impl;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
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
import org.dromara.focus.domain.FocusSettlement;
import org.dromara.focus.domain.bo.FocusSettlementBo;
import org.dromara.focus.domain.service.ChildScopeService;
import org.dromara.focus.domain.vo.FocusSettlementVo;
import org.dromara.focus.mapper.FocusChildMapper;
import org.dromara.focus.mapper.FocusRescueRecordMapper;
import org.dromara.focus.mapper.FocusSettlementMapper;
import org.dromara.focus.service.AuditRecorder;
import org.dromara.focus.service.BizNoGenerator;
import org.dromara.focus.service.IFocusSettlementService;
import org.dromara.system.service.ISysConfigService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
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
 * 月度救助结算服务实现（F9.3 / T23）。
 *
 * <p>按救助对象 + 结算周期汇总当月服务记录生成月度结算单（同一救助对象同周期唯一），
 * 确认后救助状态推进为已结算；系统只做结算单与监护人确认，不做支付。</p>
 *
 * @author aiep-focus
 */
@Service
@RequiredArgsConstructor
public class FocusSettlementServiceImpl implements IFocusSettlementService {

    private static final int AUDIT_JSON_MAX = 2000;
    private static final Set<String> GENERATABLE_RESCUE_STATUS = Set.of("2", "3", "4", "5", "6");

    private final FocusSettlementMapper settlementMapper;
    private final FocusRescueRecordMapper rescueMapper;
    private final FocusChildMapper childMapper;
    private final ChildScopeService scopeService;
    private final AuditRecorder auditRecorder;
    private final BizNoGenerator bizNoGenerator;
    private final ISysConfigService sysConfigService;
    private final JdbcTemplate jdbcTemplate;

    @Override
    public TableDataInfo<FocusSettlementVo> queryPageList(FocusSettlementBo bo, PageQuery pageQuery) {
        FocusSettlementBo q = bo == null ? new FocusSettlementBo() : bo;
        PageQuery pq = pageQuery == null ? new PageQuery(1, 10) : pageQuery;
        String tenantId = tenantId();
        List<Long> visible = scopeService.listVisibleChildIds();
        if (visible != null && visible.isEmpty()) {
            return emptyPage(pq);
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
        LambdaQueryWrapper<FocusSettlement> lqw = Wrappers.lambdaQuery();
        lqw.eq(FocusSettlement::getTenantId, tenantId)
            .eq(q.getRescueId() != null, FocusSettlement::getRescueId, q.getRescueId())
            .in(childFilter != null, FocusSettlement::getChildId, childFilter)
            .eq(StrUtil.isNotBlank(q.getPeriod()), FocusSettlement::getPeriod, StrUtil.trim(q.getPeriod()))
            .eq(StrUtil.isNotBlank(q.getStatus()), FocusSettlement::getStatus, q.getStatus())
            .orderByDesc(FocusSettlement::getPeriod)
            .orderByDesc(FocusSettlement::getId);
        Page<FocusSettlement> page = settlementMapper.selectPage(pq.build(), lqw);
        Map<Long, FocusRescueRecord> rescueMap = loadRescues(page.getRecords());
        Map<Long, FocusChild> childMap = loadChildren(page.getRecords());
        List<FocusSettlementVo> vos = page.getRecords().stream()
            .map(s -> toVo(s, rescueMap.get(s.getRescueId()), childMap.get(s.getChildId())))
            .collect(Collectors.toList());
        Page<FocusSettlementVo> voPage = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        voPage.setRecords(vos);
        return TableDataInfo.build(voPage);
    }

    @Override
    public FocusSettlementVo queryById(Long id) {
        String tenantId = tenantId();
        FocusSettlement s = requireSettlement(tenantId, id);
        FocusChild child = requireChild(tenantId, s.getChildId());
        scopeService.assertAccess(child);
        FocusRescueRecord rescue = rescueMapper.selectOne(Wrappers.<FocusRescueRecord>lambdaQuery()
            .eq(FocusRescueRecord::getTenantId, tenantId).eq(FocusRescueRecord::getId, s.getRescueId()));
        return toVo(s, rescue, child);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long generate(FocusSettlementBo bo) {
        if (bo == null || bo.getRescueId() == null) {
            throw new ServiceException("救助记录不能为空", 400);
        }
        String tenantId = tenantId();
        FocusRescueRecord rescue = requireRescue(tenantId, bo.getRescueId());
        FocusChild child = requireChild(tenantId, rescue.getChildId());
        scopeService.assertAccess(child);
        if (!GENERATABLE_RESCUE_STATUS.contains(rescue.getStatus())) {
            throw FocusErrorCode.STATE_NOT_ALLOWED.exception("仅已备案及之后状态的救助对象可生成结算单");
        }
        String period = StrUtil.trimToNull(bo.getPeriod());
        if (period == null) {
            throw new ServiceException("结算周期不能为空", 400);
        }
        YearMonth ym = parsePeriod(period);
        LocalDate from = ym.atDay(1);
        LocalDate to = ym.atEndOfMonth();
        Map<String, Object> agg = jdbcTemplate.queryForMap(
            "select count(*) as cnt, coalesce(sum(duration_min), 0) as mins "
                + "from focus_service_log where tenant_id = ? and rescue_id = ? and del_flag = '0' "
                + "and service_date between ? and ?", tenantId, rescue.getId(), from, to);
        int count = intVal(agg.get("cnt"));
        int minutes = intVal(agg.get("mins"));
        if (count == 0) {
            throw new ServiceException("该周期暂无服务记录，无法生成结算单", FocusErrorCode.STATE_NOT_ALLOWED.getCode());
        }
        BigDecimal amount = resolveAmount(bo.getAmount());
        String remark = StrUtil.trimToNull(bo.getRemark());
        if (remark != null && remark.length() > 500) {
            throw new ServiceException("备注不能超过 500 字", 400);
        }

        FocusSettlement existing = settlementMapper.selectOne(Wrappers.<FocusSettlement>lambdaQuery()
            .eq(FocusSettlement::getTenantId, tenantId)
            .eq(FocusSettlement::getRescueId, rescue.getId())
            .eq(FocusSettlement::getPeriod, period));
        if (existing != null && !"2".equals(existing.getStatus())) {
            throw new ServiceException("该救助对象本月结算单已生成，请勿重复生成",
                FocusErrorCode.STATE_NOT_ALLOWED.getCode());
        }
        FocusSettlement entity;
        if (existing != null) {
            entity = existing;
            entity.setSettlementNo(bizNoGenerator.nextSettlementNo());
            entity.setChildId(rescue.getChildId());
            entity.setServiceCount(count);
            entity.setTotalMinutes(minutes);
            entity.setAmount(amount);
            entity.setStatus("0");
            entity.setConfirmTime(null);
            entity.setRemark(remark);
            settlementMapper.updateById(entity);
        } else {
            entity = new FocusSettlement();
            entity.setTenantId(tenantId);
            entity.setSettlementNo(bizNoGenerator.nextSettlementNo());
            entity.setRescueId(rescue.getId());
            entity.setChildId(rescue.getChildId());
            entity.setPeriod(period);
            entity.setServiceCount(count);
            entity.setTotalMinutes(minutes);
            entity.setAmount(amount);
            entity.setStatus("0");
            entity.setRemark(remark);
            entity.setDelFlag("0");
            settlementMapper.insert(entity);
        }
        if (FocusConstants.RESCUE_STATUS_FILED.equals(rescue.getStatus())
            || FocusConstants.RESCUE_STATUS_SERVING.equals(rescue.getStatus())) {
            rescueMapper.update(null, Wrappers.<FocusRescueRecord>lambdaUpdate()
                .eq(FocusRescueRecord::getTenantId, tenantId)
                .eq(FocusRescueRecord::getId, rescue.getId())
                .in(FocusRescueRecord::getStatus, FocusConstants.RESCUE_STATUS_FILED,
                    FocusConstants.RESCUE_STATUS_SERVING)
                .set(FocusRescueRecord::getStatus, FocusConstants.RESCUE_STATUS_SETTLING)
                .set(FocusRescueRecord::getUpdateTime, new Date()));
        }
        Map<String, Object> after = snapshot(entity);
        after.put("rescueNo", rescue.getRescueNo());
        after.put("childId", child.getId());
        after.put("childName", child.getName());
        after.put("amount", amount == null ? null : amount.toPlainString());
        auditRecorder.record(tenantId, "settlement", "generate", "settlement", String.valueOf(entity.getId()),
            entity.getSettlementNo(), null, truncate(JSONUtil.toJsonStr(after)), "1", null);
        return entity.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FocusSettlementVo confirm(Long id) {
        String tenantId = tenantId();
        FocusSettlement s = requireSettlement(tenantId, id);
        FocusChild child = requireChild(tenantId, s.getChildId());
        scopeService.assertAccess(child);
        if (!"0".equals(s.getStatus())) {
            throw FocusErrorCode.STATE_NOT_ALLOWED.exception("仅待确认状态的结算单可确认");
        }
        Map<String, Object> before = snapshot(s);
        s.setStatus("1");
        s.setConfirmTime(new Date());
        settlementMapper.updateById(s);
        FocusRescueRecord rescue = rescueMapper.selectOne(Wrappers.<FocusRescueRecord>lambdaQuery()
            .eq(FocusRescueRecord::getTenantId, tenantId).eq(FocusRescueRecord::getId, s.getRescueId()));
        rescueMapper.update(null, Wrappers.<FocusRescueRecord>lambdaUpdate()
            .eq(FocusRescueRecord::getTenantId, tenantId)
            .eq(FocusRescueRecord::getId, s.getRescueId())
            .in(FocusRescueRecord::getStatus, FocusConstants.RESCUE_STATUS_SERVING,
                FocusConstants.RESCUE_STATUS_SETTLING)
            .set(FocusRescueRecord::getStatus, FocusConstants.RESCUE_STATUS_SETTLED)
            .set(FocusRescueRecord::getUpdateTime, new Date()));
        auditRecorder.record(tenantId, "settlement", "confirm", "settlement", String.valueOf(s.getId()),
            s.getSettlementNo(), truncate(JSONUtil.toJsonStr(before)),
            truncate(JSONUtil.toJsonStr(snapshot(s))), "1", null);
        return toVo(s, rescue, child);
    }

    // ==================== 内部 ====================

    private BigDecimal resolveAmount(BigDecimal input) {
        BigDecimal amount;
        if (input != null) {
            amount = input;
        } else {
            String cfg = sysConfigService.selectConfigByKey(FocusConstants.CONFIG_RESCUE_MONTHLY_AMOUNT);
            try {
                amount = StrUtil.isBlank(cfg) ? BigDecimal.ZERO : new BigDecimal(cfg.trim());
            } catch (Exception e) {
                amount = BigDecimal.ZERO;
            }
        }
        if (amount.compareTo(BigDecimal.ZERO) < 0) {
            throw new ServiceException("结算金额不能为负数", 400);
        }
        if (amount.compareTo(new BigDecimal("99999999.99")) > 0) {
            throw new ServiceException("结算金额超出上限", 400);
        }
        return amount.setScale(2, RoundingMode.HALF_UP);
    }

    private YearMonth parsePeriod(String p) {
        try {
            return YearMonth.parse(p, DateTimeFormatter.ofPattern("yyyyMM"));
        } catch (DateTimeParseException e) {
            throw new ServiceException("结算周期格式应为 YYYYMM", 400);
        }
    }

    private FocusSettlement requireSettlement(String tenantId, Long id) {
        if (id == null) {
            throw new ServiceException("结算单ID不能为空", 400);
        }
        FocusSettlement s = settlementMapper.selectOne(Wrappers.<FocusSettlement>lambdaQuery()
            .eq(FocusSettlement::getTenantId, tenantId).eq(FocusSettlement::getId, id));
        if (s == null) {
            throw new ServiceException("结算单不存在", 404);
        }
        return s;
    }

    private FocusRescueRecord requireRescue(String tenantId, Long id) {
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

    private Map<Long, FocusRescueRecord> loadRescues(List<FocusSettlement> rows) {
        Set<Long> ids = rows.stream().map(FocusSettlement::getRescueId).filter(Objects::nonNull)
            .collect(Collectors.toSet());
        if (ids.isEmpty()) {
            return Map.of();
        }
        return rescueMapper.selectList(Wrappers.<FocusRescueRecord>lambdaQuery().in(FocusRescueRecord::getId, ids))
            .stream().collect(Collectors.toMap(FocusRescueRecord::getId, r -> r));
    }

    private Map<Long, FocusChild> loadChildren(List<FocusSettlement> rows) {
        Set<Long> ids = rows.stream().map(FocusSettlement::getChildId).filter(Objects::nonNull)
            .collect(Collectors.toSet());
        if (ids.isEmpty()) {
            return Map.of();
        }
        return childMapper.selectList(Wrappers.<FocusChild>lambdaQuery().in(FocusChild::getId, ids))
            .stream().collect(Collectors.toMap(FocusChild::getId, c -> c));
    }

    private FocusSettlementVo toVo(FocusSettlement s, FocusRescueRecord rescue, FocusChild child) {
        FocusSettlementVo vo = new FocusSettlementVo();
        vo.setId(s.getId());
        vo.setSettlementNo(s.getSettlementNo());
        vo.setRescueId(s.getRescueId());
        vo.setRescueNo(rescue == null ? null : rescue.getRescueNo());
        vo.setChildId(s.getChildId());
        vo.setChildNo(child == null ? null : child.getChildNo());
        vo.setChildName(child == null ? null : child.getName());
        vo.setPeriod(s.getPeriod());
        vo.setServiceCount(s.getServiceCount());
        vo.setTotalMinutes(s.getTotalMinutes());
        vo.setAmount(s.getAmount());
        vo.setStatus(s.getStatus());
        vo.setStatusLabel(switch (s.getStatus() == null ? "" : s.getStatus()) {
            case "0" -> "待确认";
            case "1" -> "已确认";
            case "2" -> "已作废";
            default -> s.getStatus();
        });
        vo.setUnconfirmedCount(unconfirmedCount(s));
        vo.setConfirmTime(s.getConfirmTime());
        vo.setRemark(s.getRemark());
        vo.setCreateTime(s.getCreateTime());
        return vo;
    }

    private Integer unconfirmedCount(FocusSettlement s) {
        if (StrUtil.isBlank(s.getPeriod()) || s.getRescueId() == null) {
            return 0;
        }
        try {
            YearMonth ym = parsePeriod(s.getPeriod());
            Integer n = jdbcTemplate.queryForObject(
                "select count(*) from focus_service_log where tenant_id = ? and rescue_id = ? and del_flag = '0' "
                    + "and guardian_confirmed = '0' and service_date between ? and ?",
                Integer.class, s.getTenantId(), s.getRescueId(), ym.atDay(1), ym.atEndOfMonth());
            return n == null ? 0 : n;
        } catch (Exception e) {
            return 0;
        }
    }

    private int intVal(Object o) {
        return o == null ? 0 : ((Number) o).intValue();
    }

    private Map<String, Object> snapshot(FocusSettlement s) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("settlementNo", s.getSettlementNo());
        m.put("rescueId", s.getRescueId());
        m.put("childId", s.getChildId());
        m.put("period", s.getPeriod());
        m.put("serviceCount", s.getServiceCount());
        m.put("totalMinutes", s.getTotalMinutes());
        m.put("amount", s.getAmount() == null ? null : s.getAmount().toPlainString());
        m.put("status", s.getStatus());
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
}