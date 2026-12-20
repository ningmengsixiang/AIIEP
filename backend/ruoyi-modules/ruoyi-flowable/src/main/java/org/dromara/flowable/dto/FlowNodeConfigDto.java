package org.dromara.flowable.dto;

import java.util.ArrayList;
import java.util.List;

/**
 * BPMN 用户任务节点配置(解析 flowable:taskButtons / flowable:nodeTabs 属性)
 */
public class FlowNodeConfigDto
{
    /** 未配置节点时的默认操作按钮 */
    public static final List<String> DEFAULT_BUTTONS = List.of("approve", "reject");

    /** 节点开放的操作按钮:approve / reject / transfer / delegate / addSign / removeSign */
    private List<String> buttons = new ArrayList<>();

    /** 驳回策略:any 任意历史节点 / previous 上一节点 / initiator 发起人 */
    private String rejectStrategy = "any";

    /** 节点附加业务页签(按角色过滤后返回前端) */
    private List<Tab> tabs = new ArrayList<>();

    public List<String> getButtons()
    {
        return buttons;
    }

    public void setButtons(List<String> buttons)
    {
        this.buttons = buttons;
    }

    public String getRejectStrategy()
    {
        return rejectStrategy;
    }

    public void setRejectStrategy(String rejectStrategy)
    {
        this.rejectStrategy = rejectStrategy;
    }

    public List<Tab> getTabs()
    {
        return tabs;
    }

    public void setTabs(List<Tab> tabs)
    {
        this.tabs = tabs;
    }

    /** 业务页签配置 */
    public static class Tab
    {
        /** 前端业务页签注册表 key,如 purchase-info / budget */
        private String key;

        /** 可见角色权限字符;为空表示所有办理人可见 */
        private List<String> roles = new ArrayList<>();

        /** 页签内容是否可编辑(预留,一期只读展示) */
        private Boolean editable;

        public String getKey()
        {
            return key;
        }

        public void setKey(String key)
        {
            this.key = key;
        }

        public List<String> getRoles()
        {
            return roles;
        }

        public void setRoles(List<String> roles)
        {
            this.roles = roles;
        }

        public Boolean getEditable()
        {
            return editable;
        }

        public void setEditable(Boolean editable)
        {
            this.editable = editable;
        }
    }
}
