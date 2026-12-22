package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 观察记录视图对象（F7.2 / T20）。
 *
 * @author aiep-focus
 */
@Data
public class FocusObservationVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private Long childId;
    private String childNo;
    private String childName;
    /** 场景（1课堂 2训练 3家庭） */
    private String scene;
    /** 标签编码列表 */
    private List<String> tags = new ArrayList<>();
    /** 观察描述 */
    private String content;
    /** 观察时间 */
    private Date obsTime;
    /** 关联训练场次业务ID */
    private String sessionId;
    /** 关联场次状态（0进行中 1完成 2中止） */
    private String sessionStatus;
    /** 关联场次开始时间 */
    private Date sessionStartTime;
    /** 记录人 */
    private Long recorderId;
    private String recorderName;
    /** 数据来源（1设备 2专业观察 3模拟数据） */
    private String dataSource;
    private String dataSourceLabel;
    private String remark;
    /** 镜像来源类型（4家庭 5学校；非空为只读镜像） */
    private String mirrorFromType;
    private Long mirrorFromId;
    private Boolean mirrorReadonly;
    /** 当前登录人是否可编辑（仅本人且 24 小时内） */
    private Boolean editable;
    private Date createTime;
    private Date updateTime;
}