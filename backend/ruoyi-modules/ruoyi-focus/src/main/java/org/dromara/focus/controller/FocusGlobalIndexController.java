package org.dromara.focus.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.web.core.BaseController;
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
import org.dromara.focus.service.IFocusGlobalIndexService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 全域儿童主索引平台接口（F19.1 / AC-61 / T26）。
 *
 * <p>仅平台运营端（000000）可用：列表 / 详情 / 新建 / 疑似重复检测（仅提示）/
 * 人工复核合并 / 拆分 / 按审计快照回滚 / 挂接机构儿童档案。</p>
 *
 * @author aiep-focus
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/focus/platform/global-index")
public class FocusGlobalIndexController extends BaseController {

    private final IFocusGlobalIndexService globalIndexService;

    /** 主索引分页列表（支持姓名 / 手机号后四位 / GL 编号 / 状态 / 区域） */
    @SaCheckPermission("focus:globalIndex:query")
    @GetMapping("/list")
    public TableDataInfo<FocusGlobalIndexVo> list(FocusGlobalIndexBo bo, PageQuery pageQuery) {
        return globalIndexService.queryPageList(bo, pageQuery);
    }

    /** 主索引详情（脱敏 Key + 挂接档案 + 疑似重复候选） */
    @SaCheckPermission("focus:globalIndex:query")
    @GetMapping("/{id}")
    public R<FocusGlobalIndexDetailVo> detail(@PathVariable Long id) {
        return R.ok(globalIndexService.queryDetail(id));
    }

    /** 新建主索引（生成 GL-YYYY-######；命中匹配键只提示疑似重复，不自动合并） */
    @SaCheckPermission("focus:globalIndex:add")
    @Log(title = "全域主索引", businessType = BusinessType.INSERT)
    @PostMapping
    public R<FocusGlobalIndexCreateVo> add(@Valid @RequestBody FocusGlobalIndexCreateBo bo) {
        return R.ok(globalIndexService.create(bo));
    }

    /** 匹配键 + 辅助键检测疑似重复（仅返回脱敏候选，不合并） */
    @SaCheckPermission("focus:globalIndex:query")
    @PostMapping("/detect")
    public R<List<FocusGlobalIndexCandidateVo>> detect(@Valid @RequestBody FocusGlobalIndexDetectBo bo) {
        return R.ok(globalIndexService.detect(bo));
    }

    /** 人工复核合并（reason 必填；写快照 + 审计；发布 E48） */
    @SaCheckPermission("focus:globalIndex:merge")
    @Log(title = "全域主索引合并", businessType = BusinessType.UPDATE)
    @PostMapping("/merge")
    public R<FocusGlobalIndexMergeVo> merge(@Valid @RequestBody FocusGlobalIndexMergeBo bo) {
        return R.ok(globalIndexService.merge(bo));
    }

    /** 拆分挂接（reason 必填；恢复原主索引或新建独立主索引；发布 E49） */
    @SaCheckPermission("focus:globalIndex:split")
    @Log(title = "全域主索引拆分", businessType = BusinessType.UPDATE)
    @PostMapping("/split")
    public R<FocusGlobalIndexSplitVo> split(@Valid @RequestBody FocusGlobalIndexSplitBo bo) {
        return R.ok(globalIndexService.split(bo));
    }

    /** 按合并审计快照回滚（reason 必填） */
    @SaCheckPermission("focus:globalIndex:rollback")
    @Log(title = "全域主索引回滚", businessType = BusinessType.UPDATE)
    @PostMapping("/rollback")
    public R<FocusGlobalIndexRollbackVo> rollback(@Valid @RequestBody FocusGlobalIndexRollbackBo bo) {
        return R.ok(globalIndexService.rollback(bo));
    }

    /** 为机构儿童增加挂接（同租户同儿童仅 1 条有效挂接） */
    @SaCheckPermission("focus:globalIndex:add")
    @Log(title = "全域主索引挂接", businessType = BusinessType.INSERT)
    @PostMapping("/{id}/links")
    public R<Long> addLink(@PathVariable Long id, @Valid @RequestBody FocusGlobalIndexLinkBo bo) {
        return R.ok(globalIndexService.addLink(id, bo));
    }
}