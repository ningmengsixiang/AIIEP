/** bpmn-js 相关包缺少 TS 类型声明,这里补齐 */
declare module '@bpmn-io/properties-panel' {
  export const CheckboxEntry: any;
  export const ListGroup: any;
  export const SelectEntry: any;
  export const TextFieldEntry: any;
  export const isTextFieldEntryEdited: any;
}

declare module 'bpmn-js-properties-panel' {
  export const BpmnPropertiesPanelModule: any;
  export const BpmnPropertiesProviderModule: any;
  export function useService(name: string): any;
}

declare module 'bpmn-js-i18n/translations/zn' {
  const zh: Record<string, string>;
  export default zh;
}
