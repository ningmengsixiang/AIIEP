package org.dromara.focus.service;

import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.focus.domain.bo.FocusObservationBo;
import org.dromara.focus.domain.vo.FocusObservationVo;

/**
 * 观察记录聚合服务接口（ObservationRecord，F7.2 / T20）。
 */
public interface IFocusObservationService {

    /** 观察记录分页列表（按儿童数据范围过滤） */
    TableDataInfo<FocusObservationVo> queryPageList(Long childId, String scene, String tag,
                                                    String from, String to, String keyword, PageQuery pageQuery);

    /** 观察记录详情 */
    FocusObservationVo queryDetail(Long id);

    /** 新增观察记录（ConsentGuard + 数据范围） */
    FocusObservationVo add(FocusObservationBo bo);

    /** 修改观察记录（仅本人 24 小时内 + ConsentGuard） */
    FocusObservationVo update(Long id, FocusObservationBo bo);

    /** 软删观察记录（记录删除原因，保留痕迹） */
    void remove(Long id, String reason);
}