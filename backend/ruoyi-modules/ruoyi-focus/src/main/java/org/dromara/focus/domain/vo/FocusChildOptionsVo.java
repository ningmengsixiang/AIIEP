package org.dromara.focus.domain.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 儿童档案表单选项（归属部门 + 可选教师 / 治疗师 / 医师，供前端下拉选择）
 *
 * <p>租户管理员的角色不含 system:* 权限，前端不能直接调 /system/dept、/system/user，
 * 因此在 focus 模块内提供只读选项接口（T06 设计偏差已记录 S1 验收记录）。</p>
 *
 * @author aiep-focus
 */
@Data
public class FocusChildOptionsVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private List<DeptOption> depts = new ArrayList<>();

    private List<UserOption> users = new ArrayList<>();

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DeptOption implements Serializable {
        private static final long serialVersionUID = 1L;
        private Long deptId;
        private String deptName;
        private Long parentId;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class UserOption implements Serializable {
        private static final long serialVersionUID = 1L;
        private Long userId;
        private String userName;
        private String nickName;
        private Long deptId;
        /** 推荐的成员角色（按用户角色推断：1教师 2治疗师 3医师 4其他） */
        private String memberRole;
        /** 角色标识快照（逗号拼接，如 focus_teacher,focus_therapist） */
        private String roleKeys;
    }
}