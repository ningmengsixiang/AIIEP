package org.dromara.business.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import org.dromara.business.domain.PurchaseRequest;
import org.dromara.business.service.IPurchaseRequestService;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.flowable.service.FlowTabValidator;

/**
 * 预算校验页签必填校验:财务节点办理通过前,单据必须已填写预算核减意见
 */
@Component
public class PurchaseBudgetTabValidator implements FlowTabValidator {

    @Autowired
    private IPurchaseRequestService purchaseService;

    @Override
    public String tabKey() {
        return "budget";
    }

    @Override
    public void assertFilled(String businessKey, String processInstanceId) {
        PurchaseRequest purchaseRequest = purchaseService.selectPurchaseRequestByRequestNo(businessKey);
        if (purchaseRequest == null || StringUtils.isEmpty(purchaseRequest.getBudgetOpinion())) {
            throw new ServiceException("请先在「预算校验」页签填写预算核减意见再办理通过");
        }
    }
}
