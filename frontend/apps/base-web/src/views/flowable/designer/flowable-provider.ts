/**
 * Flowable 自定义属性面板 Provider:
 * - 流程/活动/顺序流:执行监听器
 * - 用户任务:办理人 / 候选人 / 候选角色 / 表单Key / 优先级 / 到期时间、任务监听器、表单属性
 * - 开始事件:表单配置(表单 Key/发起人变量)、表单属性
 * - 服务任务:Java类 / 表达式 / 委托表达式、字段注入、执行监听器
 * - 顺序流:流转条件
 * 值写入 BPMN XML 的 flowable:* 属性与扩展元素,Flowable 引擎原生识别。
 */
import {
  CheckboxEntry,
  isTextFieldEntryEdited,
  ListGroup,
  SelectEntry,
  TextFieldEntry,
} from '@bpmn-io/properties-panel';
import { useService } from 'bpmn-js-properties-panel';
import { is } from 'bpmn-js/lib/util/ModelUtil';

/* ------------------------------ 通用 ------------------------------ */

/** ListGroup 内置英文文案的中文映射(全局翻译模块未覆盖) */
const LIST_LABELS: Record<string, string> = {
  Create: '添加',
  'Create new list item': '添加',
  'Delete item': '删除',
  'List contains {numOfItems} item': '共 {numOfItems} 项',
  'List contains {numOfItems} items': '共 {numOfItems} 项',
  'Toggle list item': '展开/收起',
  'Toggle section': '展开/收起',
  '<empty>': '<空>',
};

function listTranslate(template: string, replacements?: Record<string, any>) {
  let text = LIST_LABELS[template] ?? template;
  if (replacements) {
    for (const [key, value] of Object.entries(replacements)) {
      text = text.replaceAll(`{${key}}`, String(value));
    }
  }
  return text;
}

/** 读取扩展元素中指定类型的值(flowable:ExecutionListener 等) */
function findExtensionValues(businessObject: any, type: string): any[] {
  return (businessObject.extensionElements?.values ?? []).filter((value: any) =>
    is(value, `flowable:${type}`),
  );
}

function ensureExtensionElements(element: any, modeling: any, moddle: any) {
  if (!element.businessObject.extensionElements) {
    const extensionElements = moddle.create('bpmn:ExtensionElements', {
      values: [],
    });
    modeling.updateModdleProperties(element, element.businessObject, {
      extensionElements,
    });
  }
  return element.businessObject.extensionElements;
}

function addExtensionValue(
  element: any,
  modeling: any,
  moddle: any,
  type: string,
  attrs: Record<string, any>,
) {
  const extensionElements = ensureExtensionElements(element, modeling, moddle);
  const value = moddle.create(`flowable:${type}`, attrs);
  modeling.updateModdleProperties(element, extensionElements, {
    values: [...(extensionElements.values ?? []), value],
  });
}

function removeExtensionValue(element: any, modeling: any, value: any) {
  const extensionElements = element.businessObject.extensionElements;
  if (!extensionElements) return;
  modeling.updateModdleProperties(element, extensionElements, {
    values: (extensionElements.values ?? []).filter(
      (item: any) => item !== value,
    ),
  });
}

/* ------------------------------ 监听器 ------------------------------ */

const LISTENER_TYPE_OPTIONS = [
  { label: 'Java 类', value: 'class' },
  { label: '表达式', value: 'expression' },
  { label: '委托表达式', value: 'delegateExpression' },
];

function currentListenerType(listener: any): string {
  if (listener.get('expression') !== undefined) return 'expression';
  if (listener.get('delegateExpression') !== undefined) {
    return 'delegateExpression';
  }
  return 'class';
}

/* 条目组件保持稳定引用,面板重渲染时 Preact 才会复用 DOM;
   若用闭包工厂每次渲染新建组件类型,输入控件会被销毁重建(原生下拉框随即闪退) */

