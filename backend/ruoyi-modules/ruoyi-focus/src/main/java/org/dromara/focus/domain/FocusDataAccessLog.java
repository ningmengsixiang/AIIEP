package org.dromara.focus.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/** 授权访问日志（表 focus_data_access_log，只追加，无 update_by / update_time） */
@Data
@TableName("focus_data_access_log")
public class FocusDataAccessLog implements Serializable {
    private static final long serialVersionUID = 1L;
    @TableId("id") private Long id;
    private String tenantId;
    private Long grantId;
    private Long childId;
    private String toTenantId;
    private Long userId;
    private String scopeKey;
    private Date accessTime;
    private String accessDesc;
    @TableLogic private String delFlag;
    private Long createDept;
    private Long createBy;
    private Date createTime;
}
