package org.dromara.focus.mapper;

import org.apache.ibatis.annotations.Param;
import org.dromara.focus.domain.vo.FocusTimelineEventVo;

import java.util.Date;
import java.util.List;

/**
 * 儿童 360 时间轴聚合查询 Mapper（F19.2 / AC-62 / T30）。
 *
 * <p>9 类事件在 SQL 中 UNION ALL 聚合，由 Service 显式传入 tenantId 与 childId，
 * 并在 TenantHelper.ignore 中执行，确保跨机构已授权读取时租户隔离仍由参数严格控制。</p>
 *
 * @author aiep-focus
 */
public interface ChildTimelineMapper {

    List<FocusTimelineEventVo> selectTimelineEvents(@Param("tenantId") String tenantId,
                                                    @Param("childId") Long childId,
                                                    @Param("types") List<String> types,
                                                    @Param("beginTime") Date beginTime,
                                                    @Param("endTime") Date endTime,
                                                    @Param("limit") Integer limit);
}