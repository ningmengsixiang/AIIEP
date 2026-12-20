package org.dromara.focus.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * 业务编号序列（表 focus_number_seq，1 租户 × prefix × period 一行）
 *
 * <p>由 {@code FocusNumberSeqMapper.nextVal} 原子自增，不自增删除。</p>
 *
 * @author aiep-focus
 */
@Data
@TableName("focus_number_seq")
public class FocusNumberSeq implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    private String tenantId;

    /** 前缀（C/AS/IEP/IRP/SJ/RP/SM/CT/GR/RF/MT/RS/ST） */
    private String prefix;

    /** 周期段（0 不分周期 / yy / yymm） */
    private String period;

    /** 当前值（nextVal 执行后回填为最新值） */
    private Integer currentVal;

    private Date updateTime;
}