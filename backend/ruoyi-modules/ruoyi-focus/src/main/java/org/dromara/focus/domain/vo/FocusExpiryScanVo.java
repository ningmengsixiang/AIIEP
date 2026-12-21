package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;

/**
 * 计划到期扫描结果（focusExpiryReminderJobExecutor）
 *
 * @author aiep-focus
 */
@Data
public class FocusExpiryScanVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 扫描租户数 */
    private int tenants;
    /** 到期计划置为待复评数 */
    private int planOpened;
    /** 自动创建阶段评量数 */
    private int reviewsCreated;
    /** 计划到期前提醒数（14 天内） */
    private int planDueReminders;
    /** 短期目标到期前提醒数（7 天内） */
    private int goalDueReminders;
    /** 评量超期提醒数（next_review_date 已过且未确认评量） */
    private int reviewOverdueReminders;

    public void add(FocusExpiryScanVo other) {
        if (other == null) {
            return;
        }
        tenants += other.tenants;
        planOpened += other.planOpened;
        reviewsCreated += other.reviewsCreated;
        planDueReminders += other.planDueReminders;
        goalDueReminders += other.goalDueReminders;
        reviewOverdueReminders += other.reviewOverdueReminders;
    }

    public String summary() {
        return "租户 " + tenants + " 个，到期开评量 " + planOpened + " 个、自动生成评量 " + reviewsCreated
            + " 份，计划到期前 14 天提醒 " + planDueReminders + " 条，目标到期前 7 天提醒 "
            + goalDueReminders + " 条，评量超期提醒 " + reviewOverdueReminders + " 条";
    }
}