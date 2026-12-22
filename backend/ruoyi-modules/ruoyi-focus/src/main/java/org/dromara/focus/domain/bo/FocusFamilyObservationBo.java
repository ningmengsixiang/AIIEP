package org.dromara.focus.domain.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/** 家长端家庭观察提交入参（T33） */
@Data
public class FocusFamilyObservationBo implements Serializable {
    private static final long serialVersionUID = 1L;

    @NotNull(message = "儿童ID不能为空")
    private Long childId;

    /** 1 家庭 / 2 外出 */
    @NotBlank(message = "场景不能为空")
    private String scene;

    /** 行为标签编码（1-6，多选至少 1 项） */
    private List<String> behaviorTags;

    @NotBlank(message = "频次或时长不能为空")
    @Size(max = 100, message = "频次或时长不能超过100字")
    private String freqOrDuration;

    @NotBlank(message = "观察表现不能为空")
    @Size(max = 1000, message = "观察表现不能超过1000字")
    private String contextDesc;

    /** 照片文件 ID（最多 6 张） */
    private List<String> photoFileIds;
}
