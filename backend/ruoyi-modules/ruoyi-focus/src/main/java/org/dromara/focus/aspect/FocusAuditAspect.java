package org.dromara.focus.aspect;

import cn.hutool.core.util.StrUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.dromara.common.core.utils.SpringUtils;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.focus.service.AuditRecorder;
import org.springframework.context.expression.BeanFactoryResolver;
import org.springframework.context.expression.MethodBasedEvaluationContext;
import org.springframework.core.DefaultParameterNameDiscoverer;
import org.springframework.core.ParameterNameDiscoverer;
import org.springframework.expression.Expression;
import org.springframework.expression.ExpressionParser;
import org.springframework.expression.ParserContext;
import org.springframework.expression.common.TemplateParserContext;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.stereotype.Component;

import java.lang.reflect.Method;

/**
 * {@link FocusAudit} 审计切面：围绕被注解方法自动写 focus_audit_log（F1.5 / SDD T04）。
 *
 * <ul>
 *   <li>方法正常返回 → result=1；抛出异常 → result=0 且记录 errorMsg，异常原样抛出；</li>
 *   <li>租户取 {@link TenantHelper#getTenantId()}（动态租户优先，其次登录租户）；</li>
 *   <li>操作人 / 角色 / IP 由 {@link AuditRecorder} 从登录态与请求上下文补齐。</li>
 * </ul>
 *
 * @author aiep-focus
 */
@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class FocusAuditAspect {

    private static final int MAX_OBJ_ID = 64;
    private static final int MAX_OBJ_NAME = 100;
    private static final int MAX_JSON = 2000;
    private static final int MAX_ERROR = 500;

    private final AuditRecorder auditRecorder;

    private final ExpressionParser parser = new SpelExpressionParser();
    private final ParserContext parserContext = new TemplateParserContext();
    private final ParameterNameDiscoverer parameterNameDiscoverer = new DefaultParameterNameDiscoverer();

    @Around("@annotation(focusAudit)")
    public Object around(ProceedingJoinPoint point, FocusAudit focusAudit) throws Throwable {
        String objType = StringUtils.isNotBlank(focusAudit.objType()) ? focusAudit.objType() : focusAudit.module();
        String objId = eval(point, focusAudit.objId(), null, MAX_OBJ_ID);
        String objName = eval(point, focusAudit.objName(), null, MAX_OBJ_NAME);
        String beforeJson = eval(point, focusAudit.beforeJson(), null, MAX_JSON);

        Object result;
        try {
            result = point.proceed();
        } catch (Throwable e) {
            String errorMsg = StrUtil.subPre(StringUtils.defaultString(e.getMessage(), e.getClass().getSimpleName()), MAX_ERROR);
            auditRecorder.record(TenantHelper.getTenantId(), focusAudit.module(), focusAudit.action(), objType,
                eval(point, focusAudit.objId(), null, MAX_OBJ_ID),
                eval(point, focusAudit.objName(), null, MAX_OBJ_NAME),
                beforeJson, null, "0", errorMsg);
            throw e;
        }

        // 返回后重新求值：允许表达式引用 #result（如新增接口返回主键 id）
        String finalObjId = StringUtils.isNotBlank(objId) ? objId : eval(point, focusAudit.objId(), result, MAX_OBJ_ID);
        String finalObjName = StringUtils.isNotBlank(objName) ? objName : eval(point, focusAudit.objName(), result, MAX_OBJ_NAME);
        String afterJson = eval(point, focusAudit.afterJson(), result, MAX_JSON);
        auditRecorder.record(TenantHelper.getTenantId(), focusAudit.module(), focusAudit.action(), objType,
            finalObjId, finalObjName, beforeJson, afterJson, "1", null);
        return result;
    }

    /**
     * 解析注解中的表达式（SpEL）；解析失败仅告警不阻断业务。
     */
    private String eval(ProceedingJoinPoint point, String expression, Object result, int maxLength) {
        if (StringUtils.isBlank(expression)) {
            return null;
        }
        // 不含表达式变量时按字面量处理
        if (!StringUtils.containsAny(expression, "#", "T(")) {
            return StrUtil.subPre(expression, maxLength);
        }
        try {
            MethodSignature signature = (MethodSignature) point.getSignature();
            Method method = signature.getMethod();
            MethodBasedEvaluationContext context =
                new MethodBasedEvaluationContext(null, method, point.getArgs(), parameterNameDiscoverer);
            context.setBeanResolver(new BeanFactoryResolver(SpringUtils.getBeanFactory()));
            if (result != null) {
                context.setVariable("result", result);
            }
            Expression exp;
            if (StringUtils.startsWith(expression, parserContext.getExpressionPrefix())
                && StringUtils.endsWith(expression, parserContext.getExpressionSuffix())) {
                exp = parser.parseExpression(expression, parserContext);
            } else {
                exp = parser.parseExpression(expression);
            }
            Object value = exp.getValue(context);
            if (value == null) {
                return null;
            }
            return StrUtil.subPre(String.valueOf(value), maxLength);
        } catch (Exception e) {
            log.warn("FocusAudit 表达式解析失败 expr={} err={}", expression, e.getMessage());
            return null;
        }
    }
}