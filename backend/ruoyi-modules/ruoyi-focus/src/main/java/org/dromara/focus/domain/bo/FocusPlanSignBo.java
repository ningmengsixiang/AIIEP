package org.dromara.focus.domain.bo;

import lombok.Data;

import java.io.Serializable;

/**
 * 计划签字生效入参（POST /focus/plan/{id}/sign，F4.6 / AC-06）
 *
 * <p>监护人签字与机构签发必须同时具备；缺失由服务层统一返回 40904。</p>
 *
 * @author aiep-focus
 */
@Data
public class FocusPlanSignBo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 监护人签字 */
    private GuardianSign guardianSign;

    /** 机构签发 */
    private OrgSign orgSign;

    /** 监护人签字信息 */
    @Data
    public static class GuardianSign implements Serializable {

        private static final long serialVersionUID = 1L;

        /** 签字人姓名 */
        private String name;

        /** 与儿童关系 */
        private String relation;

        /** 签字时间（yyyy-MM-dd HH:mm:ss） */
        private String time;

        /** 签字件附件ID */
        private Long attachmentId;
    }

    /** 机构签发信息 */
    @Data
    public static class OrgSign implements Serializable {

        private static final long serialVersionUID = 1L;

        /** 签发人姓名 */
        private String name;

        /** 签发时间（yyyy-MM-dd HH:mm:ss） */
        private String time;
    }
}