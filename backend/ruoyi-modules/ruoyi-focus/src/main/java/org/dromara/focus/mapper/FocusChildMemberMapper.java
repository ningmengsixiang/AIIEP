package org.dromara.focus.mapper;

import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.focus.domain.FocusChildMember;
import org.dromara.focus.domain.vo.FocusChildMemberVo;

import java.util.List;

/**
 * 儿童负责关系 Mapper
 *
 * @author aiep-focus
 */
public interface FocusChildMemberMapper extends BaseMapperPlus<FocusChildMember, FocusChildMemberVo> {

    /**
     * 查询某儿童的全部负责关系行（含已软删，供 replaceAll 复用被删行，避免 uk_member 唯一键冲突）。
     * 租户条件由多租户拦截器自动追加。
     */
    @Select("select * from focus_child_member where child_id = #{childId} order by id asc")
    List<FocusChildMember> selectAllIncludingDeleted(@Param("childId") Long childId);

    /**
     * 复用已软删行重新生效（@TableLogic 会为 wrapper update 追加 del_flag='0' 条件导致更新不到被软删行，故走原生 SQL）。
     * 租户条件由多租户拦截器自动追加。
     */
    @Update("update focus_child_member set member_role = #{memberRole}, is_primary = #{isPrimary}, "
        + "remark = #{remark}, del_flag = '0', update_time = now() where id = #{id}")
    int reactivate(@Param("id") Long id, @Param("memberRole") String memberRole,
                   @Param("isPrimary") String isPrimary, @Param("remark") String remark);
}
