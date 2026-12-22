import { requestClient } from '#/api/request';

interface PlusListResult<T> {
  code: number;
  msg?: string;
  rows?: T[];
  total?: number;
}

interface PageQuery {
  currentPage: number;
  pageSize: number;
}

/** 主索引列表行（脱敏） */
export interface FocusGlobalIndexRecord {
  birthDate?: string;
  createTime?: string;
  duplicateCandidateFlag?: string;
  globalNo?: string;
  id: number | string;
  linkCount?: number;
  mergedAt?: string;
  mergedIntoId?: number | string;
  mergedIntoNo?: string;
  nameMask?: string;
  phoneTail4?: string;
  regionCode?: string;
  remark?: string;
  status?: string;
  updateTime?: string;
}

/** 疑似重复候选（脱敏，仅提示） */
export interface FocusGlobalIndexCandidate {
  birthDate?: string;
  duplicateCandidateFlag?: string;
  globalNo?: string;
  guardianIdTail4?: string;
  guardianNameMask?: string;
  id: number | string;
  matchType?: 'ASSIST_KEY' | 'BOTH' | 'MATCH_KEY' | string;
  matchedAssistKeys?: string[];
  nameMask?: string;
  phoneTail4?: string;
  regionCode?: string;
  status?: string;
}

/** 主索引挂接档案行 */
export interface FocusGlobalIndexLink {
  childId?: number | string;
  childNameMask?: string;
  childNo?: string;
  globalId?: number | string;
  linkId: number | string;
  linkStatus?: string;
  linkedAt?: string;
  operatorId?: number | string;
  remark?: string;
  sourceType?: string;
  tenantId?: string;
  tenantName?: string;
  unlinkedAt?: string;
}

/** 主索引详情 */
export interface FocusGlobalIndexDetail extends FocusGlobalIndexRecord {
  duplicateCandidates?: FocusGlobalIndexCandidate[];
  guardianIdTail4?: string;
  guardianNameMask?: string;
  links?: FocusGlobalIndexLink[];
  mergeAuditId?: number | string;
}

/** 新建主索引入参 */
export interface FocusGlobalIndexCreateForm {
  birthDate: string;
  guardianIdTail4?: string;
  guardianName?: string;
  name: string;
  phone: string;
  regionCode?: string;
  remark?: string;
}

/** 新建结果（含脱敏疑似重复候选） */
export interface FocusGlobalIndexCreateResult {
  duplicateCandidateFlag?: string;
  duplicateCandidates?: FocusGlobalIndexCandidate[];
  globalNo?: string;
  id: number | string;
}

/** 疑似重复检测入参 */
export interface FocusGlobalIndexDetectForm {
  birthDate: string;
  excludeId?: number | string;
  guardianIdTail4?: string;
  guardianName?: string;
  name: string;
  phone: string;
  regionCode?: string;
}

/** 合并结果 */
export interface FocusGlobalIndexMergeResult {
  mergeAuditId?: number | string;
  movedLinkCount?: number;
  primaryGlobalNo?: string;
  primaryId?: number | string;
  secondaryGlobalNo?: string;
  secondaryId?: number | string;
  snapshotRowCount?: number;
}

/** 拆结果 */
export interface FocusGlobalIndexSplitResult {
  currentGlobalId?: number | string;
  linkId?: number | string;
  mode?: 'NEW_INDEX' | 'ORIGINAL' | string;
  newLinkId?: number | string;
  restoredLinkId?: number | string;
  targetGlobalId?: number | string;
  targetGlobalNo?: string;
}

/** 回滚结果 */
export interface FocusGlobalIndexRollbackResult {
  mergeAuditId?: number | string;
  primaryId?: number | string;
  restoredLinkCount?: number;
  secondaryGlobalNo?: string;
  secondaryId?: number | string;
}

/** 主索引分页列表 GET /focus/platform/global-index/list */
export async function getFocusGlobalIndexListApi(
  page: PageQuery,
  formValues: Record<string, any>,
) {
  const res = await requestClient.get<PlusListResult<FocusGlobalIndexRecord>>(
    '/focus/platform/global-index/list',
    {
      params: {
        pageNum: page.currentPage,
        pageSize: page.pageSize,
        globalNo: formValues?.globalNo || undefined,
        name: formValues?.name || undefined,
        phoneTail4: formValues?.phoneTail4 || undefined,
        regionCode: formValues?.regionCode || undefined,
        status: formValues?.status || undefined,
      },
    },
  );
  return { items: res.rows ?? [], total: res.total ?? 0 };
}

/** 主索引详情 GET /focus/platform/global-index/{id} */
export async function getFocusGlobalIndexDetailApi(id: number | string) {
  const res = await requestClient.get<{ data: FocusGlobalIndexDetail }>(
    `/focus/platform/global-index/${id}`,
  );
  return res.data;
}

/** 新建主索引 POST /focus/platform/global-index（仅平台运营端） */
export async function createFocusGlobalIndexApi(
  data: FocusGlobalIndexCreateForm,
) {
  const res = await requestClient.post<{ data: FocusGlobalIndexCreateResult }>(
    '/focus/platform/global-index',
    data,
  );
  return res.data;
}

/** 疑似重复检测 POST /focus/platform/global-index/detect（仅提示不合并） */
export async function detectFocusGlobalIndexApi(
  data: FocusGlobalIndexDetectForm,
) {
  const res = await requestClient.post<{ data: FocusGlobalIndexCandidate[] }>(
    '/focus/platform/global-index/detect',
    data,
  );
  return res.data ?? [];
}

/** 人工复核合并 POST /focus/platform/global-index/merge */
export async function mergeFocusGlobalIndexApi(data: {
  primaryId: number | string;
  reason: string;
  secondaryId: number | string;
}) {
  const res = await requestClient.post<{ data: FocusGlobalIndexMergeResult }>(
    '/focus/platform/global-index/merge',
    data,
  );
  return res.data;
}

/** 拆分挂接 POST /focus/platform/global-index/split */
export async function splitFocusGlobalIndexApi(data: {
  linkId: number | string;
  reason: string;
}) {
  const res = await requestClient.post<{ data: FocusGlobalIndexSplitResult }>(
    '/focus/platform/global-index/split',
    data,
  );
  return res.data;
}

/** 按合并审计快照回滚 POST /focus/platform/global-index/rollback */
export async function rollbackFocusGlobalIndexApi(data: {
  mergeAuditId?: number | string;
  reason: string;
  secondaryId?: number | string;
}) {
  const res = await requestClient.post<{
    data: FocusGlobalIndexRollbackResult;
  }>('/focus/platform/global-index/rollback', data);
  return res.data;
}

/** 新增机构儿童挂接 POST /focus/platform/global-index/{id}/links */
export async function addFocusGlobalIndexLinkApi(
  id: number | string,
  data: {
    childId: number | string;
    remark?: string;
    sourceType?: string;
    tenantId: string;
  },
) {
  return requestClient.post(`/focus/platform/global-index/${id}/links`, data);
}