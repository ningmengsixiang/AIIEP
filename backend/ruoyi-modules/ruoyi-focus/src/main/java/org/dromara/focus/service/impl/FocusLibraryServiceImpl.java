package org.dromara.focus.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.focus.constant.FocusConstants;
import org.dromara.focus.domain.FocusSubject;
import org.dromara.focus.domain.FocusTrainTool;
import org.dromara.focus.mapper.FocusSubjectMapper;
import org.dromara.focus.mapper.FocusTrainToolMapper;
import org.dromara.focus.service.AuditRecorder;
import org.dromara.focus.service.IFocusLibraryService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * 训练科目库 / 训练工具库配置服务实现
 *
 * @author aiep-focus
 */
@RequiredArgsConstructor
@Service
public class FocusLibraryServiceImpl implements IFocusLibraryService {

    private static final Pattern CODE_PATTERN = Pattern.compile("^[A-Za-z0-9_-]+$");
    private static final List<String> CATEGORIES = List.of("注意", "记忆", "感知", "执行", "社交", "放松");

    private final FocusSubjectMapper subjectMapper;
    private final FocusTrainToolMapper toolMapper;
    private final AuditRecorder auditRecorder;

    private String tenantId() {
        return TenantHelper.getTenantId();
    }

    @Override
    public List<FocusSubject> querySubjectList(String keyword, String status) {
        String kw = StrUtil.trimToNull(keyword);
        String st = StrUtil.trimToNull(status);
        return subjectMapper.selectList(Wrappers.<FocusSubject>lambdaQuery()
            .eq(FocusSubject::getTenantId, tenantId())
            .eq(FocusSubject::getDelFlag, FocusConstants.DEL_FLAG_NORMAL)
            .eq(st != null, FocusSubject::getStatus, st)
            .and(kw != null, w -> w.like(FocusSubject::getSubjectCode, kw)
                .or().like(FocusSubject::getSubjectName, kw)
                .or().like(FocusSubject::getCategory, kw)
                .or().like(FocusSubject::getDescription, kw))
            .orderByAsc(FocusSubject::getSortOrder)
            .orderByAsc(FocusSubject::getId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long addSubject(FocusSubject entity) {
        String tenantId = tenantId();
        FocusSubject normalized = normalizeSubject(entity);
        ensureSubjectCodeUnique(tenantId, normalized.getSubjectCode(), null);
        normalized.setTenantId(tenantId);
        normalized.setDelFlag(FocusConstants.DEL_FLAG_NORMAL);
        if (normalized.getSortOrder() == null) {
            normalized.setSortOrder(0);
        }
        subjectMapper.insert(normalized);
        auditRecorder.record(tenantId, "config", "add", "subject", String.valueOf(normalized.getId()),
            normalized.getSubjectName(), null, null, "1", null);
        return normalized.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void editSubject(FocusSubject entity) {
        if (entity == null || entity.getId() == null) {
            throw new ServiceException("科目ID不能为空", 400);
        }
        String tenantId = tenantId();
        FocusSubject existing = requireSubject(tenantId, entity.getId());
        FocusSubject normalized = normalizeSubject(entity);
        ensureSubjectCodeUnique(tenantId, normalized.getSubjectCode(), existing.getId());
        subjectMapper.update(new FocusSubject(), Wrappers.<FocusSubject>lambdaUpdate()
            .eq(FocusSubject::getId, existing.getId())
            .eq(FocusSubject::getTenantId, tenantId)
            .eq(FocusSubject::getDelFlag, FocusConstants.DEL_FLAG_NORMAL)
            .set(FocusSubject::getSubjectCode, normalized.getSubjectCode())
            .set(FocusSubject::getSubjectName, normalized.getSubjectName())
            .set(FocusSubject::getCategory, normalized.getCategory())
            .set(FocusSubject::getDimensionCodes, normalized.getDimensionCodes())
            .set(FocusSubject::getAgeRange, normalized.getAgeRange())
            .set(FocusSubject::getDescription, normalized.getDescription())
            .set(FocusSubject::getStatus, normalized.getStatus())
            .set(FocusSubject::getSortOrder, normalized.getSortOrder() == null ? 0 : normalized.getSortOrder())
            .set(FocusSubject::getUpdateTime, new Date()));
        auditRecorder.record(tenantId, "config", "edit", "subject", String.valueOf(existing.getId()),
            normalized.getSubjectName(), null, null, "1", null);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void changeSubjectStatus(Long id, String status) {
        if (id == null) {
            throw new ServiceException("科目ID不能为空", 400);
        }
        String st = StrUtil.trimToNull(status);
        if (!"0".equals(st) && !"1".equals(st)) {
            throw new ServiceException("科目状态不合法（1启用 / 0停用）", 400);
        }
        String tenantId = tenantId();
        FocusSubject existing = requireSubject(tenantId, id);
        if (Objects.equals(st, existing.getStatus())) {
            return;
        }
        subjectMapper.update(new FocusSubject(), Wrappers.<FocusSubject>lambdaUpdate()
            .eq(FocusSubject::getId, id)
            .eq(FocusSubject::getTenantId, tenantId)
            .set(FocusSubject::getStatus, st)
            .set(FocusSubject::getUpdateTime, new Date()));
        auditRecorder.record(tenantId, "config", "status", "subject", String.valueOf(id),
            existing.getSubjectName(), null, null, "1", null);
    }

    @Override
    public List<FocusTrainTool> queryToolList(String keyword, String status, String subjectCode) {
        String kw = StrUtil.trimToNull(keyword);
        String st = StrUtil.trimToNull(status);
        String sc = StrUtil.trimToNull(subjectCode);
        return toolMapper.selectList(Wrappers.<FocusTrainTool>lambdaQuery()
            .eq(FocusTrainTool::getTenantId, tenantId())
            .eq(FocusTrainTool::getDelFlag, FocusConstants.DEL_FLAG_NORMAL)
            .eq(st != null, FocusTrainTool::getStatus, st)
            .eq(sc != null, FocusTrainTool::getSubjectCode, sc)
            .and(kw != null, w -> w.like(FocusTrainTool::getToolCode, kw)
                .or().like(FocusTrainTool::getToolName, kw)
                .or().like(FocusTrainTool::getPlayGuide, kw)
                .or().like(FocusTrainTool::getTrainHint, kw))
            .orderByAsc(FocusTrainTool::getSortOrder)
            .orderByAsc(FocusTrainTool::getId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long addTool(FocusTrainTool entity) {
        String tenantId = tenantId();
        FocusTrainTool normalized = normalizeTool(entity);
        ensureToolCodeUnique(tenantId, normalized.getToolCode(), null);
        normalized.setTenantId(tenantId);
        normalized.setDelFlag(FocusConstants.DEL_FLAG_NORMAL);
        if (normalized.getSortOrder() == null) {
            normalized.setSortOrder(0);
        }
        toolMapper.insert(normalized);
        auditRecorder.record(tenantId, "config", "add", "train_tool", String.valueOf(normalized.getId()),
            normalized.getToolName(), null, null, "1", null);
        return normalized.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void editTool(FocusTrainTool entity) {
        if (entity == null || entity.getId() == null) {
            throw new ServiceException("训练工具ID不能为空", 400);
        }
        String tenantId = tenantId();
        FocusTrainTool existing = requireTool(tenantId, entity.getId());
        FocusTrainTool normalized = normalizeTool(entity);
        ensureToolCodeUnique(tenantId, normalized.getToolCode(), existing.getId());
        toolMapper.update(new FocusTrainTool(), Wrappers.<FocusTrainTool>lambdaUpdate()
            .eq(FocusTrainTool::getId, existing.getId())
            .eq(FocusTrainTool::getTenantId, tenantId)
            .eq(FocusTrainTool::getDelFlag, FocusConstants.DEL_FLAG_NORMAL)
            .set(FocusTrainTool::getToolCode, normalized.getToolCode())
            .set(FocusTrainTool::getToolName, normalized.getToolName())
            .set(FocusTrainTool::getSubjectCode, normalized.getSubjectCode())
            .set(FocusTrainTool::getPlayGuide, normalized.getPlayGuide())
            .set(FocusTrainTool::getTrainHint, normalized.getTrainHint())
            .set(FocusTrainTool::getStatus, normalized.getStatus())
            .set(FocusTrainTool::getSortOrder, normalized.getSortOrder() == null ? 0 : normalized.getSortOrder())
            .set(FocusTrainTool::getUpdateTime, new Date()));
        auditRecorder.record(tenantId, "config", "edit", "train_tool", String.valueOf(existing.getId()),
            normalized.getToolName(), null, null, "1", null);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void changeToolStatus(Long id, String status) {
        if (id == null) {
            throw new ServiceException("训练工具ID不能为空", 400);
        }
        String st = StrUtil.trimToNull(status);
        if (!"0".equals(st) && !"1".equals(st)) {
            throw new ServiceException("训练工具状态不合法（1启用 / 0停用）", 400);
        }
        String tenantId = tenantId();
        FocusTrainTool existing = requireTool(tenantId, id);
        if (Objects.equals(st, existing.getStatus())) {
            return;
        }
        toolMapper.update(new FocusTrainTool(), Wrappers.<FocusTrainTool>lambdaUpdate()
            .eq(FocusTrainTool::getId, id)
            .eq(FocusTrainTool::getTenantId, tenantId)
            .set(FocusTrainTool::getStatus, st)
            .set(FocusTrainTool::getUpdateTime, new Date()));
        auditRecorder.record(tenantId, "config", "status", "train_tool", String.valueOf(id),
            existing.getToolName(), null, null, "1", null);
    }

    private FocusSubject requireSubject(String tenantId, Long id) {
        FocusSubject existing = subjectMapper.selectOne(Wrappers.<FocusSubject>lambdaQuery()
            .eq(FocusSubject::getId, id)
            .eq(FocusSubject::getTenantId, tenantId)
            .eq(FocusSubject::getDelFlag, FocusConstants.DEL_FLAG_NORMAL));
        if (existing == null) {
            throw new ServiceException("科目不存在", 404);
        }
        return existing;
    }

    private FocusTrainTool requireTool(String tenantId, Long id) {
        FocusTrainTool existing = toolMapper.selectOne(Wrappers.<FocusTrainTool>lambdaQuery()
            .eq(FocusTrainTool::getId, id)
            .eq(FocusTrainTool::getTenantId, tenantId)
            .eq(FocusTrainTool::getDelFlag, FocusConstants.DEL_FLAG_NORMAL));
        if (existing == null) {
            throw new ServiceException("训练工具不存在", 404);
        }
        return existing;
    }

    private FocusSubject normalizeSubject(FocusSubject entity) {
        if (entity == null) {
            throw new ServiceException("科目信息不能为空", 400);
        }
        FocusSubject n = new FocusSubject();
        n.setId(entity.getId());
        String code = requireText(entity.getSubjectCode(), "科目编码", 30);
        if (!CODE_PATTERN.matcher(code).matches()) {
            throw new ServiceException("科目编码仅支持字母、数字、连字符与下划线", 400);
        }
        n.setSubjectCode(code);
        n.setSubjectName(requireText(entity.getSubjectName(), "科目名称", 50));
        String category = requireText(entity.getCategory(), "能力分类", 20);
        if (!CATEGORIES.contains(category)) {
            throw new ServiceException("能力分类只能是 注意 / 记忆 / 感知 / 执行 / 社交 / 放松", 400);
        }
        n.setCategory(category);
        n.setDimensionCodes(trimSize(entity.getDimensionCodes(), "关联维度", 200));
        n.setAgeRange(trimSize(entity.getAgeRange(), "适用年龄", 20));
        n.setDescription(trimSize(entity.getDescription(), "科目说明", 500));
        n.setStatus(normalizeStatus(entity.getStatus()));
        n.setSortOrder(entity.getSortOrder());
        return n;
    }

    private FocusTrainTool normalizeTool(FocusTrainTool entity) {
        if (entity == null) {
            throw new ServiceException("训练工具信息不能为空", 400);
        }
        FocusTrainTool n = new FocusTrainTool();
        n.setId(entity.getId());
        String code = requireText(entity.getToolCode(), "工具编码", 30);
        if (!CODE_PATTERN.matcher(code).matches()) {
            throw new ServiceException("工具编码仅支持字母、数字、连字符与下划线", 400);
        }
        n.setToolCode(code);
        n.setToolName(requireText(entity.getToolName(), "工具名称", 50));
        String subjectCode = requireText(entity.getSubjectCode(), "所属科目", 30);
        String tenantId = tenantId();
        Long count = subjectMapper.selectCount(Wrappers.<FocusSubject>lambdaQuery()
            .eq(FocusSubject::getTenantId, tenantId)
            .eq(FocusSubject::getSubjectCode, subjectCode)
            .eq(FocusSubject::getDelFlag, FocusConstants.DEL_FLAG_NORMAL));
        if (count == null || count == 0) {
            throw new ServiceException("所属科目不存在：" + subjectCode, 400);
        }
        n.setSubjectCode(subjectCode);
        n.setPlayGuide(trimSize(entity.getPlayGuide(), "玩法说明", 500));
        n.setTrainHint(trimSize(entity.getTrainHint(), "训练目标提示", 300));
        n.setStatus(normalizeStatus(entity.getStatus()));
        n.setSortOrder(entity.getSortOrder());
        return n;
    }

    private String normalizeStatus(String raw) {
        String st = StrUtil.trimToNull(raw);
        if (st == null) {
            return "1";
        }
        if (!"0".equals(st) && !"1".equals(st)) {
            throw new ServiceException("状态不合法（1启用 / 0停用）", 400);
        }
        return st;
    }

    private void ensureSubjectCodeUnique(String tenantId, String code, Long excludeId) {
        Long count = subjectMapper.selectCount(Wrappers.<FocusSubject>lambdaQuery()
            .eq(FocusSubject::getTenantId, tenantId)
            .eq(FocusSubject::getDelFlag, FocusConstants.DEL_FLAG_NORMAL)
            .eq(FocusSubject::getSubjectCode, code)
            .ne(excludeId != null, FocusSubject::getId, excludeId));
        if (count != null && count > 0) {
            throw new ServiceException("科目编码已存在：" + code, 400);
        }
    }

    private void ensureToolCodeUnique(String tenantId, String code, Long excludeId) {
        Long count = toolMapper.selectCount(Wrappers.<FocusTrainTool>lambdaQuery()
            .eq(FocusTrainTool::getTenantId, tenantId)
            .eq(FocusTrainTool::getDelFlag, FocusConstants.DEL_FLAG_NORMAL)
            .eq(FocusTrainTool::getToolCode, code)
            .ne(excludeId != null, FocusTrainTool::getId, excludeId));
        if (count != null && count > 0) {
            throw new ServiceException("工具编码已存在：" + code, 400);
        }
    }

    private String requireText(String value, String label, int maxLen) {
        String text = StrUtil.trimToNull(value);
        if (text == null) {
            throw new ServiceException(label + "不能为空", 400);
        }
        if (text.length() > maxLen) {
            throw new ServiceException(label + "不能超过 " + maxLen + " 字", 400);
        }
        return text;
    }

    private String trimSize(String value, String label, int maxLen) {
        String text = StrUtil.trimToNull(value);
        if (text != null && text.length() > maxLen) {
            throw new ServiceException(label + "不能超过 " + maxLen + " 字", 400);
        }
        return text;
    }
}