function ListenerEventEntry(props: any) {
  const { element, id, listener, options } = props;
  const modeling = useService('modeling');
  return SelectEntry({
    element,
    getOptions: () => options,
    getValue: () => listener.get('event') || options[0]?.value,
    id,
    label: '事件',
    setValue: (value: string) =>
      modeling.updateModdleProperties(element, listener, {
        event: value || undefined,
      }),
  });
}

function ListenerTypeEntry(props: any) {
  const { element, id, listener } = props;
  const modeling = useService('modeling');
  return SelectEntry({
    element,
    getOptions: () => LISTENER_TYPE_OPTIONS,
    getValue: () => currentListenerType(listener),
    id,
    label: '实现方式',
    setValue: (type: string) => {
      const value = listener.get(currentListenerType(listener)) ?? '';
      modeling.updateModdleProperties(element, listener, {
        class: undefined,
        delegateExpression: undefined,
        expression: undefined,
        // 值为空也写空串,否则清除属性后实现方式会退回默认 Java 类
        [type]: value,
      });
    },
  });
}

function ListenerValueEntry(props: any) {
  const { element, id, listener } = props;
  const modeling = useService('modeling');
  const debounce = useService('debounceInput');
  return TextFieldEntry({
    debounce,
    description: 'Java 类名、表达式或 Spring Bean 引用,按实现方式填写',
    element,
    getValue: () => listener.get(currentListenerType(listener)) ?? '',
    id,
    label: '值',
    setValue: (value: string) =>
      modeling.updateModdleProperties(element, listener, {
        // 保留空串以维持当前实现方式
        [currentListenerType(listener)]: value,
      }),
  });
}

interface ListenersGroupConfig {
  events: Array<{ label: string; value: string }>;
  groupId: string;
  label: string;
  moddleType: 'ExecutionListener' | 'TaskListener';
}

function createListenersGroup(config: ListenersGroupConfig) {
  return function ListenersGroup(props: any) {
    const { element } = props;
    const modeling = useService('modeling');
    const moddle = useService('moddle');
    const listeners = findExtensionValues(
      element.businessObject,
      config.moddleType,
    );

    const items = listeners.map((listener, index) => {
      const entryId = `${config.groupId}-${index}`;
      return {
        autoFocusEntry: `${entryId}-event`,
        entries: [
          {
            component: ListenerEventEntry,
            id: `${entryId}-event`,
            listener,
            options: config.events,
          },
          { component: ListenerTypeEntry, id: `${entryId}-type`, listener },
          { component: ListenerValueEntry, id: `${entryId}-value`, listener },
        ],
        id: entryId,
        label: `${config.label} ${index + 1}`,
        remove: () => removeExtensionValue(element, modeling, listener),
      };
    });

    return ListGroup({
      add: () =>
        addExtensionValue(element, modeling, moddle, config.moddleType, {
          event: config.events[0]?.value,
        }),
      element,
      id: config.groupId,
      items,
      label: config.label,
      translate: listTranslate,
    });
  };
}

const ExecutionListenersGroup = createListenersGroup({
  events: [
    { label: '开始', value: 'start' },
    { label: '结束', value: 'end' },
    { label: '流转(连线)', value: 'take' },
  ],
  groupId: 'flowable-execution-listeners',
  label: '执行监听器',
  moddleType: 'ExecutionListener',
});

const TaskListenersGroup = createListenersGroup({
  events: [
    { label: '创建', value: 'create' },
    { label: '指派', value: 'assignment' },
    { label: '完成', value: 'complete' },
    { label: '删除', value: 'delete' },
    { label: '更新', value: 'update' },
    { label: '超时', value: 'timeout' },
  ],
  groupId: 'flowable-task-listeners',
  label: '任务监听器',
  moddleType: 'TaskListener',
});

/* ------------------------------ 表单属性 ------------------------------ */

const FORM_PROPERTY_TYPES = [
  { label: '未指定', value: '' },
  { label: 'string', value: 'string' },
  { label: 'long', value: 'long' },
  { label: 'double', value: 'double' },
  { label: 'boolean', value: 'boolean' },
  { label: 'date', value: 'date' },
  { label: 'enum', value: 'enum' },
];

