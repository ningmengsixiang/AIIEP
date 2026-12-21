package org.dromara.focus.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.focus.constant.FocusConstants;
import org.dromara.focus.domain.FocusTemplate;
import org.dromara.focus.domain.bo.FocusTemplateBo;
import org.dromara.focus.domain.vo.FocusTemplateVo;
import org.dromara.focus.mapper.FocusTemplateMapper;
import org.dromara.focus.service.AuditRecorder;
import org.dromara.focus.service.IFocusTemplateService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 模板配置服务实现（F4.12 / F12.3 / T16）。
 *
 * <p>模板按 {@code tpl_type} 区分 IEP / 报告 / 评估表 / 同意书 / 家长版报告，五类共用
 * {@code focus_template}，同租户同类型版本唯一。强制字段保护分三层：</p>
 * <ol>
 *   <li>新增：{@code locked_fields} 必须包含该模板类型的系统强制字段基线；</li>
 *   <li>修改：{@code locked_fields} 不可删除或修改（只能沿用原值）；{@code tpl_type / version} 不可修改；</li>
 *   <li>内容：{@code contentJson.sections} 章节可调整顺序与说明文字，但全部强制字段必须至少出现在一个章节的
 *       {@code fields} 中，缺失则 400「强制字段不可删除：缺少 ...」。</li>
 * </ol>
 *
 * @author aiep-focus
 */
@RequiredArgsConstructor
@Service
public class FocusTemplateServiceImpl implements IFocusTemplateService {

    private static final String STATUS_NORMAL = "0";
    private static final String STATUS_DISABLED = "1";
    private static final int MAX_SECTIONS = 30;
    private static final int MAX_FIELDS_PER_SECTION = 100;
    private static final int MAX_CONTENT_LENGTH = 20000;
    private static final int AUDIT_JSON_MAX = 2000;
    private static final Pattern KEY_PATTERN = Pattern.compile("^[A-Za-z0-9_-]+$");
    private static final Pattern VERSION_PATTERN = Pattern.compile("^[A-Za-z0-9._-]+$");

    private static final Map<String, String> TPL_TYPE_NAMES = Map.of(
        "1", "IEP",
        "2", "报告",
        "3", "评估表",
        "4", "同意书",
        "5", "家长版报告"
    );

    /** 各模板类型系统强制字段基线（与 T02 母版种子 locked_fields 对齐） */
    private static final Map<String, List<String>> BASE_LOCKED_FIELDS = Map.of(
        "1", List.of("plan_no", "child_name", "plan_type", "start_date", "end_date",
            "team_members", "goals", "services", "review_cycle"),
        "2", List.of("report_no", "child_name", "period", "assess_summary", "goal_progress",
            "training_summary", "next_suggest", "disclaimer"),
        "3", List.of("assessment_no", "child_name", "assess_type", "dimension_scores",
            "observations", "disclaimer"),
        "4", List.of("consent_no", "child_name", "scope", "expire_date", "signer", "disclaimer"),
        "5", List.of("child_name", "period", "summary", "home_suggest", "disclaimer")
    );

    private final FocusTemplateMapper templateMapper;
    private final AuditRecorder auditRecorder;

