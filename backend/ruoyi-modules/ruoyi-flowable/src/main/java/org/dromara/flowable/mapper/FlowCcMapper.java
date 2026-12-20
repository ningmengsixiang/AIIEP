package org.dromara.flowable.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Param;

import org.dromara.flowable.domain.FlowCc;

/**
 * 流程抄送 Mapper
 */
public interface FlowCcMapper
{
    /** 新增抄送记录 */
    int insertFlowCc(FlowCc flowCc);

    /** 查询我的抄送(按接收人,可筛已读状态) */
    List<FlowCc> selectCcList(FlowCc flowCc);

    /** 未读抄送数量 */
    int selectUnreadCount(@Param("receiver") String receiver);

    /** 标记已读(仅本人未读记录) */
    int markRead(@Param("receiver") String receiver, @Param("ids") Long[] ids);

    /** 指定实例是否存在发给某人的抄送(详情查看放行用) */
    int countByReceiver(@Param("instanceId") String instanceId, @Param("receiver") String receiver);
}