function FormPropertyTextEntry(props: any) {
  const { attr, element, id, label, property } = props;
  const modeling = useService('modeling');
  const debounce = useService('debounceInput');
  return TextFieldEntry({
    debounce,
    element,
    getValue: () => property.get(attr) ?? '',
    id,
    label,
    setValue: (newValue: string) =>
      modeling.updateModdleProperties(element, property, {
        [attr]: newValue || undefined,
      }),
  });
}

function FormPropertyTypeEntry(props: any) {
  const { element, id, property } = props;
  const modeling = useService('modeling');
  return SelectEntry({
    element,
    getOptions: () => FORM_PROPERTY_TYPES,
    getValue: () => property.get('type') ?? '',
    id,
    label: '类型',
    setValue: (value: string) =>
      modeling.updateModdleProperties(element, property, {
        type: value || undefined,
      }),
  });
}

function FormPropertyCheckboxEntry(props: any) {
  const { attr, element, id, label, property } = props;
  const defaultValue = attr === 'required' ? 'false' : 'true';
  const modeling = useService('modeling');
  return CheckboxEntry({
    element,
    getValue: () => (property.get(attr) ?? defaultValue) === 'true',
    id,
    label,
    setValue: (checked: boolean) =>
      modeling.updateModdleProperties(element, property, {
        // required 默认 false 可省略;readable/writable 默认 true,关闭时显式写 false
        [attr]:
          checked === (defaultValue === 'true') ? undefined : String(checked),
      }),
  });
}

function FormPropertiesGroup(props: any) {
  const { element } = props;
  const modeling = useService('modeling');
  const moddle = useService('moddle');
  const properties = findExtensionValues(
    element.businessObject,
    'FormProperty',
  );

  const items = properties.map((property, index) => {
    const entryId = `flowable-form-property-${index}`;
    return {
      autoFocusEntry: `${entryId}-id`,
      entries: [
        {
          attr: 'id',
          component: FormPropertyTextEntry,
          id: `${entryId}-id`,
          label: 'ID',
          property,
        },
        {
          attr: 'name',
          component: FormPropertyTextEntry,
          id: `${entryId}-name`,
          label: '名称',
          property,
        },
        {
          component: FormPropertyTypeEntry,
          id: `${entryId}-type`,
          property,
        },
        {
          attr: 'required',
          component: FormPropertyCheckboxEntry,
          id: `${entryId}-required`,
          label: '必填',
          property,
        },
        {
          attr: 'readable',
          component: FormPropertyCheckboxEntry,
          id: `${entryId}-readable`,
          label: '可读',
          property,
        },
        {
          attr: 'writable',
          component: FormPropertyCheckboxEntry,
          id: `${entryId}-writable`,
          label: '可写',
          property,
        },
        {
          attr: 'variable',
          component: FormPropertyTextEntry,
          id: `${entryId}-variable`,
          label: '变量名',
          property,
        },
        {
          attr: 'default',
          component: FormPropertyTextEntry,
          id: `${entryId}-default`,
          label: '默认值',
          property,
        },
        {
          attr: 'expression',
          component: FormPropertyTextEntry,
          id: `${entryId}-expression`,
          label: '表达式',
          property,
        },
      ],
      id: entryId,
      label: `${property.get('name') || property.get('id') || '表单属性'} ${index + 1}`,
      remove: () => removeExtensionValue(element, modeling, property),
    };
  });

  return ListGroup({
    add: () =>
      addExtensionValue(element, modeling, moddle, 'FormProperty', {
        type: 'string',
      }),
    element,
    id: 'flowable-form-properties',
    items,
    label: '表单属性',
    translate: listTranslate,
  });
}

/* ------------------------------ 节点操作按钮与业务页签 ------------------------------ */

/** 节点可配置的操作按钮;approve/reject 为默认按钮,全部取消时回退默认 */
const TASK_ACTION_DEFS = [
  { key: 'approve', label: '同意' },
  { key: 'reject', label: '驳回' },
  { key: 'transfer', label: '转办' },
  { key: 'delegate', label: '委派' },
  { key: 'addSign', label: '加签' },
  { key: 'removeSign', label: '减签(仅会签节点)' },
];

