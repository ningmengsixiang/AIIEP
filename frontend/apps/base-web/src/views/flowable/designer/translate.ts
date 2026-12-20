/**
 * 设计器汉化:bpmn-js 社区中文包(zn.js) + 属性面板常用词条补充。
 * bpmn-js / properties-panel 统一走 translate 服务。
 */
import zh from 'bpmn-js-i18n/translations/zn';

/** 属性面板及 zn.js 未覆盖的常用词条 */
const extraZh: Record<string, string> = {
  Actions: '操作',
  'Activity referenced': '引用的活动',
  'Add element': '添加元素',
  Assignment: '分配',
  'Called element': '被调用元素',
  'Candidate starter': '候选发起人',
  'Candidate starter groups': '候选发起组',
  'Candidate starter users': '候选发起人',
  'Completion condition': '完成条件',
  Condition: '条件',
  'Condition expression': '条件表达式',
  Create: '创建',
  Data: '数据',
  'Default flow': '默认分支',
  Documentation: '文档',
  'Element documentation': '元素说明',
  Empty: '无',
  Errors: '错误',
  Executable: '可执行',
  'External documentation': '外部文档',
  General: '常规',
  'History cleanup': '历史清理',
  ID: 'ID',
  Initiator: '发起人',
  Listeners: '监听器',
  'Loop cardinality': '循环基数',
  'Multi-instance': '多实例',
  Name: '名称',
  Process: '流程',
  'Process documentation': '流程说明',
  'Process name': '流程名称',
  Properties: '属性',
  'Start initiator': '发起人变量',
  'Task listeners': '任务监听器',
  'Execution listeners': '执行监听器',
  Timer: '定时器',
  'User assignment': '用户分配',
  'Version tag': '版本标签',
};

export const translateModule = {
  translate: [
    'value',
    (key: string, fallback?: string) =>
      extraZh[key] ?? zh[key] ?? fallback ?? key,
  ],
};
