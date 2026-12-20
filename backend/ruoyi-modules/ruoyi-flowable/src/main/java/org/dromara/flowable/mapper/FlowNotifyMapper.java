package org.dromara.flowable.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Param;

import org.dromara.flowable.domain.FlowNotify;

/**
 * 流程通知(催办) 数据层
 */
public interface FlowNotifyMapper
{
    int insertFlowNotify(FlowNotify flowNotify);

    List<FlowNotify> selectNotifyList(FlowNotify query);

    int selectUnreadCount(@Param("receiver") String receiver);

    int markRead(@Param("receiver") String receiver, @Param("ids") Long[] ids);

    /** 候选组(=角色 roleKey)解析为正常用户 userId */
    List<String> selectUserIdsByRoleKeys(@Param("roleKeys") List<String> roleKeys);
}