const DEFAULT_TASK_BUTTONS = ['approve', 'reject'];

function currentTaskButtons(businessObject: any): string[] {
  const raw = businessObject.get('flowable:taskButtons');
  if (!raw) return [...DEFAULT_TASK_BUTTONS];
  const keys = String(raw)
    .split(',')
    .map((value) => value.trim())
    .filter(Boolean);
  return keys.length > 0 ? keys : [...DEFAULT_TASK_BUTTONS];
}

function writeTaskButtons(element: any, modeling: any, keys: string[]) {
  const ordered = TASK_ACTION_DEFS.filter((def) => keys.includes(def.key)).map(
    (def) => def.key,
  );
  modeling.updateModdleProperties(element, element.businessObject, {
    'flowable:taskButtons': ordered.length > 0 ? ordered.join(',') : undefined,
  });
}

function TaskActionEntry(props: any) {
  const { def, element, id } = props;
  const modeling = useService('modeling');
  return CheckboxEntry({
    element,
    getValue: () =>
      currentTaskButtons(element.businessObject).includes(def.key),
    id,
    label: def.label,
    setValue: (checked: boolean) => {
      const keys = new Set(currentTaskButtons(element.businessObject));
      if (checked) {
        keys.add(def.key);
      } else {
        keys.delete(def.key);
      }
      writeTaskButtons(element, modeling, [...keys]);
    },
  });
}

interface NodeTabValue {
  editable?: boolean;
  key?: string;
  roles?: string[];
}

function readNodeTabs(businessObject: any): NodeTabValue[] {
  const raw = businessObject.get('flowable:nodeTabs');
  if (!raw) return [];
  try {
    const parsed = JSON.parse(String(raw));
    return Array.isArray(parsed)
      ? parsed.filter((item) => item && typeof item === 'object')
      : [];
  } catch {
    return [];
  }
}

function writeNodeTabs(element: any, modeling: any, tabs: NodeTabValue[]) {
  modeling.updateModdleProperties(element, element.businessObject, {
    'flowable:nodeTabs': tabs.length > 0 ? JSON.stringify(tabs) : undefined,
  });
}

function updateNodeTab(
  element: any,
  modeling: any,
  index: number,
  patch: NodeTabValue,
) {
  const tabs = readNodeTabs(element.businessObject);
  if (index < 0 || index >= tabs.length) return;
  tabs[index] = { ...tabs[index], ...patch };
  writeNodeTabs(element, modeling, tabs);
}

function NodeTabKeyEntry(props: any) {
  const { element, id, index } = props;
  const modeling = useService('modeling');
  const debounce = useService('debounceInput');
  return TextFieldEntry({
    debounce,
    description: '前端业务页签注册表 key,如 budget;未注册的 key 不显示',
    element,
    getValue: () => readNodeTabs(element.businessObject)[index]?.key ?? '',
    id,
    label: '页签 Key',
    setValue: (value: string) =>
      updateNodeTab(element, modeling, index, { key: value.trim() }),
  });
}

function NodeTabRolesEntry(props: any) {
  const { element, id, index } = props;
  const modeling = useService('modeling');
  const debounce = useService('debounceInput');
  return TextFieldEntry({
    debounce,
    description: '可见角色权限字符,逗号分隔;留空表示所有办理人可见',
    element,
    getValue: () =>
      (readNodeTabs(element.businessObject)[index]?.roles ?? []).join(','),
    id,
    label: '可见角色',
    setValue: (value: string) =>
      updateNodeTab(element, modeling, index, {
        roles: value
          .split(',')
          .map((role) => role.trim())
          .filter(Boolean),
      }),
  });
}

function NodeTabEditableEntry(props: any) {
  const { element, id, index } = props;
  const modeling = useService('modeling');
  return CheckboxEntry({
    element,
    getValue: () =>
      Boolean(readNodeTabs(element.businessObject)[index]?.editable),
    id,
    label: '可编辑',
    setValue: (checked: boolean) =>
      updateNodeTab(element, modeling, index, { editable: checked }),
  });
}

