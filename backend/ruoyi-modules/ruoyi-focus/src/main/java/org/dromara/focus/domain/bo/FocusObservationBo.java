package org.dromara.focus.domain.bo;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 观察记录新增 / 修改入参（POST /focus/observation、PUT /focus/observation/{id}）。
 *
 * @author aiep-focus
 */
@Data
public class FocusObservationBo implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    /** 儿童ID */
    private Long childId;

    /** 场景（1课堂 2训练 3家庭） */
    private String scene;

    /** 标签（字典 focus_obs_tag 多选编码） */
    private List<String> tags;

    /** 观察描述（≤2000 字） */
    private String content;

    /** 观察时间（yyyy-MM-dd HH:mm:ss 或 yyyy-MM-dd HH:mm） */
    private String obsTime;

    /** 关联训练场次业务ID（可空） */
    private String sessionId;

    /** 数据来源（1设备 2专业观察 3模拟数据；缺省 2） */
    private String dataSource;

    /** 备注（≤500 字） */
    private String remark;
}