package org.dromara.focus.service;

import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.focus.domain.bo.FocusMeetingArchiveBo;
import org.dromara.focus.domain.bo.FocusMeetingBo;
import org.dromara.focus.domain.bo.FocusMeetingSaveBo;
import org.dromara.focus.domain.vo.FocusMeetingVo;

/**
 * 团队会议服务接口（F4.5 / UC-16 / T15）
 *
 * @author aiep-focus
 */
public interface IFocusMeetingService {

    /** 会议分页列表（按儿童数据范围过滤） */
    TableDataInfo<FocusMeetingVo> queryPageList(FocusMeetingBo bo, PageQuery pageQuery);

    /** 会议详情 */
    FocusMeetingVo queryDetail(Long id);

    /** 新建会议（绑定计划 + 版本快照，参会人至少 2 人，初始待补充纪要） */
    Long create(FocusMeetingSaveBo bo);

    /** 修改会议（仅待补充纪要可改，不可跨计划） */
    void update(FocusMeetingSaveBo bo);

    /** 归档会议（纪要 / 决议必填，归档后只读） */
    void archive(Long id, FocusMeetingArchiveBo bo);
}