function NodeTabsGroup(props: any) {
  const { element } = props;
  const modeling = useService('modeling');
  const tabs = readNodeTabs(element.businessObject);
  const items = tabs.map((tab, index) => {
    const entryId = `flowable-node-tab-${index}`;
    return {
      autoFocusEntry: `${entryId}-key`,
      entries: [
        { component: NodeTabKeyEntry, id: `${entryId}-key`, index },
        { component: NodeTabRolesEntry, id: `${entryId}-roles`, index },
        { component: NodeTabEditableEntry, id: `${entryId}-editable`, index },
      ],
      id: entryId,
      label: `${tab.key || '业务页签'} ${index + 1}`,
      remove: () => {
        const latest = readNodeTabs(element.businessObject);
        latest.splice(index, 1);
        writeNodeTabs(element, modeling, latest);
      },
    };
  });

  return ListGroup({
    add: () => {
      const latest = readNodeTabs(element.businessObject);
      latest.push({ editable: false, key: '', roles: [] });
      writeNodeTabs(element, modeling, latest);
    },
    element,
    id: 'flowable-node-tabs',
    items,
    label: '业务页签',
    translate: listTranslate,
  });
}

/* ------------------------------ 驳回策略 ------------------------------ */

const REJECT_STRATEGY_OPTIONS = [
  { label: '任意历史节点', value: 'any' },
  { label: '上一节点', value: 'previous' },
  { label: '发起人', value: 'initiator' },
];

function RejectStrategyEntry(props: any) {
  const { element, id } = props;
  const modeling = useService('modeling');
  return SelectEntry({
    element,
    getOptions: () => REJECT_STRATEGY_OPTIONS,
    getValue: () =>
      String(element.businessObject.get('flowable:rejectStrategy') ?? 'any'),
    id,
    label: '驳回策略',
    setValue: (value: string) =>
      modeling.updateModdleProperties(element, element.businessObject, {
        'flowable:rejectStrategy': value && value !== 'any' ? value : undefined,
      }),
  });
}

/* ------------------------------ 会签(多实例)配置 ------------------------------ */

function getLoopCharacteristics(element: any): any {
  const loop = element.businessObject.get('loopCharacteristics');
  return loop && is(loop, 'bpmn:MultiInstanceLoopCharacteristics')
    ? loop
    : null;
}

/** 写入多实例节点的 flowable:* 属性(未在 moddle 扩展中声明,经 $attrs 存取) */
const MULTI_INSTANCE_ATTR_FIELDS = [
  {
    attr: 'flowable:collection',
    // oxlint-disable-next-line no-template-curly-in-string -- BPMN 表达式示例文案
    desc: "会签人来源,填角色解析表达式,如 ${flowAssignee.usersOfRoleList('finance')};括号内为角色权限字符",
    id: 'flowable-collection',
    label: '集合',
  },
  {
    attr: 'flowable:elementVariable',
    // oxlint-disable-next-line no-template-curly-in-string -- BPMN 表达式示例文案
    desc: '会签实例办理人变量名,办理人字段填 ${变量名} 引用,如 financeApprover',
    id: 'flowable-element-variable',
    label: '元素变量',
  },
];

function MultiInstanceAttrEntry(props: any) {
  const { def, element, id } = props;
  const modeling = useService('modeling');
  const debounce = useService('debounceInput');
  const loop = getLoopCharacteristics(element);
  return TextFieldEntry({
    debounce,
    description: def.desc,
    element,
    getValue: () => loop?.get(def.attr) ?? '',
    id,
    label: def.label,
    setValue: (value: string) =>
      loop &&
      modeling.updateModdleProperties(element, loop, {
        [def.attr]: value || undefined,
      }),
  });
}

function MultiInstanceSequentialEntry(props: any) {
  const { element, id } = props;
  const modeling = useService('modeling');
  const loop = getLoopCharacteristics(element);
  return CheckboxEntry({
    element,
    getValue: () => Boolean(loop?.get('isSequential')),
    id,
    label: '顺序会签',
    setValue: (checked: boolean) =>
      loop &&
      modeling.updateModdleProperties(element, loop, {
        isSequential: checked ? true : undefined,
      }),
  });
}

