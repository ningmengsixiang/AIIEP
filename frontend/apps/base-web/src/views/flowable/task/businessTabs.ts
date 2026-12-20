import type { Component } from 'vue';

import type { FlowNodeTab } from '#/api/flowable';

import BudgetTabPanel from '../../business/purchase/BudgetTabPanel.vue';
import PurchaseTabPanel from '../../business/purchase/PurchaseTabPanel.vue';

/** 流程业务页签定义:按流程定义 key 注册,页面通过 businessKey 自行加载业务数据 */
export interface BusinessTabDef {
  component: Component;
  /** 默认页签:不依赖节点配置,所有办理人可见(如单据信息) */
  defaultVisible?: boolean;
  key: string;
  title: string;
}

/** 流程级注册信息:页面标题、发起人节点(隐藏流程按钮)、业务页签清单 */
export interface BusinessProcessDef {
  displayName: string;
  /** 发起人修改节点:统一页在此时只保留业务侧保存/提交 */
  submitNodeKeys: string[];
  tabs: BusinessTabDef[];
}

/** 解析后的页签:editable 取自节点配置(roles 已由后端过滤) */
export interface ResolvedBusinessTab extends BusinessTabDef {
  editable: boolean;
}

const registry: Record<string, BusinessProcessDef> = {
  purchase_approval: {
    displayName: '采购申请审批',
    submitNodeKeys: ['submitApply'],
    tabs: [
      {
        component: PurchaseTabPanel,
        defaultVisible: true,
        key: 'purchase-info',
        title: '采购信息',
      },
      {
        component: BudgetTabPanel,
        key: 'budget',
        title: '预算校验',
      },
    ],
  },
};

/** 流程注册信息(未注册的流程返回 undefined) */
export function processMeta(
  processDefinitionKey: string,
): BusinessProcessDef | undefined {
  return registry[processDefinitionKey];
}

/** 解析当前任务的业务页签:默认页签 + 节点配置(已按角色过滤)命中的页签,并透传可写标记 */
export function resolveBusinessTabs(
  processDefinitionKey: string,
  nodeTabs: FlowNodeTab[],
): ResolvedBusinessTab[] {
  const defs = registry[processDefinitionKey]?.tabs ?? [];
  const configured = new Map(nodeTabs.map((tab) => [tab.key, tab]));
  return defs
    .filter((def) => def.defaultVisible || configured.has(def.key))
    .map((def) => ({
      ...def,
      editable: Boolean(configured.get(def.key)?.editable),
    }));
}
