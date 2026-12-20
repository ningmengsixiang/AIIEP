package org.dromara.flowable.service;

/**
 * 业务页签必填校验扩展:流程模块按节点页签配置调用,业务模块实现具体校验
 */
public interface FlowTabValidator {

    /** 页签标识(与 BPMN nodeTabs 的 key 对应) */
    String tabKey();

    /** 办理通过前校验页签数据是否已填写,businessKey 为业务单号 */
    void assertFilled(String businessKey, String processInstanceId);
}
