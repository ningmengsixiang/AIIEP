package org.dromara.focus.service;

import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.focus.domain.bo.FocusGlobalIndexBo;
import org.dromara.focus.domain.bo.FocusGlobalIndexCreateBo;
import org.dromara.focus.domain.bo.FocusGlobalIndexDetectBo;
import org.dromara.focus.domain.bo.FocusGlobalIndexLinkBo;
import org.dromara.focus.domain.bo.FocusGlobalIndexMergeBo;
import org.dromara.focus.domain.bo.FocusGlobalIndexRollbackBo;
import org.dromara.focus.domain.bo.FocusGlobalIndexSplitBo;
import org.dromara.focus.domain.vo.FocusGlobalIndexCandidateVo;
import org.dromara.focus.domain.vo.FocusGlobalIndexCreateVo;
import org.dromara.focus.domain.vo.FocusGlobalIndexDetailVo;
import org.dromara.focus.domain.vo.FocusGlobalIndexMergeVo;
import org.dromara.focus.domain.vo.FocusGlobalIndexRollbackVo;
import org.dromara.focus.domain.vo.FocusGlobalIndexSplitVo;
import org.dromara.focus.domain.vo.FocusGlobalIndexVo;

import java.util.List;

/**
 * 全域儿童主索引服务（F19.1 / AC-61 / DS27 / T26）
 *
 * <p>仅平台运营端（租户 000000）可调用；合并 / 拆分 / 回滚强制原因 + 审计快照 + 可回滚；
 * 疑似重复只提示，不自动合并。</p>
 *
 * @author aiep-focus
 */
public interface IFocusGlobalIndexService {

    /** 主索引分页列表（脱敏，支持姓名 / 手机号后四位 / GL 编号 / 状态 / 区域） */
    TableDataInfo<FocusGlobalIndexVo> queryPageList(FocusGlobalIndexBo bo, PageQuery pageQuery);

    /** 主索引详情（脱敏 Key + 挂接档案 + 疑似重复候选） */
    FocusGlobalIndexDetailVo queryDetail(Long id);

    /** 新建主索引，生成 GL-YYYY-######；命中匹配键只返回脱敏候选并置标记 */
    FocusGlobalIndexCreateVo create(FocusGlobalIndexCreateBo bo);

    /** 匹配键 + 辅助键检测疑似重复（只提示，不自动合并；写 detect 审计） */
    List<FocusGlobalIndexCandidateVo> detect(FocusGlobalIndexDetectBo bo);

    /** 人工复核合并（快照 + reason + 审计，发布 E48） */
    FocusGlobalIndexMergeVo merge(FocusGlobalIndexMergeBo bo);

    /** 拆分挂接（恢复原主索引或新建独立主索引，发布 E49） */
    FocusGlobalIndexSplitVo split(FocusGlobalIndexSplitBo bo);

    /** 按合并审计快照回滚（reason 必填） */
    FocusGlobalIndexRollbackVo rollback(FocusGlobalIndexRollbackBo bo);

    /** 为机构儿童增加挂接（同租户同儿童仅 1 条有效挂接） */
    Long addLink(Long globalId, FocusGlobalIndexLinkBo bo);
}