/* ------------------------------ 服务任务字段注入 ------------------------------ */

const FIELD_TYPE_OPTIONS = [
  { label: '字符串', value: 'string' },
  { label: '表达式', value: 'expression' },
];

function currentFieldType(field: any): string {
  return field.get('expression') ? 'expression' : 'string';
}

function FieldNameEntry(props: any) {
  const { element, field, id } = props;
  const modeling = useService('modeling');
  const debounce = useService('debounceInput');
  return TextFieldEntry({
    debounce,
    element,
    getValue: () => field.get('name') ?? '',
    id,
    label: '字段名',
    setValue: (value: string) =>
      modeling.updateModdleProperties(element, field, {
        name: value || undefined,
      }),
  });
}

function FieldTypeEntry(props: any) {
  const { element, field, id } = props;
  const modeling = useService('modeling');
  const moddle = useService('moddle');
  return SelectEntry({
    element,
    getOptions: () => FIELD_TYPE_OPTIONS,
    getValue: () => currentFieldType(field),
    id,
    label: '值类型',
    setValue: (type: string) => {
      if (type === currentFieldType(field)) return;
      const value =
        currentFieldType(field) === 'expression'
          ? (field.get('expression')?.body ?? '')
          : (field.get('stringValue') ?? '');
      if (type === 'expression') {
        modeling.updateModdleProperties(element, field, {
          expression: moddle.create('flowable:Expression', { body: value }),
          stringValue: undefined,
        });
      } else {
        modeling.updateModdleProperties(element, field, {
          expression: undefined,
          stringValue: value || undefined,
        });
      }
    },
  });
}

function FieldValueEntry(props: any) {
  const { element, field, id } = props;
  const modeling = useService('modeling');
  const moddle = useService('moddle');
  const debounce = useService('debounceInput');
  return TextFieldEntry({
    debounce,
    element,
    getValue: () =>
      currentFieldType(field) === 'expression'
        ? (field.get('expression')?.body ?? '')
        : (field.get('stringValue') ?? ''),
    id,
    label: '值',
    setValue: (value: string) => {
      if (currentFieldType(field) === 'expression') {
        let expression = field.get('expression');
        if (!expression) {
          expression = moddle.create('flowable:Expression', { body: '' });
          modeling.updateModdleProperties(element, field, { expression });
        }
        modeling.updateModdleProperties(element, expression, { body: value });
      } else {
        modeling.updateModdleProperties(element, field, {
          stringValue: value || undefined,
        });
      }
    },
  });
}

function ServiceTaskFieldsGroup(props: any) {
  const { element } = props;
  const modeling = useService('modeling');
  const moddle = useService('moddle');
  const fields = findExtensionValues(element.businessObject, 'Field');

  const items = fields.map((field, index) => {
    const entryId = `flowable-field-${index}`;
    return {
      autoFocusEntry: `${entryId}-name`,
      entries: [
        { component: FieldNameEntry, field, id: `${entryId}-name` },
        { component: FieldTypeEntry, field, id: `${entryId}-type` },
        { component: FieldValueEntry, field, id: `${entryId}-value` },
      ],
      id: entryId,
      label: `${field.get('name') || '字段'} ${index + 1}`,
      remove: () => removeExtensionValue(element, modeling, field),
    };
  });

  return ListGroup({
    add: () => addExtensionValue(element, modeling, moddle, 'Field', {}),
    element,
    id: 'flowable-fields',
    items,
    label: '字段注入',
    translate: listTranslate,
  });
}

/* ------------------------------ 基础属性字段(写入 flowable:* 属性) ------------------------------ */

