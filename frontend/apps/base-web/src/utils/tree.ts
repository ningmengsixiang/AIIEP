/** 平铺列表转树(部门树/测试树表等 parentId 结构通用) */
export function listToTree<T extends Record<string, any>>(
  list: T[],
  idKey: string,
  parentKey: string,
  rootId: number | string = 0,
): T[] {
  const childrenOf = (parentId: number | string): T[] =>
    list
      .filter((item) => String(item[parentKey] ?? rootId) === String(parentId))
      .map((item) => {
        const children = childrenOf(item[idKey]);
        return children.length > 0 ? { ...item, children } : { ...item };
      });
  return childrenOf(rootId);
}
