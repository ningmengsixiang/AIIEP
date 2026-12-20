package org.dromara.focus.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.web.core.BaseController;
import org.dromara.focus.aspect.FocusAudit;
import org.dromara.focus.domain.bo.FocusAuditLogBo;
import org.dromara.focus.domain.vo.FocusAuditLogVo;
import org.dromara.focus.service.IFocusAuditLogService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 审计日志查询接口（F1.5 / SDD T04）。
 *
 * <p>只读接口：不提供删除 / 修改。每次查询（列表与详情）均通过 {@link FocusAudit} 切面
 * 写入 action=audit_query 的审计记录（AC-17）。</p>
 *
 * @author aiep-focus
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/focus/audit")
public class FocusAuditController extends BaseController {

    private final IFocusAuditLogService auditLogService;

    /** 审计日志分页查询（筛选：模块 / 动作 / 对象 / 操作人 / 结果 / 时间范围） */
    @SaCheckPermission("focus:audit:list")
    @FocusAudit(module = "audit", action = "audit_query", objType = "audit_log",
        objName = "审计日志查询", afterJson = "T(cn.hutool.json.JSONUtil).toJsonStr(#bo)")
    @GetMapping("/list")
    public TableDataInfo<FocusAuditLogVo> list(FocusAuditLogBo bo, PageQuery pageQuery) {
        return auditLogService.queryPageList(bo, pageQuery);
    }

    /** 审计日志详情（含前后 JSON 摘要） */
    @SaCheckPermission("focus:audit:list")
    @FocusAudit(module = "audit", action = "audit_query", objType = "audit_log",
        objId = "#id", objName = "审计日志详情")
    @GetMapping("/{id}")
    public R<FocusAuditLogVo> detail(@PathVariable Long id) {
        return R.ok(auditLogService.queryById(id));
    }
}