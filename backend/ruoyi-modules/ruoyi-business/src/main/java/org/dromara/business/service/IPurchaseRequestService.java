package org.dromara.business.service;

import java.util.List;

import org.dromara.business.domain.PurchaseRequest;

/**
 * 采购申请 服务层
 */
public interface IPurchaseRequestService {

    List<PurchaseRequest> selectPurchaseRequestList(PurchaseRequest query);

    PurchaseRequest selectPurchaseRequestById(Long id);

    PurchaseRequest selectPurchaseRequestByRequestNo(String requestNo);

    int insertPurchaseRequest(PurchaseRequest purchaseRequest);

    int updatePurchaseRequest(PurchaseRequest purchaseRequest);

    int deletePurchaseRequestByIds(Long[] ids);

    void updateStatusByProcessInstanceId(String processInstanceId, String status);

    void updatePurchaseBudget(Long id, String opinion, String checkBy);
}