const USER_TASK_FIELDS = [
  {
    attr: 'flowable:assignee',
    // oxlint-disable-next-line no-template-curly-in-string -- BPMN 表达式示例文案
    desc: "登录名(如 admin)或表达式,如 ${flowAssignee.firstUserOfRole('common')}",
    id: 'flowable-assignee',
    label: '办理人',
  },
  {
    attr: 'flowable:candidateUsers',
    // oxlint-disable-next-line no-template-curly-in-string -- BPMN 表达式示例文案
    desc: "多个登录名逗号分隔,或表达式 ${flowAssignee.candidateUsersOfRole('common')}",
    id: 'flowable-candidate-users',
    label: '候选人',
  },
  {
    attr: 'flowable:candidateGroups',
    desc: '填 RuoYi 角色权限字符,多个逗号分隔,如 admin,common;该角色下所有用户均可在待办中办理',
    id: 'flowable-candidate-groups',
    label: '候选角色',
  },
  {
    attr: 'flowable:formKey',
    desc: '选填,关联业务表单标识',
    id: 'flowable-form-key',
    label: '表单 Key',
  },
  {
    attr: 'flowable:priority',
    desc: '选填,数字,越大越靠前',
    id: 'flowable-priority',
    label: '优先级',
  },
  {
    attr: 'flowable:dueDate',
    desc: '选填,ISO8601 时长表达式,如 PT2H(2小时) P3D(3天)',
    id: 'flowable-due-date',
    label: '到期时间',
  },
];

const START_EVENT_FIELDS = [
  {
    attr: 'flowable:formKey',
    desc: '选填,流程启动表单标识',
    id: 'flowable-start-form-key',
    label: '表单 Key',
  },
  {
    attr: 'flowable:initiator',
    desc: '选填,记录发起人 userId 的流程变量名',
    id: 'flowable-initiator',
    label: '发起人变量',
  },
];

const SERVICE_TASK_FIELDS = [
  {
    attr: 'flowable:class',
    desc: '实现 JavaDelegate 的全限定类名',
    id: 'flowable-class',
    label: 'Java 类',
  },
  {
    attr: 'flowable:expression',
    // oxlint-disable-next-line no-template-curly-in-string -- BPMN 表达式示例文案
    desc: '如 ${flowAssignee.doSomething(execution)}',
    id: 'flowable-expression',
    label: '表达式',
  },
  {
    attr: 'flowable:delegateExpression',
    // oxlint-disable-next-line no-template-curly-in-string -- BPMN 表达式示例文案
    desc: 'Spring Bean 引用,如 ${myDelegate}',
    id: 'flowable-delegate-expression',
    label: '委托表达式',
  },
];

/** 属性输入组件(写入 flowable:* XML 属性),def 经 entry 透传 */
function AttrTextFieldEntry(props: any) {
  const { def, element, id } = props;
  const modeling = useService('modeling');
  const debounce = useService('debounceInput');

  const getValue = () => element.businessObject.get(def.attr) ?? '';
  const setValue = (value: any) =>
    modeling.updateModdleProperties(element, element.businessObject, {
      [def.attr]: value || undefined,
    });

  return TextFieldEntry({
    debounce,
    description: def.desc,
    element,
    getValue,
    id,
    label: def.label,
    setValue,
  });
}

/** 顺序流条件(bpmn:FormalExpression 子元素) */
function ConditionField(props: any) {
  const { element } = props;
  const modeling = useService('modeling');
  const moddle = useService('moddle');
  const debounce = useService('debounceInput');

  const getValue = () => element.businessObject.conditionExpression?.body ?? '';
  const setValue = (value: any) => {
    const conditionExpression = value
      ? moddle.create('bpmn:FormalExpression', { body: value })
      : undefined;
    modeling.updateModdleProperties(element, element.businessObject, {
      conditionExpression,
    });
  };

  return TextFieldEntry({
    debounce,
    description:
      // oxlint-disable-next-line no-template-curly-in-string -- BPMN 表达式示例文案
      '表达式为 true 时走该分支,如 ${approved == true} 或 ${amount > 10000}',
    element,
    getValue,
    id: 'flow-condition',
    label: '流转条件',
    setValue,
  });
}

