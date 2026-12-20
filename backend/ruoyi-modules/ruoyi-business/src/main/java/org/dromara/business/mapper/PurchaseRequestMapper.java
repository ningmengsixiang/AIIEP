package org.dromara.business.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Param;

import org.dromara.business.domain.PurchaseRequest;

/**
 * 采购申请 数据层
 */
public interface PurchaseRequestMapper {

    PurchaseRequest selectPurchaseRequestById(Long id);

    PurchaseRequest selectPurchaseRequestByRequestNo(String requestNo);

    List<PurchaseRequest> selectPurchaseRequestList(PurchaseRequest query);

    int insertPurchaseRequest(PurchaseRequest purchaseRequest);

    int updatePurchaseRequest(PurchaseRequest purchaseRequest);

    int deletePurchaseRequestByIds(Long[] ids);

    int countToday();

    int updateStatusByProcessInstanceId(@Param("processInstanceId") String processInstanceId,
            @Param("status") String status);

    int updatePurchaseBudget(@Param("id") Long id, @Param("opinion") String opinion,
            @Param("checkBy") String checkBy);
}
