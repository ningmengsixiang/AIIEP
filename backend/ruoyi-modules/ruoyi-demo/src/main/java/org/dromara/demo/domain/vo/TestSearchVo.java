package org.dromara.demo.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.common.translation.annotation.Translation;
import org.dromara.common.translation.constant.TransConstant;
import org.dromara.demo.domain.TestSearch;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 测试搜索视图对象 test_search
 */
@Data
@AutoMapper(target = TestSearch.class)
public class TestSearchVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long id;

    private String searchKey;

    private String subject;

    private String category;

    private String level;

    private String status;

    private String source;

    private String region;

    private Long deptId;

    @Translation(type = TransConstant.DEPT_ID_TO_NAME, mapper = "deptId")
    private String deptName;

    private Long userId;

    @Translation(type = TransConstant.USER_ID_TO_NAME, mapper = "userId")
    private String userName;

    private BigDecimal amount;

    private Integer score;

    private String urgent;

    private String tags;

    private Date createTime;

    private Long createBy;

    @Translation(type = TransConstant.USER_ID_TO_NAME, mapper = "createBy")
    private String createByName;

}
