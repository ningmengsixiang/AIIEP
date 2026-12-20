package org.dromara.focus.aspect;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 审计切面注解（F1.5 审计日志 / SDD T04）。
 *
 * <p>标注在需要自动写入 {@code focus_audit_log} 的方法上；方法执行成功后记 result=1，
 * 抛出异常记 result=0（含错误摘要）并原样抛出。对象 ID / 名称 / 前后摘要支持 SpEL，
 * 可用变量为方法形参名与 {@code #result}（仅成功返回后可用）。</p>
 *
 * @author aiep-focus
 */
@Documented
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface FocusAudit {

    /** 模块（child/assessment/plan/report/org/audit...） */
    String module();

    /** 动作（view_field/add/edit/remove/invalidate/review/sign/revise/export/grant/read_cross/audit_query...） */
    String action();

    /** 对象类型（缺省同 module） */
    String objType() default "";

    /** 对象 ID（SpEL 如 {@code "#id"}、{@code "#bo.id"}；不含 # 时按字面量） */
    String objId() default "";

    /** 对象名称快照（SpEL 如 {@code "#bo.orgName"}） */
    String objName() default "";

    /** 变更前摘要（SpEL） */
    String beforeJson() default "";

    /** 变更后摘要（SpEL 如 {@code "T(cn.hutool.json.JSONUtil).toJsonStr(#bo)"}） */
    String afterJson() default "";
}