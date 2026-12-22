package org.dromara.focus.service;

import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.focus.domain.bo.FocusChildActionBo;
import org.dromara.focus.domain.bo.FocusChildBo;
import org.dromara.focus.domain.bo.FocusChildMembersBo;
import org.dromara.focus.domain.vo.FocusChildArchiveCheckVo;
import org.dromara.focus.domain.vo.FocusChildDetailVo;
import org.dromara.focus.domain.vo.FocusChildDuplicateVo;
import org.dromara.focus.domain.vo.FocusChildExportVo;
import org.dromara.focus.domain.vo.FocusChildOptionsVo;
import org.dromara.focus.domain.vo.FocusChildProfileVo;
import org.dromara.focus.domain.vo.FocusChildSensitiveVo;
import org.dromara.focus.domain.vo.FocusChildVo;

import java.time.LocalDate;
import java.util.List;

/**
 * 儿童档案服务（F2.1 / F2.5 / F2.6，T06）
 *
 * @author aiep-focus
 */
public interface IFocusChildService {

    /** 分页列表（按 ChildScopeService 过滤，敏感字段脱敏） */
    TableDataInfo<FocusChildVo> queryPageList(FocusChildBo bo, PageQuery pageQuery);

    /** 详情（成员、同意摘要、计划摘要；先鉴权，无权 40303 并写审计） */
    FocusChildDetailVo queryDetail(Long id);

    /** 360° 全景档案：KPI、九维雷达、评估/训练曲线、计划目标、评量、观察与成长时间轴（先鉴权） */
    FocusChildProfileVo queryProfile(Long id);

    /** 查重：姓名 + 出生日期 + 证件后四位（命中仅提示，不硬拦） */
    List<FocusChildDuplicateVo> checkDuplicate(String name, LocalDate birthDate, String certTail);

    /** 建档：生成 child_no、加密敏感字段、建立主责关系，写审计 add */
    Long addChild(FocusChildBo bo);

    /** 修改基础信息（归档后只读；主责/成员走 saveMembers），写审计 edit */
    void editChild(FocusChildBo bo);

    /** 保存主责与团队成员（至少 1 名主责，否则 40011），同步 primary_user_id */
    void saveMembers(FocusChildMembersBo bo);

    /** 暂停（1 → 2，原因必填） */
    void pause(Long id, FocusChildActionBo bo);

    /** 恢复在训（2 → 1，同意须仍有效，否则 40301） */
    void resume(Long id);

    /** 结案（1/2 → 3，原因必填；返回档案完整性检查结果用于提示缺项） */
    FocusChildArchiveCheckVo close(Long id, FocusChildActionBo bo);

    /** 归档（3 → 4，全档只读；完整性未通过须确认忽略） */
    void archive(Long id, FocusChildActionBo bo);

    /** 作废（非归档 → 0，软删；存在执行中计划时拒绝） */
    void invalidate(Long id, FocusChildActionBo bo);

    /** 档案完整性检查（缺项列表） */
    FocusChildArchiveCheckVo archiveCheck(Long id);

    /** 导出档案包（PDF + JSON → ZIP → OSS，15 分钟预签名链接，写审计 export） */
    FocusChildExportVo exportArchive(Long id);

    /** 查看敏感字段明文（写审计 view_field） */
    FocusChildSensitiveVo querySensitive(Long id);

    /** 表单选项：本租户部门 + 可选用户（含推荐成员角色） */
    FocusChildOptionsVo queryOptions();
}