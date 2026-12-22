package org.dromara.focus.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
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
import org.dromara.focus.domain.FocusChildGlobalIndex;
import org.dromara.focus.domain.FocusChildIndexLink;
import org.dromara.focus.domain.bo.FocusGlobalIndexBo;
import org.dromara.focus.domain.bo.FocusGlobalIndexCreateBo;
import org.dromara.focus.domain.bo.FocusGlobalIndexDetectBo;
import org.dromara.focus.domain.bo.FocusGlobalIndexLinkBo;
import org.dromara.focus.domain.bo.FocusGlobalIndexMergeBo;
import org.dromara.focus.domain.bo.FocusGlobalIndexRollbackBo;
import org.dromara.focus.domain.bo.FocusGlobalIndexSplitBo;
import org.dromara.focus.domain.event.GlobalIndexMergedEvent;
import org.dromara.focus.domain.event.GlobalIndexSplitEvent;
import org.dromara.focus.domain.service.GlobalIndexMatchService;
import org.dromara.focus.domain.vo.FocusGlobalIndexCandidateVo;
import org.dromara.focus.domain.vo.FocusGlobalIndexCreateVo;
import org.dromara.focus.domain.vo.FocusGlobalIndexDetailVo;
import org.dromara.focus.domain.vo.FocusGlobalIndexLinkVo;
import org.dromara.focus.domain.vo.FocusGlobalIndexMergeVo;
import org.dromara.focus.domain.vo.FocusGlobalIndexRollbackVo;
import org.dromara.focus.domain.vo.FocusGlobalIndexSplitVo;
import org.dromara.focus.domain.vo.FocusGlobalIndexVo;
import org.dromara.focus.mapper.FocusChildGlobalIndexMapper;
import org.dromara.focus.mapper.FocusChildIndexLinkMapper;
import org.dromara.focus.mapper.FocusChildMapper;
import org.dromara.focus.service.AuditRecorder;
import org.dromara.focus.service.BizNoGenerator;
import org.dromara.focus.service.IFocusGlobalIndexService;
import org.dromara.focus.service.support.GlobalIndexAccessAuditor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 全域儿童主索引服务实现（F19.1 / AC-61 / DS27 / T26）。
 *
 * <p>全部接口显式限定平台租户 000000，并由 Controller @SaCheckPermission 与
 * 本服务的平台租户检查双重拦截；跨租户合并 / 查询写审计；匹配只提示不自动合并。</p>
 *
 * @author aiep-focus
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FocusGlobalIndexServiceImpl implements IFocusGlobalIndexService {

    private static final String MODULE = "globalIndex";
    private static final String OBJ_TYPE = "global_index";
    private static final String SNAPSHOT_OBJ_TYPE = "global_index_merge_snapshot";
    private static final String SNAPSHOT_ACTION = "merge_snapshot";
    private static final String PLATFORM_DENIED = "仅平台运营端可操作";
    private static final int AUDIT_JSON_MAX = 2000;
    private static final List<String> STATUSES = List.of(
        FocusConstants.GLOBAL_INDEX_STATUS_NORMAL,
        FocusConstants.GLOBAL_INDEX_STATUS_MERGED,
        FocusConstants.GLOBAL_INDEX_STATUS_DISABLED);
    private static final List<String> SOURCE_TYPES = List.of("1", "2", "3");

    private final FocusChildGlobalIndexMapper globalIndexMapper;
    private final FocusChildIndexLinkMapper indexLinkMapper;
    private final FocusChildMapper childMapper;
    private final GlobalIndexMatchService matchService;
    private final BizNoGenerator bizNoGenerator;
    private final AuditRecorder auditRecorder;
    private final GlobalIndexAccessAuditor accessAuditor;
    private final JdbcTemplate jdbcTemplate;
    private final ApplicationEventPublisher eventPublisher;

    // ==================== 列表 ====================

    @Override
    public TableDataInfo<FocusGlobalIndexVo> queryPageList(FocusGlobalIndexBo bo, PageQuery pageQuery) {
        assertPlatform("list", OBJ_TYPE, null);
        FocusGlobalIndexBo q = bo == null ? new FocusGlobalIndexBo() : bo;
        String status = StrUtil.trimToNull(q.getStatus());
        if (status != null && !STATUSES.contains(status)) {
            throw new ServiceException("主索引状态不合法（1正常 / 2已合并 / 3已停用）", 400);
        }
        String tail4 = StrUtil.trimToNull(q.getPhoneTail4());
        if (tail4 != null) {
            String digits = matchService.normalizePhone(tail4);
            if (digits.length() != 4) {
                throw new ServiceException("手机号后四位须为 4 位数字", 400);
            }
            tail4 = digits;
        }
        String globalNo = StrUtil.trimToNull(q.getGlobalNo());
        String regionCode = StrUtil.trimToNull(q.getRegionCode());
        String name = StrUtil.trimToNull(q.getName());
        String nameHash = name == null ? null : matchService.nameHash(name);

        LambdaQueryWrapper<FocusChildGlobalIndex> lqw = Wrappers.<FocusChildGlobalIndex>lambdaQuery()
            .eq(FocusChildGlobalIndex::getTenantId, FocusConstants.MASTER_TENANT)
            .eq(FocusChildGlobalIndex::getDelFlag, FocusConstants.DEL_FLAG_NORMAL)
            .like(globalNo != null, FocusChildGlobalIndex::getGlobalNo, globalNo)
            .eq(status != null, FocusChildGlobalIndex::getStatus, status)
            .eq(regionCode != null, FocusChildGlobalIndex::getRegionCode, regionCode)
            .eq(nameHash != null, FocusChildGlobalIndex::getNameHash, nameHash)
            .orderByDesc(FocusChildGlobalIndex::getCreateTime)
            .orderByDesc(FocusChildGlobalIndex::getId);

        Page<FocusChildGlobalIndex> page = pageQuery.build();
        List<FocusChildGlobalIndex> records;
        long total;
        if (tail4 == null) {
            Page<FocusChildGlobalIndex> result = globalIndexMapper.selectPage(page, lqw);
            records = result.getRecords();
            total = result.getTotal();
        } else {
            List<FocusChildGlobalIndex> all = globalIndexMapper.selectList(lqw);
            final String needle = tail4;
            List<FocusChildGlobalIndex> filtered = all.stream()
                .filter(idx -> needle.equals(matchService.phoneTail4(idx.getGuardianPhoneEnc())))
                .toList();
            total = filtered.size();
            long current = Math.max(1L, page.getCurrent());
            long size = page.getSize() <= 0 ? 10L : page.getSize();
            long fromLong = (current - 1) * size;
            if (fromLong >= total) {
                records = new ArrayList<>();
            } else {
                int from = (int) fromLong;
                int to = (int) Math.min(total, fromLong + size);
                records = new ArrayList<>(filtered.subList(from, to));
            }
        }
        List<FocusGlobalIndexVo> vos = toVoList(records);
        Page<FocusGlobalIndexVo> voPage = new Page<>(page.getCurrent(), page.getSize(), total);
        voPage.setRecords(vos);
        return TableDataInfo.build(voPage);
    }

    // ==================== 详情 ====================

    @Override
    public FocusGlobalIndexDetailVo queryDetail(Long id) {
        assertPlatform("view", OBJ_TYPE, String.valueOf(id));
        FocusChildGlobalIndex idx = requireGlobal(id);
        FocusGlobalIndexDetailVo vo = new FocusGlobalIndexDetailVo();
        vo.setId(idx.getId());
        vo.setGlobalNo(idx.getGlobalNo());
        vo.setNameMask(matchService.maskName(idx.getNameEnc()));
        vo.setPhoneTail4(matchService.phoneTail4(idx.getGuardianPhoneEnc()));
        vo.setBirthDate(idx.getBirthDate());
        vo.setRegionCode(idx.getRegionCode());
        vo.setStatus(idx.getStatus());
        vo.setDuplicateCandidateFlag(idx.getDuplicateCandidateFlag());
        vo.setMergedIntoId(idx.getMergedIntoId());
        vo.setMergedAt(idx.getMergedAt());
        vo.setGuardianNameMask(matchService.maskName(idx.getGuardianName()));
        vo.setGuardianIdTail4(idx.getGuardianIdTail4());
        vo.setRemark(idx.getRemark());
        vo.setCreateTime(idx.getCreateTime());
        vo.setUpdateTime(idx.getUpdateTime());
        if (idx.getMergedIntoId() != null) {
            FocusChildGlobalIndex target = findGlobal(idx.getMergedIntoId());
            vo.setMergedIntoNo(target == null ? null : target.getGlobalNo());
        }
        if (FocusConstants.GLOBAL_INDEX_STATUS_MERGED.equals(idx.getStatus())) {
            vo.setMergeAuditId(findLatestMergeAuditId(idx.getId()));
        }
        List<FocusChildIndexLink> links = indexLinkMapper.selectList(
            Wrappers.<FocusChildIndexLink>lambdaQuery()
                .eq(FocusChildIndexLink::getGlobalId, id)
                .eq(FocusChildIndexLink::getDelFlag, FocusConstants.DEL_FLAG_NORMAL)
                .orderByAsc(FocusChildIndexLink::getLinkStatus)
                .orderByDesc(FocusChildIndexLink::getLinkedAt)
                .orderByDesc(FocusChildIndexLink::getId));
        vo.setLinks(toLinkVos(links));
        vo.setLinkCount((int) links.stream()
            .filter(l -> FocusConstants.GLOBAL_INDEX_LINK_ACTIVE.equals(l.getLinkStatus())).count());
        List<FocusGlobalIndexCandidateVo> candidates = matchService.detectForIndex(idx);
        vo.setDuplicateCandidates(candidates);

        Map<String, Object> after = new LinkedHashMap<>();
        after.put("globalNo", idx.getGlobalNo());
        after.put("status", idx.getStatus());
        after.put("linkCount", vo.getLinkCount());
        after.put("candidateCount", candidates.size());
        auditRecorder.record(FocusConstants.MASTER_TENANT, MODULE, "view", OBJ_TYPE,
            String.valueOf(idx.getId()), idx.getGlobalNo(), null, truncateJson(JSONUtil.toJsonStr(after)),
            "1", null);
        return vo;
    }

    // ==================== 新建 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FocusGlobalIndexCreateVo create(FocusGlobalIndexCreateBo bo) {
        assertPlatform("create", OBJ_TYPE, null);
        if (bo == null) {
            throw FocusErrorCode.GLOBAL_INDEX_MATCH_INCOMPLETE.exception();
        }
        matchService.requireCompleteMatchKey(bo.getName(), bo.getPhone(), bo.getBirthDate());
        String name = matchService.normalizeName(bo.getName());
        String phone = matchService.normalizePhone(bo.getPhone());
        if (phone.length() < 4 || name.isEmpty()) {
            throw FocusErrorCode.GLOBAL_INDEX_MATCH_INCOMPLETE.exception();
        }
        String guardianName = StrUtil.trimToNull(bo.getGuardianName());
        String idTail4 = StrUtil.trimToNull(bo.getGuardianIdTail4());
        if (idTail4 != null && idTail4.length() != 4) {
            throw new ServiceException("证件尾号仅允许填写 4 位，禁止传入完整证件号", 400);
        }
        String regionCode = StrUtil.trimToNull(bo.getRegionCode());
        String remark = StrUtil.trimToNull(bo.getRemark());

        FocusGlobalIndexDetectBo detectBo = new FocusGlobalIndexDetectBo();
        detectBo.setName(name);
        detectBo.setPhone(phone);
        detectBo.setBirthDate(bo.getBirthDate());
        detectBo.setGuardianName(guardianName);
        detectBo.setGuardianIdTail4(idTail4);
        detectBo.setRegionCode(regionCode);
        List<FocusGlobalIndexCandidateVo> candidates = matchService.detect(detectBo);

        FocusChildGlobalIndex entity = new FocusChildGlobalIndex();
        entity.setTenantId(FocusConstants.MASTER_TENANT);
        entity.setGlobalNo(bizNoGenerator.nextGlobalIndexNo());
        entity.setNameEnc(name);
        entity.setNameHash(matchService.nameHash(name));
        entity.setGuardianPhoneEnc(phone);
        entity.setPhoneHash(matchService.phoneHash(phone));
        entity.setGuardianName(guardianName);
        entity.setGuardianIdTail4(idTail4);
        entity.setBirthDate(bo.getBirthDate());
        entity.setRegionCode(regionCode);
        entity.setStatus(FocusConstants.GLOBAL_INDEX_STATUS_NORMAL);
        entity.setDuplicateCandidateFlag(candidates.isEmpty() ? "0" : "1");
        entity.setRemark(remark);
        entity.setDelFlag(FocusConstants.DEL_FLAG_NORMAL);
        globalIndexMapper.insert(entity);

        Map<String, Object> after = new LinkedHashMap<>();
        after.put("id", entity.getId());
        after.put("globalNo", entity.getGlobalNo());
        after.put("duplicateCandidateFlag", entity.getDuplicateCandidateFlag());
        after.put("candidateCount", candidates.size());
        after.put("candidateIds", candidates.stream().map(FocusGlobalIndexCandidateVo::getId).limit(20).toList());
        auditRecorder.record(FocusConstants.MASTER_TENANT, MODULE, "create", OBJ_TYPE,
            String.valueOf(entity.getId()), entity.getGlobalNo(), null, truncateJson(JSONUtil.toJsonStr(after)),
            "1", null);

        FocusGlobalIndexCreateVo vo = new FocusGlobalIndexCreateVo();
        vo.setId(entity.getId());
        vo.setGlobalNo(entity.getGlobalNo());
        vo.setDuplicateCandidateFlag(entity.getDuplicateCandidateFlag());
        vo.setDuplicateCandidates(candidates);
        return vo;
    }

    // ==================== 疑似重复检测 ====================

    @Override
    public List<FocusGlobalIndexCandidateVo> detect(FocusGlobalIndexDetectBo bo) {
        assertPlatform("detect", OBJ_TYPE, bo == null || bo.getExcludeId() == null ? "0" : String.valueOf(bo.getExcludeId()));
        List<FocusGlobalIndexCandidateVo> candidates = matchService.detect(bo);
        Map<String, Object> after = new LinkedHashMap<>();
        after.put("nameMask", matchService.maskName(bo.getName()));
        after.put("phoneTail4", matchService.phoneTail4(bo.getPhone()));
        after.put("birthDate", String.valueOf(bo.getBirthDate()));
        after.put("candidateCount", candidates.size());
        after.put("candidateIds", candidates.stream().map(FocusGlobalIndexCandidateVo::getId).limit(20).toList());
        auditRecorder.record(FocusConstants.MASTER_TENANT, MODULE, "detect", OBJ_TYPE,
            bo.getExcludeId() == null ? "0" : String.valueOf(bo.getExcludeId()), null,
            null, truncateJson(JSONUtil.toJsonStr(after)), "1", null);
        return candidates;
    }

    // ==================== 合并 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FocusGlobalIndexMergeVo merge(FocusGlobalIndexMergeBo bo) {
        assertHumanReview("merge", bo == null ? null : String.valueOf(bo.getSecondaryId()));
        if (bo == null || bo.getPrimaryId() == null || bo.getSecondaryId() == null) {
            throw new ServiceException("主索引ID不能为空", 400);
        }
        if (Objects.equals(bo.getPrimaryId(), bo.getSecondaryId())) {
            throw new ServiceException("不能将主索引合并到自身", 400);
        }
        String reason = StrUtil.trimToNull(bo.getReason());
        if (reason == null) {
            throw new ServiceException("合并原因不能为空", 400);
        }
        FocusChildGlobalIndex primary = requireGlobal(bo.getPrimaryId());
        FocusChildGlobalIndex secondary = requireGlobal(bo.getSecondaryId());
        if (!FocusConstants.GLOBAL_INDEX_STATUS_NORMAL.equals(primary.getStatus())
            || !FocusConstants.GLOBAL_INDEX_STATUS_NORMAL.equals(secondary.getStatus())) {
            throw FocusErrorCode.GLOBAL_INDEX_MERGED.exception();
        }
        Long childMergedCount = globalIndexMapper.selectCount(Wrappers.<FocusChildGlobalIndex>lambdaQuery()
            .eq(FocusChildGlobalIndex::getTenantId, FocusConstants.MASTER_TENANT)
            .eq(FocusChildGlobalIndex::getDelFlag, FocusConstants.DEL_FLAG_NORMAL)
            .eq(FocusChildGlobalIndex::getStatus, FocusConstants.GLOBAL_INDEX_STATUS_MERGED)
            .eq(FocusChildGlobalIndex::getMergedIntoId, secondary.getId()));
        if (childMergedCount != null && childMergedCount > 0) {
            throw new ServiceException("被合并主索引存在下级合并记录，请先回滚下级合并", 40932);
        }

        Date now = new Date();
        Long operatorId = currentUserId();
        List<FocusChildIndexLink> activeLinks = indexLinkMapper.selectList(
            Wrappers.<FocusChildIndexLink>lambdaQuery()
                .eq(FocusChildIndexLink::getGlobalId, secondary.getId())
                .eq(FocusChildIndexLink::getLinkStatus, FocusConstants.GLOBAL_INDEX_LINK_ACTIVE)
                .eq(FocusChildIndexLink::getDelFlag, FocusConstants.DEL_FLAG_NORMAL)
                .orderByAsc(FocusChildIndexLink::getId));

        List<Map<String, Object>> linkSnapshots = new ArrayList<>();
        int moved = 0;
        int copiedCount = 0;
        for (FocusChildIndexLink oldLink : activeLinks) {
            Map<String, Object> snap = new LinkedHashMap<>();
            snap.put("kind", "link");
            snap.put("origLinkId", oldLink.getId());
            snap.put("tenantId", oldLink.getTenantId());
            snap.put("childId", oldLink.getChildId());
            snap.put("sourceType", oldLink.getSourceType());
            snap.put("origLinkStatus", oldLink.getLinkStatus());
            snap.put("origRemark", oldLink.getRemark());

            updateLinkStatus(oldLink, FocusConstants.GLOBAL_INDEX_LINK_ROLLED_BACK, now, operatorId,
                appendRemark(oldLink.getRemark(), "合并至 " + primary.getGlobalNo() + "（回滚保留）"));

            boolean copied = false;
            Long newLinkId = null;
            List<FocusChildIndexLink> existingPrimary = findActiveLink(oldLink.getTenantId(), oldLink.getChildId(),
                primary.getId());
            if (existingPrimary.isEmpty()) {
                FocusChildIndexLink newLink = new FocusChildIndexLink();
                newLink.setTenantId(oldLink.getTenantId());
                newLink.setGlobalId(primary.getId());
                newLink.setChildId(oldLink.getChildId());
                newLink.setSourceType(oldLink.getSourceType());
                newLink.setLinkStatus(FocusConstants.GLOBAL_INDEX_LINK_ACTIVE);
                newLink.setLinkedAt(now);
                newLink.setOperatorId(operatorId);
                newLink.setRemark("由 " + secondary.getGlobalNo() + " 合并迁移");
                newLink.setDelFlag(FocusConstants.DEL_FLAG_NORMAL);
                indexLinkMapper.insert(newLink);
                copied = true;
                newLinkId = newLink.getId();
                copiedCount++;
            }
            snap.put("copied", copied);
            snap.put("newLinkId", newLinkId);

            ChildGlState childState = readChildGlState(oldLink.getTenantId(), oldLink.getChildId());
            snap.put("childExists", childState.exists());
            snap.put("childBeforeGlId", childState.glId());
            snap.put("childBeforeIndexLinkStatus", childState.indexLinkStatus());
            if (copied && childState.exists()) {
                updateChildGl(oldLink.getTenantId(), oldLink.getChildId(), primary.getId(), "1");
            }
            linkSnapshots.add(snap);
            moved++;
        }

        globalIndexMapper.update(null, Wrappers.<FocusChildGlobalIndex>lambdaUpdate()
            .eq(FocusChildGlobalIndex::getId, secondary.getId())
            .eq(FocusChildGlobalIndex::getTenantId, FocusConstants.MASTER_TENANT)
            .set(FocusChildGlobalIndex::getStatus, FocusConstants.GLOBAL_INDEX_STATUS_MERGED)
            .set(FocusChildGlobalIndex::getMergedIntoId, primary.getId())
            .set(FocusChildGlobalIndex::getMergedAt, now)
            .set(FocusChildGlobalIndex::getUpdateBy, operatorId)
            .set(FocusChildGlobalIndex::getUpdateTime, now));

        Map<String, Object> before = new LinkedHashMap<>();
        before.put("primaryId", primary.getId());
        before.put("secondaryId", secondary.getId());
        before.put("secondaryStatus", secondary.getStatus());
        Map<String, Object> after = new LinkedHashMap<>();
        after.put("primaryId", primary.getId());
        after.put("primaryGlobalNo", primary.getGlobalNo());
        after.put("secondaryId", secondary.getId());
        after.put("secondaryGlobalNo", secondary.getGlobalNo());
        after.put("secondaryStatus", FocusConstants.GLOBAL_INDEX_STATUS_MERGED);
        after.put("activeLinkCount", activeLinks.size());
        after.put("copiedLinkCount", copiedCount);
        after.put("snapshotRowCount", 1 + linkSnapshots.size());
        Long mergeAuditId = auditRecorder.record(FocusConstants.MASTER_TENANT, MODULE, "merge", OBJ_TYPE,
            String.valueOf(secondary.getId()), secondary.getGlobalNo(),
            truncateJson(JSONUtil.toJsonStr(before)), truncateJson(JSONUtil.toJsonStr(after)),
            "1", null, reason);
        if (mergeAuditId == null) {
            throw new ServiceException("合并审计写入失败，操作已回滚", 500);
        }

        Map<String, Object> root = new LinkedHashMap<>();
        root.put("kind", "root");
        root.put("primaryId", primary.getId());
        root.put("primaryGlobalNo", primary.getGlobalNo());
        root.put("secondaryId", secondary.getId());
        root.put("secondaryGlobalNo", secondary.getGlobalNo());
        root.put("secondaryBeforeStatus", FocusConstants.GLOBAL_INDEX_STATUS_NORMAL);
        root.put("secondaryBeforeDuplicateFlag", secondary.getDuplicateCandidateFlag());
        root.put("reason", reason);
        auditRecorder.record(FocusConstants.MASTER_TENANT, MODULE, SNAPSHOT_ACTION, SNAPSHOT_OBJ_TYPE,
            String.valueOf(mergeAuditId), secondary.getGlobalNo(), null,
            truncateJson(JSONUtil.toJsonStr(root)), "1", null, reason);
        for (Map<String, Object> snap : linkSnapshots) {
            auditRecorder.record(FocusConstants.MASTER_TENANT, MODULE, SNAPSHOT_ACTION, SNAPSHOT_OBJ_TYPE,
                String.valueOf(mergeAuditId), secondary.getGlobalNo(), null,
                truncateJson(JSONUtil.toJsonStr(snap)), "1", null, reason);
        }

        eventPublisher.publishEvent(new GlobalIndexMergedEvent(primary.getId(), secondary.getId(), operatorId,
            mergeAuditId, moved));

        FocusGlobalIndexMergeVo vo = new FocusGlobalIndexMergeVo();
        vo.setMergeAuditId(mergeAuditId);
        vo.setPrimaryId(primary.getId());
        vo.setPrimaryGlobalNo(primary.getGlobalNo());
        vo.setSecondaryId(secondary.getId());
        vo.setSecondaryGlobalNo(secondary.getGlobalNo());
        vo.setMovedLinkCount(moved);
        vo.setSnapshotRowCount(1 + linkSnapshots.size());
        return vo;
    }

    // ==================== 拆分 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FocusGlobalIndexSplitVo split(FocusGlobalIndexSplitBo bo) {
        assertHumanReview("split", bo == null || bo.getLinkId() == null ? null : String.valueOf(bo.getLinkId()));
        if (bo == null || bo.getLinkId() == null) {
            throw new ServiceException("挂接ID不能为空", 400);
        }
        String reason = StrUtil.trimToNull(bo.getReason());
        if (reason == null) {
            throw new ServiceException("拆分原因不能为空", 400);
        }
        FocusChildIndexLink link = indexLinkMapper.selectOne(Wrappers.<FocusChildIndexLink>lambdaQuery()
            .eq(FocusChildIndexLink::getId, bo.getLinkId())
            .eq(FocusChildIndexLink::getDelFlag, FocusConstants.DEL_FLAG_NORMAL));
        if (link == null || !FocusConstants.GLOBAL_INDEX_LINK_ACTIVE.equals(link.getLinkStatus())) {
            throw new ServiceException("挂接记录不存在或已失效", 400);
        }
        FocusChildGlobalIndex current = requireGlobal(link.getGlobalId());
        if (!FocusConstants.GLOBAL_INDEX_STATUS_NORMAL.equals(current.getStatus())) {
            throw FocusErrorCode.GLOBAL_INDEX_MERGED.exception();
        }

        Date now = new Date();
        Long operatorId = currentUserId();

        // 1) 若该挂接来自历史合并迁移，优先恢复原主索引及其原挂接
        MergeContext mergeContext = findMergeContextByCopiedLink(link.getId(), current.getId());
        if (mergeContext != null) {
            FocusChildGlobalIndex secondary = requireGlobal(mergeContext.secondaryId());
            FocusChildIndexLink origLink = indexLinkMapper.selectOne(Wrappers.<FocusChildIndexLink>lambdaQuery()
                .eq(FocusChildIndexLink::getId, mergeContext.origLinkId())
                .eq(FocusChildIndexLink::getDelFlag, FocusConstants.DEL_FLAG_NORMAL));
            if (origLink != null) {
                updateLinkStatus(link, FocusConstants.GLOBAL_INDEX_LINK_SPLIT, now, operatorId,
                    appendRemark(link.getRemark(), "拆分并恢复原主索引 " + secondary.getGlobalNo()));
                indexLinkMapper.update(null, Wrappers.<FocusChildIndexLink>lambdaUpdate()
                    .eq(FocusChildIndexLink::getId, origLink.getId())
                    .set(FocusChildIndexLink::getLinkStatus, FocusConstants.GLOBAL_INDEX_LINK_ACTIVE)
                    .set(FocusChildIndexLink::getGlobalId, secondary.getId())
                    .set(FocusChildIndexLink::getUnlinkedAt, null)
                    .set(FocusChildIndexLink::getRemark, mergeContext.origRemark())
                    .set(FocusChildIndexLink::getUpdateBy, operatorId)
                    .set(FocusChildIndexLink::getUpdateTime, now));
                String dupFlag = FocusConstants.GLOBAL_INDEX_STATUS_MERGED.equals(secondary.getStatus())
                    ? mergeContext.secondaryBeforeDuplicateFlag() : secondary.getDuplicateCandidateFlag();
                restoreSecondary(secondary, dupFlag, operatorId, now);
                updateChildGl(link.getTenantId(), link.getChildId(), secondary.getId(), "1");

                Map<String, Object> before = new LinkedHashMap<>();
                before.put("globalId", current.getId());
                before.put("globalNo", current.getGlobalNo());
                before.put("linkId", link.getId());
                before.put("linkStatus", FocusConstants.GLOBAL_INDEX_LINK_ACTIVE);
                Map<String, Object> after = new LinkedHashMap<>();
                after.put("mode", "ORIGINAL");
                after.put("targetGlobalId", secondary.getId());
                after.put("targetGlobalNo", secondary.getGlobalNo());
                after.put("restoredLinkId", origLink.getId());
                auditRecorder.record(FocusConstants.MASTER_TENANT, MODULE, "split", OBJ_TYPE,
                    String.valueOf(current.getId()), current.getGlobalNo(),
                    truncateJson(JSONUtil.toJsonStr(before)), truncateJson(JSONUtil.toJsonStr(after)),
                    "1", null, reason);
                eventPublisher.publishEvent(new GlobalIndexSplitEvent("SPLIT_ORIGINAL", current.getId(),
                    link.getId(), secondary.getId(), operatorId));

                FocusGlobalIndexSplitVo vo = new FocusGlobalIndexSplitVo();
                vo.setMode("ORIGINAL");
                vo.setCurrentGlobalId(current.getId());
                vo.setLinkId(link.getId());
                vo.setTargetGlobalId(secondary.getId());
                vo.setTargetGlobalNo(secondary.getGlobalNo());
                vo.setRestoredLinkId(origLink.getId());
                return vo;
            }
        }

        // 2) 普通挂接：新建独立主索引并迁移该挂接
        FocusChild child = TenantHelper.dynamic(link.getTenantId(), () -> childMapper.selectById(link.getChildId()));
        if (child == null) {
            throw new ServiceException("挂接的机构儿童档案不存在，无法拆分", 400);
        }
        if (StrUtil.isBlank(child.getName()) || child.getBirthDate() == null) {
            throw new ServiceException("儿童档案缺少姓名或出生日期，无法拆分生成独立主索引", 400);
        }
        String childName = matchService.normalizeName(child.getName());
        String phone = matchService.normalizePhone(child.getGuardianPhoneEnc());
        FocusChildGlobalIndex created = new FocusChildGlobalIndex();
        created.setTenantId(FocusConstants.MASTER_TENANT);
        created.setGlobalNo(bizNoGenerator.nextGlobalIndexNo());
        created.setNameEnc(childName);
        created.setNameHash(matchService.nameHash(childName));
        created.setGuardianPhoneEnc(StrUtil.isBlank(phone) ? null : phone);
        created.setPhoneHash(StrUtil.isBlank(phone) ? null : matchService.phoneHash(phone));
        created.setGuardianName(StrUtil.trimToNull(child.getGuardianNameEnc()));
        created.setGuardianIdTail4(null);
        created.setBirthDate(child.getBirthDate());
        created.setRegionCode(null);
        created.setStatus(FocusConstants.GLOBAL_INDEX_STATUS_NORMAL);
        created.setDuplicateCandidateFlag("0");
        created.setRemark("由 " + current.getGlobalNo() + " 拆分生成");
        created.setDelFlag(FocusConstants.DEL_FLAG_NORMAL);
        globalIndexMapper.insert(created);

        updateLinkStatus(link, FocusConstants.GLOBAL_INDEX_LINK_SPLIT, now, operatorId,
            appendRemark(link.getRemark(), "拆分为 " + created.getGlobalNo()));
        FocusChildIndexLink newLink = new FocusChildIndexLink();
        newLink.setTenantId(link.getTenantId());
        newLink.setGlobalId(created.getId());
        newLink.setChildId(link.getChildId());
        newLink.setSourceType(link.getSourceType());
        newLink.setLinkStatus(FocusConstants.GLOBAL_INDEX_LINK_ACTIVE);
        newLink.setLinkedAt(now);
        newLink.setOperatorId(operatorId);
        newLink.setRemark("拆分自 " + current.getGlobalNo());
        newLink.setDelFlag(FocusConstants.DEL_FLAG_NORMAL);
        indexLinkMapper.insert(newLink);
        updateChildGl(link.getTenantId(), link.getChildId(), created.getId(), "1");

        Map<String, Object> before = new LinkedHashMap<>();
        before.put("globalId", current.getId());
        before.put("globalNo", current.getGlobalNo());
        before.put("linkId", link.getId());
        before.put("linkStatus", FocusConstants.GLOBAL_INDEX_LINK_ACTIVE);
        Map<String, Object> after = new LinkedHashMap<>();
        after.put("mode", "NEW_INDEX");
        after.put("targetGlobalId", created.getId());
        after.put("targetGlobalNo", created.getGlobalNo());
        after.put("newLinkId", newLink.getId());
        auditRecorder.record(FocusConstants.MASTER_TENANT, MODULE, "split", OBJ_TYPE,
            String.valueOf(current.getId()), current.getGlobalNo(),
            truncateJson(JSONUtil.toJsonStr(before)), truncateJson(JSONUtil.toJsonStr(after)),
            "1", null, reason);
        eventPublisher.publishEvent(new GlobalIndexSplitEvent("SPLIT_NEW_INDEX", current.getId(),
            link.getId(), created.getId(), operatorId));

        FocusGlobalIndexSplitVo vo = new FocusGlobalIndexSplitVo();
        vo.setMode("NEW_INDEX");
        vo.setCurrentGlobalId(current.getId());
        vo.setLinkId(link.getId());
        vo.setTargetGlobalId(created.getId());
        vo.setTargetGlobalNo(created.getGlobalNo());
        vo.setNewLinkId(newLink.getId());
        return vo;
    }

    // ==================== 回滚合并 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FocusGlobalIndexRollbackVo rollback(FocusGlobalIndexRollbackBo bo) {
        assertHumanReview("rollback", bo == null ? null
            : String.valueOf(bo.getMergeAuditId() != null ? bo.getMergeAuditId() : bo.getSecondaryId()));
        if (bo == null || (bo.getMergeAuditId() == null && bo.getSecondaryId() == null)) {
            throw FocusErrorCode.GLOBAL_INDEX_MERGED.exception();
        }
        String reason = StrUtil.trimToNull(bo.getReason());
        if (reason == null) {
            throw new ServiceException("回滚原因不能为空", 400);
        }
        Long mergeAuditId = bo.getMergeAuditId();
        if (mergeAuditId == null) {
            mergeAuditId = findLatestMergeAuditId(bo.getSecondaryId());
        }
        if (mergeAuditId == null) {
            throw FocusErrorCode.GLOBAL_INDEX_MERGED.exception();
        }
        Map<String, Object> mergeAudit = loadAuditRow(mergeAuditId);
        if (mergeAudit == null
            || !"merge".equals(mergeAudit.get("action"))
            || !OBJ_TYPE.equals(mergeAudit.get("obj_type"))
            || !"1".equals(mergeAudit.get("result"))) {
            throw FocusErrorCode.GLOBAL_INDEX_MERGED.exception();
        }
        JSONObject mergeAfter;
        try {
            mergeAfter = JSONUtil.parseObj(String.valueOf(mergeAudit.get("after_json")));
        } catch (Exception e) {
            throw FocusErrorCode.GLOBAL_INDEX_MERGED.exception();
        }
        Long primaryId = mergeAfter.getLong("primaryId");
        Long secondaryId = mergeAfter.getLong("secondaryId");
        if (primaryId == null || secondaryId == null) {
            throw FocusErrorCode.GLOBAL_INDEX_MERGED.exception();
        }
        if (bo.getSecondaryId() != null && !Objects.equals(bo.getSecondaryId(), secondaryId)) {
            throw new ServiceException("回滚快照与被合并主索引不匹配", 400);
        }
        FocusChildGlobalIndex secondary = findGlobal(secondaryId);
        if (secondary == null
            || !FocusConstants.GLOBAL_INDEX_STATUS_MERGED.equals(secondary.getStatus())
            || !Objects.equals(secondary.getMergedIntoId(), primaryId)) {
            throw FocusErrorCode.GLOBAL_INDEX_MERGED.exception();
        }

        List<String> snapshotJsonRows = jdbcTemplate.query(
            "select after_json from focus_audit_log where tenant_id = ? and module = ? and action = ? "
                + "and obj_type = ? and obj_id = ? order by id asc",
            (rs, rowNum) -> rs.getString(1),
            FocusConstants.MASTER_TENANT, MODULE, SNAPSHOT_ACTION, SNAPSHOT_OBJ_TYPE,
            String.valueOf(mergeAuditId));
        if (CollUtil.isEmpty(snapshotJsonRows)) {
            throw FocusErrorCode.GLOBAL_INDEX_MERGED.exception();
        }
        JSONObject root = null;
        List<JSONObject> linkSnaps = new ArrayList<>();
        for (String row : snapshotJsonRows) {
            if (StrUtil.isBlank(row)) {
                continue;
            }
            JSONObject obj = JSONUtil.parseObj(row);
            if ("root".equals(obj.getStr("kind"))) {
                root = obj;
            } else if ("link".equals(obj.getStr("kind"))) {
                linkSnaps.add(obj);
            }
        }
        if (root == null) {
            throw FocusErrorCode.GLOBAL_INDEX_MERGED.exception();
        }

        Date now = new Date();
        Long operatorId = currentUserId();
        int restoredLinks = 0;
        for (JSONObject snap : linkSnaps) {
            boolean copied = Boolean.TRUE.equals(snap.getBool("copied"));
            Long newLinkId = snap.getLong("newLinkId");
            if (!copied || newLinkId == null) {
                continue;
            }
            FocusChildIndexLink newLink = indexLinkMapper.selectOne(Wrappers.<FocusChildIndexLink>lambdaQuery()
                .eq(FocusChildIndexLink::getId, newLinkId)
                .eq(FocusChildIndexLink::getDelFlag, FocusConstants.DEL_FLAG_NORMAL));
            if (newLink == null
                || !FocusConstants.GLOBAL_INDEX_LINK_ACTIVE.equals(newLink.getLinkStatus())
                || !Objects.equals(newLink.getGlobalId(), primaryId)) {
                continue;
            }
            Long origLinkId = snap.getLong("origLinkId");
            FocusChildIndexLink origLink = origLinkId == null ? null
                : indexLinkMapper.selectOne(Wrappers.<FocusChildIndexLink>lambdaQuery()
                .eq(FocusChildIndexLink::getId, origLinkId)
                .eq(FocusChildIndexLink::getDelFlag, FocusConstants.DEL_FLAG_NORMAL));
            if (origLink == null) {
                continue;
            }
            updateLinkStatus(newLink, FocusConstants.GLOBAL_INDEX_LINK_ROLLED_BACK, now, operatorId,
                appendRemark(newLink.getRemark(), "合并已回滚"));
            indexLinkMapper.update(null, Wrappers.<FocusChildIndexLink>lambdaUpdate()
                .eq(FocusChildIndexLink::getId, origLink.getId())
                .set(FocusChildIndexLink::getLinkStatus, FocusConstants.GLOBAL_INDEX_LINK_ACTIVE)
                .set(FocusChildIndexLink::getGlobalId, secondaryId)
                .set(FocusChildIndexLink::getUnlinkedAt, null)
                .set(FocusChildIndexLink::getRemark, snap.getStr("origRemark"))
                .set(FocusChildIndexLink::getUpdateBy, operatorId)
                .set(FocusChildIndexLink::getUpdateTime, now));
            String tenantId = snap.getStr("tenantId");
            Long childId = snap.getLong("childId");
            boolean childExists = Boolean.TRUE.equals(snap.getBool("childExists"));
            String beforeIndexLinkStatus = snap.getStr("childBeforeIndexLinkStatus");
            if (childExists && tenantId != null && childId != null) {
                updateChildGl(tenantId, childId, secondaryId,
                    StrUtil.isBlank(beforeIndexLinkStatus) ? "0" : beforeIndexLinkStatus);
            }
            restoredLinks++;
        }

        String beforeDupFlag = root.getStr("secondaryBeforeDuplicateFlag");
        String beforeStatus = root.getStr("secondaryBeforeStatus");
        restoreSecondary(secondary,
            StrUtil.isBlank(beforeDupFlag) ? secondary.getDuplicateCandidateFlag() : beforeDupFlag,
            operatorId, now);
        if (!Objects.equals(beforeStatus, FocusConstants.GLOBAL_INDEX_STATUS_NORMAL)
            && StrUtil.isNotBlank(beforeStatus)) {
            globalIndexMapper.update(null, Wrappers.<FocusChildGlobalIndex>lambdaUpdate()
                .eq(FocusChildGlobalIndex::getId, secondaryId)
                .set(FocusChildGlobalIndex::getStatus, beforeStatus));
        }

        Map<String, Object> before = new LinkedHashMap<>();
        before.put("mergeAuditId", mergeAuditId);
        before.put("primaryId", primaryId);
        before.put("secondaryId", secondaryId);
        before.put("secondaryStatus", FocusConstants.GLOBAL_INDEX_STATUS_MERGED);
        Map<String, Object> after = new LinkedHashMap<>();
        after.put("mergeAuditId", mergeAuditId);
        after.put("secondaryId", secondaryId);
        after.put("secondaryStatus", FocusConstants.GLOBAL_INDEX_STATUS_NORMAL);
        after.put("restoredLinkCount", restoredLinks);
        auditRecorder.record(FocusConstants.MASTER_TENANT, MODULE, "rollback", OBJ_TYPE,
            String.valueOf(secondaryId), secondary.getGlobalNo(),
            truncateJson(JSONUtil.toJsonStr(before)), truncateJson(JSONUtil.toJsonStr(after)),
            "1", null, reason);
        eventPublisher.publishEvent(new GlobalIndexSplitEvent("ROLLBACK_MERGE", primaryId, null, secondaryId,
            operatorId));

        FocusGlobalIndexRollbackVo vo = new FocusGlobalIndexRollbackVo();
        vo.setMergeAuditId(mergeAuditId);
        vo.setPrimaryId(primaryId);
        vo.setSecondaryId(secondaryId);
        vo.setSecondaryGlobalNo(secondary.getGlobalNo());
        vo.setRestoredLinkCount(restoredLinks);
        return vo;
    }

    // ==================== 挂接 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long addLink(Long globalId, FocusGlobalIndexLinkBo bo) {
        assertPlatform("link", OBJ_TYPE, String.valueOf(globalId));
        if (globalId == null || bo == null) {
            throw new ServiceException("挂接参数不能为空", 400);
        }
        String tenantId = StrUtil.trimToNull(bo.getTenantId());
        if (tenantId == null || bo.getChildId() == null) {
            throw new ServiceException("机构租户编号与儿童ID不能为空", 400);
        }
        if (FocusConstants.MASTER_TENANT.equals(tenantId)) {
            throw new ServiceException("平台租户 000000 不允许作为机构挂接方", 400);
        }
        String sourceType = StrUtil.blankToDefault(StrUtil.trimToNull(bo.getSourceType()), "2");
        if (!SOURCE_TYPES.contains(sourceType)) {
            throw new ServiceException("挂接来源不合法（1筛查 / 2机构建档 / 3学校）", 400);
        }
        FocusChildGlobalIndex global = requireGlobal(globalId);
        if (!FocusConstants.GLOBAL_INDEX_STATUS_NORMAL.equals(global.getStatus())) {
            throw FocusErrorCode.GLOBAL_INDEX_MERGED.exception();
        }
        Integer childExists = jdbcTemplate.queryForObject(
            "select count(*) from focus_child where tenant_id = ? and id = ? and del_flag = '0'",
            Integer.class, tenantId, bo.getChildId());
        if (childExists == null || childExists <= 0) {
            throw new ServiceException("机构儿童档案不存在", 400);
        }
        List<FocusChildIndexLink> active = indexLinkMapper.selectList(
            Wrappers.<FocusChildIndexLink>lambdaQuery()
                .eq(FocusChildIndexLink::getTenantId, tenantId)
                .eq(FocusChildIndexLink::getChildId, bo.getChildId())
                .eq(FocusChildIndexLink::getLinkStatus, FocusConstants.GLOBAL_INDEX_LINK_ACTIVE)
                .eq(FocusChildIndexLink::getDelFlag, FocusConstants.DEL_FLAG_NORMAL));
        if (CollUtil.isNotEmpty(active)) {
            FocusChildIndexLink exists = active.get(0);
            if (Objects.equals(exists.getGlobalId(), globalId)) {
                throw new ServiceException("该儿童已挂接当前主索引", 400);
            }
            throw new ServiceException("该儿童已存在有效主索引挂接，同一租户同一儿童仅允许 1 条有效挂接", 400);
        }

        Date now = new Date();
        Long operatorId = currentUserId();
        FocusChildIndexLink link = new FocusChildIndexLink();
        link.setTenantId(tenantId);
        link.setGlobalId(globalId);
        link.setChildId(bo.getChildId());
        link.setSourceType(sourceType);
        link.setLinkStatus(FocusConstants.GLOBAL_INDEX_LINK_ACTIVE);
        link.setLinkedAt(now);
        link.setOperatorId(operatorId);
        link.setRemark(StrUtil.trimToNull(bo.getRemark()));
        link.setDelFlag(FocusConstants.DEL_FLAG_NORMAL);
        indexLinkMapper.insert(link);
        updateChildGl(tenantId, bo.getChildId(), globalId, "1");

        Map<String, Object> after = new LinkedHashMap<>();
        after.put("globalId", globalId);
        after.put("globalNo", global.getGlobalNo());
        after.put("linkId", link.getId());
        after.put("tenantId", tenantId);
        after.put("childId", bo.getChildId());
        after.put("sourceType", sourceType);
        auditRecorder.record(FocusConstants.MASTER_TENANT, MODULE, "link", OBJ_TYPE,
            String.valueOf(globalId), global.getGlobalNo(), null,
            truncateJson(JSONUtil.toJsonStr(after)), "1", null);
        return link.getId();
    }

    // ==================== 平台 / 复核校验 ====================

    private void assertPlatform(String action, String objType, String objId) {
        String tenantId = TenantHelper.getTenantId();
        if (!FocusConstants.MASTER_TENANT.equals(tenantId)) {
            accessAuditor.deny(action, objType, objId, PLATFORM_DENIED);
            throw new ServiceException(PLATFORM_DENIED, 403);
        }
    }

    private void assertHumanReview(String action, String objId) {
        assertPlatform(action, OBJ_TYPE, objId);
        if (currentUserId() == null) {
            throw new ServiceException("无法确认复核人，请重新登录", 403);
        }
    }

    private Long currentUserId() {
        try {
            return LoginHelper.getUserId();
        } catch (Exception e) {
            return null;
        }
    }

    // ==================== 数据访问辅助 ====================

    private FocusChildGlobalIndex requireGlobal(Long id) {
        FocusChildGlobalIndex idx = findGlobal(id);
        if (idx == null) {
            throw new ServiceException("主索引不存在", 400);
        }
        return idx;
    }

    private FocusChildGlobalIndex findGlobal(Long id) {
        if (id == null) {
            return null;
        }
        return globalIndexMapper.selectOne(Wrappers.<FocusChildGlobalIndex>lambdaQuery()
            .eq(FocusChildGlobalIndex::getId, id)
            .eq(FocusChildGlobalIndex::getTenantId, FocusConstants.MASTER_TENANT)
            .eq(FocusChildGlobalIndex::getDelFlag, FocusConstants.DEL_FLAG_NORMAL));
    }

    private List<FocusChildIndexLink> findActiveLink(String tenantId, Long childId, Long globalId) {
        return indexLinkMapper.selectList(Wrappers.<FocusChildIndexLink>lambdaQuery()
            .eq(FocusChildIndexLink::getTenantId, tenantId)
            .eq(FocusChildIndexLink::getChildId, childId)
            .eq(FocusChildIndexLink::getGlobalId, globalId)
            .eq(FocusChildIndexLink::getLinkStatus, FocusConstants.GLOBAL_INDEX_LINK_ACTIVE)
            .eq(FocusChildIndexLink::getDelFlag, FocusConstants.DEL_FLAG_NORMAL));
    }

    private void updateLinkStatus(FocusChildIndexLink link, String status, Date now, Long operatorId, String remark) {
        indexLinkMapper.update(null, Wrappers.<FocusChildIndexLink>lambdaUpdate()
            .eq(FocusChildIndexLink::getId, link.getId())
            .set(FocusChildIndexLink::getLinkStatus, status)
            .set(FocusChildIndexLink::getUnlinkedAt, now)
            .set(FocusChildIndexLink::getRemark, truncateRemark(remark))
            .set(FocusChildIndexLink::getUpdateBy, operatorId)
            .set(FocusChildIndexLink::getUpdateTime, now));
    }

    private void restoreSecondary(FocusChildGlobalIndex secondary, String duplicateFlag, Long operatorId, Date now) {
        globalIndexMapper.update(null, Wrappers.<FocusChildGlobalIndex>lambdaUpdate()
            .eq(FocusChildGlobalIndex::getId, secondary.getId())
            .eq(FocusChildGlobalIndex::getTenantId, FocusConstants.MASTER_TENANT)
            .set(FocusChildGlobalIndex::getStatus, FocusConstants.GLOBAL_INDEX_STATUS_NORMAL)
            .set(FocusChildGlobalIndex::getMergedIntoId, null)
            .set(FocusChildGlobalIndex::getMergedAt, null)
            .set(FocusChildGlobalIndex::getDuplicateCandidateFlag, duplicateFlag)
            .set(FocusChildGlobalIndex::getUpdateBy, operatorId)
            .set(FocusChildGlobalIndex::getUpdateTime, now));
    }

    private ChildGlState readChildGlState(String tenantId, Long childId) {
        List<ChildGlState> rows = jdbcTemplate.query(
            "select id, gl_id, index_link_status from focus_child where id = ? and tenant_id = ? and del_flag = '0' limit 1",
            (rs, rowNum) -> {
                long gl = rs.getLong("gl_id");
                Long glId = rs.wasNull() ? null : gl;
                return new ChildGlState(true, glId, rs.getString("index_link_status"));
            }, childId, tenantId);
        return rows.isEmpty() ? new ChildGlState(false, null, null) : rows.get(0);
    }

    private void updateChildGl(String tenantId, Long childId, Long globalId, String indexLinkStatus) {
        jdbcTemplate.update(
            "update focus_child set gl_id = ?, index_link_status = ?, update_time = now() "
                + "where id = ? and tenant_id = ? and del_flag = '0'",
            globalId, indexLinkStatus, childId, tenantId);
    }

    private Map<String, Object> loadAuditRow(Long auditId) {
        List<Map<String, Object>> rows = jdbcTemplate.query(
            "select id, module, action, obj_type, obj_id, obj_name, after_json, result from focus_audit_log "
                + "where id = ? and tenant_id = ? limit 1",
            (rs, rowNum) -> {
                Map<String, Object> m = new HashMap<>();
                m.put("id", rs.getLong("id"));
                m.put("module", rs.getString("module"));
                m.put("action", rs.getString("action"));
                m.put("obj_type", rs.getString("obj_type"));
                m.put("obj_id", rs.getString("obj_id"));
                m.put("obj_name", rs.getString("obj_name"));
                m.put("after_json", rs.getString("after_json"));
                m.put("result", rs.getString("result"));
                return m;
            }, auditId, FocusConstants.MASTER_TENANT);
        return rows.isEmpty() ? null : rows.get(0);
    }

    private Long findLatestMergeAuditId(Long secondaryId) {
        if (secondaryId == null) {
            return null;
        }
        List<Long> ids = jdbcTemplate.query(
            "select id from focus_audit_log where tenant_id = ? and module = ? and action = 'merge' "
                + "and obj_type = ? and obj_id = ? and result = '1' order by id desc limit 1",
            (rs, rowNum) -> rs.getLong(1),
            FocusConstants.MASTER_TENANT, MODULE, OBJ_TYPE, String.valueOf(secondaryId));
        return ids.isEmpty() ? null : ids.get(0);
    }

    private MergeContext findMergeContextByCopiedLink(Long copiedLinkId, Long currentGlobalId) {
        if (copiedLinkId == null) {
            return null;
        }
        String like = "%\"newLinkId\":" + copiedLinkId + "%";
        List<Map<String, Object>> rows = jdbcTemplate.query(
            "select obj_id, after_json from focus_audit_log where tenant_id = ? and module = ? and action = ? "
                + "and obj_type = ? and after_json like ? order by id desc limit 50",
            (rs, rowNum) -> {
                Map<String, Object> m = new HashMap<>();
                m.put("obj_id", rs.getString("obj_id"));
                m.put("after_json", rs.getString("after_json"));
                return m;
            }, FocusConstants.MASTER_TENANT, MODULE, SNAPSHOT_ACTION, SNAPSHOT_OBJ_TYPE, like);
        for (Map<String, Object> row : rows) {
            try {
                JSONObject snap = JSONUtil.parseObj(String.valueOf(row.get("after_json")));
                if (!Objects.equals(snap.getLong("newLinkId"), copiedLinkId)
                    || !Boolean.TRUE.equals(snap.getBool("copied"))) {
                    continue;
                }
                Long mergeAuditId = Long.valueOf(String.valueOf(row.get("obj_id")));
                Map<String, Object> mergeAudit = loadAuditRow(mergeAuditId);
                if (mergeAudit == null || !"merge".equals(mergeAudit.get("action"))
                    || !"1".equals(mergeAudit.get("result"))) {
                    continue;
                }
                JSONObject mergeAfter = JSONUtil.parseObj(String.valueOf(mergeAudit.get("after_json")));
                Long primaryId = mergeAfter.getLong("primaryId");
                Long secondaryId = mergeAfter.getLong("secondaryId");
                if (!Objects.equals(primaryId, currentGlobalId) || secondaryId == null) {
                    continue;
                }
                FocusChildGlobalIndex secondary = findGlobal(secondaryId);
                if (secondary == null) {
                    continue;
                }
                boolean mergedToCurrent = FocusConstants.GLOBAL_INDEX_STATUS_MERGED.equals(secondary.getStatus())
                    && Objects.equals(secondary.getMergedIntoId(), currentGlobalId);
                boolean restoredNormal = FocusConstants.GLOBAL_INDEX_STATUS_NORMAL.equals(secondary.getStatus())
                    && secondary.getMergedIntoId() == null;
                if (!mergedToCurrent && !restoredNormal) {
                    continue;
                }
                JSONObject root = findSnapshotRoot(mergeAuditId);
                if (root == null) {
                    continue;
                }
                return new MergeContext(mergeAuditId, primaryId, secondaryId,
                    snap.getLong("origLinkId"), snap.getStr("origRemark"), root.getStr("secondaryBeforeDuplicateFlag"));
            } catch (Exception e) {
                log.warn("解析合并快照失败: {}", e.getMessage());
            }
        }
        return null;
    }

    private JSONObject findSnapshotRoot(Long mergeAuditId) {
        List<String> rows = jdbcTemplate.query(
            "select after_json from focus_audit_log where tenant_id = ? and module = ? and action = ? "
                + "and obj_type = ? and obj_id = ? order by id asc",
            (rs, rowNum) -> rs.getString(1),
            FocusConstants.MASTER_TENANT, MODULE, SNAPSHOT_ACTION, SNAPSHOT_OBJ_TYPE,
            String.valueOf(mergeAuditId));
        for (String row : rows) {
            if (StrUtil.isBlank(row)) {
                continue;
            }
            JSONObject obj = JSONUtil.parseObj(row);
            if ("root".equals(obj.getStr("kind"))) {
                return obj;
            }
        }
        return null;
    }

    // ==================== 视图转换 ====================

    private List<FocusGlobalIndexVo> toVoList(List<FocusChildGlobalIndex> records) {
        if (CollUtil.isEmpty(records)) {
            return new ArrayList<>();
        }
        Set<Long> ids = records.stream().map(FocusChildGlobalIndex::getId).collect(Collectors.toSet());
        Map<Long, Integer> linkCounts = new HashMap<>();
        List<FocusChildIndexLink> activeLinks = indexLinkMapper.selectList(
            Wrappers.<FocusChildIndexLink>lambdaQuery()
                .in(FocusChildIndexLink::getGlobalId, ids)
                .eq(FocusChildIndexLink::getLinkStatus, FocusConstants.GLOBAL_INDEX_LINK_ACTIVE)
                .eq(FocusChildIndexLink::getDelFlag, FocusConstants.DEL_FLAG_NORMAL));
        Map<Long, Long> counts = activeLinks.stream()
            .collect(Collectors.groupingBy(FocusChildIndexLink::getGlobalId, Collectors.counting()));
        counts.forEach((k, v) -> linkCounts.put(k, v.intValue()));

        Set<Long> mergedIds = records.stream()
            .map(FocusChildGlobalIndex::getMergedIntoId)
            .filter(Objects::nonNull)
            .collect(Collectors.toSet());
        Map<Long, String> mergedNos = new HashMap<>();
        if (CollUtil.isNotEmpty(mergedIds)) {
            globalIndexMapper.selectList(Wrappers.<FocusChildGlobalIndex>lambdaQuery()
                    .in(FocusChildGlobalIndex::getId, mergedIds)
                    .eq(FocusChildGlobalIndex::getTenantId, FocusConstants.MASTER_TENANT))
                .forEach(g -> mergedNos.put(g.getId(), g.getGlobalNo()));
        }

        List<FocusGlobalIndexVo> vos = new ArrayList<>();
        for (FocusChildGlobalIndex idx : records) {
            FocusGlobalIndexVo vo = new FocusGlobalIndexVo();
            vo.setId(idx.getId());
            vo.setGlobalNo(idx.getGlobalNo());
            vo.setNameMask(matchService.maskName(idx.getNameEnc()));
            vo.setPhoneTail4(matchService.phoneTail4(idx.getGuardianPhoneEnc()));
            vo.setBirthDate(idx.getBirthDate());
            vo.setRegionCode(idx.getRegionCode());
            vo.setStatus(idx.getStatus());
            vo.setDuplicateCandidateFlag(idx.getDuplicateCandidateFlag());
            vo.setMergedIntoId(idx.getMergedIntoId());
            vo.setMergedIntoNo(mergedNos.get(idx.getMergedIntoId()));
            vo.setMergedAt(idx.getMergedAt());
            vo.setLinkCount(linkCounts.getOrDefault(idx.getId(), 0));
            vo.setRemark(idx.getRemark());
            vo.setCreateTime(idx.getCreateTime());
            vo.setUpdateTime(idx.getUpdateTime());
            vos.add(vo);
        }
        return vos;
    }

    private List<FocusGlobalIndexLinkVo> toLinkVos(List<FocusChildIndexLink> links) {
        if (CollUtil.isEmpty(links)) {
            return new ArrayList<>();
        }
        Set<String> tenantIds = links.stream().map(FocusChildIndexLink::getTenantId)
            .filter(StrUtil::isNotBlank).collect(Collectors.toCollection(LinkedHashSet::new));
        Map<String, String> tenantNames = tenantNames(tenantIds);
        Map<String, FocusChild> childMap = loadChildren(links);
        List<FocusGlobalIndexLinkVo> vos = new ArrayList<>();
        for (FocusChildIndexLink link : links) {
            FocusGlobalIndexLinkVo vo = new FocusGlobalIndexLinkVo();
            vo.setLinkId(link.getId());
            vo.setGlobalId(link.getGlobalId());
            vo.setTenantId(link.getTenantId());
            vo.setTenantName(tenantNames.get(link.getTenantId()));
            vo.setChildId(link.getChildId());
            FocusChild child = childMap.get(childKey(link.getTenantId(), link.getChildId()));
            if (child != null) {
                vo.setChildNo(child.getChildNo());
                vo.setChildNameMask(matchService.maskName(child.getName()));
            }
            vo.setSourceType(link.getSourceType());
            vo.setLinkStatus(link.getLinkStatus());
            vo.setLinkedAt(link.getLinkedAt());
            vo.setUnlinkedAt(link.getUnlinkedAt());
            vo.setOperatorId(link.getOperatorId());
            vo.setRemark(link.getRemark());
            vos.add(vo);
        }
        return vos;
    }

    private Map<String, String> tenantNames(Collection<String> tenantIds) {
        if (CollUtil.isEmpty(tenantIds)) {
            return Collections.emptyMap();
        }
        String placeholders = String.join(",", Collections.nCopies(tenantIds.size(), "?"));
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
            "select tenant_id, company_name from sys_tenant where tenant_id in (" + placeholders + ")",
            tenantIds.toArray());
        Map<String, String> result = new HashMap<>();
        for (Map<String, Object> row : rows) {
            Object id = row.get("tenant_id");
            Object name = row.get("company_name");
            if (id != null && name != null) {
                result.put(String.valueOf(id), String.valueOf(name));
            }
        }
        return result;
    }

    private Map<String, FocusChild> loadChildren(List<FocusChildIndexLink> links) {
        Map<String, List<Long>> byTenant = links.stream()
            .filter(l -> StrUtil.isNotBlank(l.getTenantId()) && l.getChildId() != null)
            .collect(Collectors.groupingBy(FocusChildIndexLink::getTenantId,
                Collectors.mapping(FocusChildIndexLink::getChildId, Collectors.toList())));
        Map<String, FocusChild> result = new HashMap<>();
        for (Map.Entry<String, List<Long>> entry : byTenant.entrySet()) {
            String tenantId = entry.getKey();
            List<Long> childIds = entry.getValue().stream().distinct().toList();
            try {
                List<FocusChild> children = TenantHelper.dynamic(tenantId, () -> childMapper.selectList(
                    Wrappers.<FocusChild>lambdaQuery()
                        .in(FocusChild::getId, childIds)
                        .eq(FocusChild::getTenantId, tenantId)));
                for (FocusChild child : children) {
                    result.put(childKey(tenantId, child.getId()), child);
                }
            } catch (Exception e) {
                log.warn("读取挂接儿童档案失败 tenantId={} childIds={}: {}", tenantId, childIds, e.getMessage());
            }
        }
        return result;
    }

    private String childKey(String tenantId, Long childId) {
        return tenantId + ":" + childId;
    }

    private String appendRemark(String origin, String suffix) {
        String base = StrUtil.trimToEmpty(origin);
        String merged = base.isEmpty() ? suffix : base + "；" + suffix;
        return truncateRemark(merged);
    }

    private String truncateRemark(String remark) {
        return remark == null ? null : StrUtil.subPre(remark, 500);
    }

    private String truncateJson(String json) {
        return json == null ? null : StrUtil.subPre(json, AUDIT_JSON_MAX);
    }

    private record ChildGlState(boolean exists, Long glId, String indexLinkStatus) {
    }

    private record MergeContext(Long mergeAuditId, Long primaryId, Long secondaryId,
                                Long origLinkId, String origRemark, String secondaryBeforeDuplicateFlag) {
    }
}