function toEntries(defs: any[]) {
  return defs.map((def) => ({
    component: AttrTextFieldEntry,
    def,
    id: def.id,
    isEdited: isTextFieldEntryEdited,
  }));
}

/* ------------------------------ Provider ------------------------------ */

class FlowablePropertiesProvider {
  constructor(propertiesPanel: any) {
    propertiesPanel.registerProvider(500, this);
  }

  getGroups(element: any) {
    return (groups: any[]) => {
      if (is(element, 'bpmn:Process')) {
        groups.push({
          component: ExecutionListenersGroup,
          id: 'flowable-process-execution-listeners',
        });
      }
      if (is(element, 'bpmn:StartEvent')) {
        groups.push(
          {
            entries: toEntries(START_EVENT_FIELDS),
            id: 'flowable-start-event',
            label: '表单配置',
          },
          {
            component: FormPropertiesGroup,
            id: 'flowable-start-event-form-properties',
          },
          {
            component: ExecutionListenersGroup,
            id: 'flowable-start-event-execution-listeners',
          },
        );
      }
      if (is(element, 'bpmn:UserTask')) {
        // 会签节点(已有多实例标记)在官方「多实例」分组里补集合/元素变量/顺序会签,
        // 官方基础面板不渲染集合与元素变量,角色来源在界面上不可见
        const countersignGroup = groups.find(
          (group: any) => group.id === 'multiInstance',
        );
        if (countersignGroup) {
          countersignGroup.label = '会签(多实例)';
          countersignGroup.entries = [
            ...MULTI_INSTANCE_ATTR_FIELDS.map((def) => ({
              component: MultiInstanceAttrEntry,
              def,
              id: def.id,
            })),
            {
              component: MultiInstanceSequentialEntry,
              id: 'flowable-sequential',
            },
            ...countersignGroup.entries,
          ];
        }
        groups.push(
          {
            entries: toEntries(USER_TASK_FIELDS),
            id: 'flowable-approval',
            label: '审批配置',
          },
          {
            entries: TASK_ACTION_DEFS.map((def) => ({
              component: TaskActionEntry,
              def,
              id: `flowable-task-action-${def.key}`,
            })),
            id: 'flowable-task-actions',
            label: '节点操作按钮(默认 同意/驳回)',
          },
          {
            entries: [
              {
                component: RejectStrategyEntry,
                id: 'flowable-reject-strategy',
              },
            ],
            id: 'flowable-reject-strategy-group',
            label: '驳回策略(默认任意历史节点)',
          },
          {
            component: NodeTabsGroup,
            id: 'flowable-user-task-node-tabs',
          },
          {
            component: TaskListenersGroup,
            id: 'flowable-user-task-task-listeners',
          },
          {
            component: FormPropertiesGroup,
            id: 'flowable-user-task-form-properties',
          },
          {
            component: ExecutionListenersGroup,
            id: 'flowable-user-task-execution-listeners',
          },
        );
      }
      if (is(element, 'bpmn:ServiceTask')) {
        groups.push(
          {
            entries: toEntries(SERVICE_TASK_FIELDS),
            id: 'flowable-service-task',
            label: '服务任务配置',
          },
          {
            component: ServiceTaskFieldsGroup,
            id: 'flowable-service-task-fields',
          },
          {
            component: ExecutionListenersGroup,
            id: 'flowable-service-task-execution-listeners',
          },
        );
      }
      if (is(element, 'bpmn:SequenceFlow')) {
        groups.push(
          {
            entries: [
              {
                component: ConditionField,
                id: 'flow-condition',
                isEdited: isTextFieldEntryEdited,
              },
            ],
            id: 'flowable-sequence-flow',
            label: '流转条件',
          },
          {
            component: ExecutionListenersGroup,
            id: 'flowable-sequence-flow-execution-listeners',
          },
        );
      }
      return groups;
    };
  }
}
(FlowablePropertiesProvider as any).$inject = ['propertiesPanel'];

export const flowablePropertiesModule = {
  __init__: ['flowablePropertiesProvider'],
  flowablePropertiesProvider: ['type', FlowablePropertiesProvider],
};