    @Override
    public List<FocusTemplateVo> queryTemplateList(String keyword, String tplType, String status) {
        String tenantId = tenantId();
        String type = StrUtil.trimToNull(tplType);
        String st = StrUtil.trimToNull(status);
        String kw = StrUtil.trimToNull(keyword);
        if (type != null && !TPL_TYPE_NAMES.containsKey(type)) {
            throw new ServiceException("模板类型只能为 1 IEP / 2 报告 / 3 评估表 / 4 同意书 / 5 家长版报告", 400);
        }
        if (st != null && !STATUS_NORMAL.equals(st) && !STATUS_DISABLED.equals(st)) {
            throw new ServiceException("状态不合法（0正常 / 1停用）", 400);
        }
        List<FocusTemplate> list = templateMapper.selectList(Wrappers.<FocusTemplate>lambdaQuery()
            .eq(FocusTemplate::getTenantId, tenantId)
            .eq(type != null, FocusTemplate::getTplType, type)
            .eq(st != null, FocusTemplate::getStatus, st)
            .and(kw != null, w -> w.like(FocusTemplate::getTplName, kw)
                .or().like(FocusTemplate::getVersion, kw))
            .orderByAsc(FocusTemplate::getTplType)
            .orderByAsc(FocusTemplate::getId));
        List<FocusTemplateVo> result = new ArrayList<>();
        for (FocusTemplate item : list) {
            result.add(toVo(item));
        }
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long addTemplate(FocusTemplateBo bo) {
        String tenantId = tenantId();
        String tplType = normalizeTplType(bo.getTplType());
        String tplName = requireText(bo.getTplName(), "模板名称", 100);
        String version = requireVersion(bo.getVersion());
        String status = normalizeStatus(bo.getStatus(), STATUS_NORMAL);
        List<String> baseFields = BASE_LOCKED_FIELDS.get(tplType);
        List<String> providedLocked = normalizeLockedFields(bo.getLockedFields());
        List<String> lockedFields;
        if (providedLocked.isEmpty()) {
            lockedFields = new ArrayList<>(baseFields);
        } else {
            List<String> missing = baseFields.stream().filter(f -> !providedLocked.contains(f)).toList();
            if (!missing.isEmpty()) {
                throw new ServiceException("强制字段不可删除或缺失：" + String.join(",", missing), 400);
            }
            lockedFields = providedLocked;
        }
        String contentJson = normalizeContentJson(bo.getContentJson(), lockedFields);
        Long exists = templateMapper.selectCount(Wrappers.<FocusTemplate>lambdaQuery()
            .eq(FocusTemplate::getTenantId, tenantId)
            .eq(FocusTemplate::getTplType, tplType)
            .eq(FocusTemplate::getVersion, version));
        if (exists != null && exists > 0) {
            throw new ServiceException("该模板类型与版本已存在：" + typeName(tplType) + " v" + version, 400);
        }

        FocusTemplate entity = new FocusTemplate();
        entity.setTenantId(tenantId);
        entity.setTplType(tplType);
        entity.setTplName(tplName);
        entity.setVersion(version);
        entity.setContentJson(contentJson);
        entity.setLockedFields(joinLockedFields(lockedFields));
        entity.setStatus(status);
        entity.setDelFlag(FocusConstants.DEL_FLAG_NORMAL);
        templateMapper.insert(entity);

        auditRecorder.record(tenantId, "config", "add", "template", String.valueOf(entity.getId()),
            objectName(entity), null, snapshotJson(entity), "1", null);
        return entity.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void editTemplate(FocusTemplateBo bo) {
        String tenantId = tenantId();
        if (bo.getId() == null) {
            throw new ServiceException("模板ID不能为空", 400);
        }
        FocusTemplate existing = templateMapper.selectOne(Wrappers.<FocusTemplate>lambdaQuery()
            .eq(FocusTemplate::getId, bo.getId())
            .eq(FocusTemplate::getTenantId, tenantId));
        if (existing == null) {
            throw new ServiceException("模板不存在", 404);
        }
        String tplType = normalizeTplType(bo.getTplType());
        String version = requireVersion(bo.getVersion());
        if (!Objects.equals(existing.getTplType(), tplType) || !Objects.equals(existing.getVersion(), version)) {
            throw new ServiceException("模板类型与版本创建后不可修改，请新建版本", 400);
        }
        String tplName = requireText(bo.getTplName(), "模板名称", 100);
        String status = normalizeStatus(bo.getStatus(), existing.getStatus() == null ? STATUS_NORMAL : existing.getStatus());
        if (STATUS_DISABLED.equals(status) && !STATUS_DISABLED.equals(existing.getStatus())) {
            Long otherActive = templateMapper.selectCount(Wrappers.<FocusTemplate>lambdaQuery()
                .eq(FocusTemplate::getTenantId, tenantId)
                .eq(FocusTemplate::getTplType, existing.getTplType())
                .eq(FocusTemplate::getStatus, STATUS_NORMAL)
                .ne(FocusTemplate::getId, existing.getId()));
            if (otherActive == null || otherActive == 0) {
                throw new ServiceException("同类型模板至少保留一个启用版本，请先新增并启用新版本", 400);
            }
        }
        List<String> existingLocked = splitLockedFields(existing.getLockedFields());
        if (existingLocked.isEmpty()) {
            existingLocked = new ArrayList<>(BASE_LOCKED_FIELDS.get(existing.getTplType()));
        }
        List<String> submittedLocked = normalizeLockedFields(bo.getLockedFields());
        if (!submittedLocked.isEmpty()
            && !new LinkedHashSet<>(submittedLocked).equals(new LinkedHashSet<>(existingLocked))) {
            throw new ServiceException("强制字段不可删除或修改", 400);
        }
        String contentJson = normalizeContentJson(bo.getContentJson(), existingLocked);
        Map<String, Object> before = snapshot(existing);

        templateMapper.update(new FocusTemplate(), Wrappers.<FocusTemplate>lambdaUpdate()
            .eq(FocusTemplate::getId, existing.getId())
            .eq(FocusTemplate::getTenantId, tenantId)
            .set(FocusTemplate::getTplName, tplName)
            .set(FocusTemplate::getContentJson, contentJson)
            .set(FocusTemplate::getStatus, status)
            .set(FocusTemplate::getUpdateTime, new Date()));

        existing.setTplName(tplName);
        existing.setContentJson(contentJson);
        existing.setStatus(status);
        auditRecorder.record(tenantId, "config", "edit", "template", String.valueOf(existing.getId()),
            objectName(existing), truncateJson(JSONUtil.toJsonStr(before)), snapshotJson(existing), "1", null);
    }

    /**
     * 校验并规范化模板内容 JSON；章节可调整顺序与说明文字，但必须保留全部强制字段。
     */
    private String normalizeContentJson(String contentJson, List<String> lockedFields) {
        if (StrUtil.isBlank(contentJson)) {
            throw new ServiceException("模板内容不能为空", 400);
        }
        if (contentJson.length() > MAX_CONTENT_LENGTH) {
            throw new ServiceException("模板内容不能超过 20000 字", 400);
        }
        JSONObject root;
        try {
            Object parsed = JSONUtil.parse(contentJson);
            if (!(parsed instanceof JSONObject obj)) {
                throw new ServiceException("模板内容须为 JSON 对象", 400);
            }
            root = obj;
        } catch (ServiceException e) {
            throw e;
        } catch (Exception e) {
            throw new ServiceException("模板内容须为合法 JSON 对象", 400);
        }
        String engine = root.getStr("engine");
        if (StrUtil.isBlank(engine)) {
            root.set("engine", "html");
        }
        JSONArray rawSections = root.getJSONArray("sections");
        if (rawSections == null || rawSections.isEmpty()) {
            throw new ServiceException("模板章节不能为空，请至少配置 1 个章节", 400);
        }
        if (rawSections.size() > MAX_SECTIONS) {
            throw new ServiceException("模板章节不能超过 " + MAX_SECTIONS + " 个", 400);
        }
        Set<String> sectionKeys = new LinkedHashSet<>();
        Set<String> coveredFields = new LinkedHashSet<>();
        JSONArray sections = new JSONArray();
        for (int i = 0; i < rawSections.size(); i++) {
            Object rawPart = rawSections.get(i);
            if (!(rawPart instanceof JSONObject part)) {
                throw new ServiceException("第 " + (i + 1) + " 个模板章节须为 JSON 对象", 400);
            }
            String key = StrUtil.trimToNull(part.getStr("key"));
            if (key == null) {
                throw new ServiceException("第 " + (i + 1) + " 个章节缺少键（key）", 400);
            }
            if (key.length() > 30 || !KEY_PATTERN.matcher(key).matches()) {
                throw new ServiceException("第 " + (i + 1) + " 个章节键不合法（字母/数字/-/_，最多 30 字）", 400);
            }
            if (!sectionKeys.add(key)) {
                throw new ServiceException("模板章节键重复：" + key, 400);
            }
            String title = StrUtil.trimToNull(part.getStr("title"));
            if (title == null) {
                throw new ServiceException("章节「" + key + "」标题不能为空", 400);
            }
            if (title.length() > 100) {
                throw new ServiceException("章节「" + key + "」标题不能超过 100 字", 400);
            }
            String description = StrUtil.trimToNull(part.getStr("description"));
            if (description != null && description.length() > 500) {
                throw new ServiceException("章节「" + key + "」说明文字不能超过 500 字", 400);
            }
            JSONArray rawFields = part.getJSONArray("fields");
            List<String> fields = new ArrayList<>();
            Set<String> seen = new LinkedHashSet<>();
            if (rawFields != null) {
                if (rawFields.size() > MAX_FIELDS_PER_SECTION) {
                    throw new ServiceException("章节「" + key + "」字段不能超过 " + MAX_FIELDS_PER_SECTION + " 个", 400);
                }
                for (int j = 0; j < rawFields.size(); j++) {
                    String field = StrUtil.trimToNull(rawFields.getStr(j));
                    if (field == null) {
                        continue;
                    }
                    if (field.length() > 50 || !KEY_PATTERN.matcher(field).matches()) {
                        throw new ServiceException("章节「" + key + "」字段编码不合法：" + field, 400);
                    }
                    if (seen.add(field)) {
                        fields.add(field);
                    }
                }
            }
            coveredFields.addAll(fields);
            JSONObject normalized = new JSONObject(true);
            normalized.set("key", key);
            normalized.set("title", title);
            if (description != null) {
                normalized.set("description", description);
            }
            normalized.set("fields", fields);
            sections.add(normalized);
        }
        List<String> missing = lockedFields.stream().filter(f -> !coveredFields.contains(f)).toList();
        if (!missing.isEmpty()) {
            throw new ServiceException("强制字段不可删除：缺少 " + String.join(",", missing), 400);
        }
        root.set("sections", sections);
        String normalizedJson = JSONUtil.toJsonStr(root);
        if (normalizedJson.length() > MAX_CONTENT_LENGTH) {
            throw new ServiceException("模板内容不能超过 20000 字", 400);
        }
        return normalizedJson;
    }

    private FocusTemplateVo toVo(FocusTemplate entity) {
        FocusTemplateVo vo = BeanUtil.copyProperties(entity, FocusTemplateVo.class);
        vo.setTplTypeName(typeName(entity.getTplType()));
        vo.setLockedFieldList(splitLockedFields(entity.getLockedFields()));
        vo.setLockedFields(joinLockedFields(vo.getLockedFieldList()));
        vo.setSectionCount(parseSectionCount(entity.getContentJson()));
        return vo;
    }

    private int parseSectionCount(String contentJson) {
        if (StrUtil.isBlank(contentJson)) {
            return 0;
        }
        try {
            JSONArray sections = JSONUtil.parseObj(contentJson).getJSONArray("sections");
            return sections == null ? 0 : sections.size();
        } catch (Exception e) {
            return 0;
        }
    }

    private String normalizeTplType(String raw) {
        String type = StrUtil.trimToNull(raw);
        if (type == null) {
            throw new ServiceException("模板类型不能为空", 400);
        }
        if (!TPL_TYPE_NAMES.containsKey(type)) {
            throw new ServiceException("模板类型只能为 1 IEP / 2 报告 / 3 评估表 / 4 同意书 / 5 家长版报告", 400);
        }
        return type;
    }

    private String requireVersion(String raw) {
        String version = StrUtil.trimToNull(raw);
        if (version == null) {
            throw new ServiceException("版本不能为空", 400);
        }
        if (version.length() > 20) {
            throw new ServiceException("版本不能超过 20 字", 400);
        }
        if (!VERSION_PATTERN.matcher(version).matches()) {
            throw new ServiceException("版本仅支持字母、数字、点、连字符与下划线", 400);
        }
        return version;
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

    private String normalizeStatus(String raw, String defaultStatus) {
        String status = StrUtil.isBlank(raw) ? defaultStatus : StrUtil.trim(raw);
        if (!STATUS_NORMAL.equals(status) && !STATUS_DISABLED.equals(status)) {
            throw new ServiceException("状态不合法（0正常 / 1停用）", 400);
        }
        return status;
    }

    private List<String> normalizeLockedFields(String raw) {
        List<String> list = splitLockedFields(raw);
        if (list.size() > 60) {
            throw new ServiceException("锁定字段数量过多（最多 60 个）", 400);
        }
        for (String field : list) {
            if (field.length() > 50 || !KEY_PATTERN.matcher(field).matches()) {
                throw new ServiceException("锁定字段编码不合法：" + field, 400);
            }
        }
        return list;
    }

    private List<String> splitLockedFields(String raw) {
        if (StrUtil.isBlank(raw)) {
            return new ArrayList<>();
        }
        Set<String> set = new LinkedHashSet<>();
        for (String part : raw.split("[,，]")) {
            String field = StrUtil.trimToNull(part);
            if (field != null) {
                set.add(field);
            }
        }
        return new ArrayList<>(set);
    }

    private String joinLockedFields(List<String> fields) {
        if (fields == null || fields.isEmpty()) {
            return null;
        }
        String joined = fields.stream().map(StrUtil::trim).filter(StrUtil::isNotBlank)
            .distinct().collect(Collectors.joining(","));
        if (joined.length() > 500) {
            throw new ServiceException("锁定字段不能超过 500 字", 400);
        }
        return joined;
    }

    private String typeName(String tplType) {
        return TPL_TYPE_NAMES.getOrDefault(tplType, tplType);
    }

    private String objectName(FocusTemplate t) {
        return StrUtil.subPre(typeName(t.getTplType()) + " v" + t.getVersion() + " " + t.getTplName(), 100);
    }

    private Map<String, Object> snapshot(FocusTemplate t) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", t.getId());
        m.put("tplType", t.getTplType());
        m.put("tplName", t.getTplName());
        m.put("version", t.getVersion());
        m.put("contentJson", t.getContentJson());
        m.put("lockedFields", t.getLockedFields());
        m.put("status", t.getStatus());
        return m;
    }

    private String snapshotJson(FocusTemplate t) {
        return truncateJson(JSONUtil.toJsonStr(snapshot(t)));
    }

    private static String truncateJson(String json) {
        return json == null ? null : StrUtil.subPre(json, AUDIT_JSON_MAX);
    }

    private String tenantId() {
        String t = TenantHelper.getTenantId();
        if (StrUtil.isBlank(t)) {
            throw new ServiceException("无法获取当前租户", 400);
        }
        return t;
    }
}