import { requestClient } from '#/api/request';

export interface FocusTimelineTypeMeta {
  aliases?: string[];
  description?: string;
  label: string;
  type: string;
}

export interface FocusTimelineEvent {
  crossOrg?: boolean;
  eventId: string;
  institutionName?: string;
  occurredAt?: string;
  originTenantId?: string;
  placeholder?: boolean;
  readOnly?: boolean;
  shared?: boolean;
  sourceId?: number | string;
  status?: string;
  statusLabel?: string;
  subType?: string;
  subTypeLabel?: string;
  summary?: string;
  targetPath?: string;
  targetType?: string;
  title?: string;
  type: string;
  typeLabel?: string;
}

export interface FocusTimelineCrossOrgSummary {
  linkedOrgCount?: number;
  orgs?: Array<{
    eventCount?: number;
    expireAt?: string;
    grantNo?: string;
    scopeLabels?: string[];
    scopes?: string[];
    shared?: boolean;
    tenantName?: string;
  }>;
  sharedOrgCount?: number;
  unsharedOrgCount?: number;
}

export interface FocusTimelineData {
  age?: number;
  beginTime?: string;
  birthDate?: string;
  childId: number | string;
  childNameMask?: string;
  childNo?: string;
  consentStatus?: string;
  consentStatusLabel?: string;
  crossOrgCount?: number;
  crossOrgSummary?: FocusTimelineCrossOrgSummary;
  endTime?: string;
  events?: FocusTimelineEvent[];
  gender?: string;
  generatedAt?: string;
  globalId?: number | string;
  globalNo?: string;
  indexLinked?: boolean;
  ownCount?: number;
  placeholderCount?: number;
  selectedTypes?: string[];
  status?: string;
  statusLabel?: string;
  total?: number;
  truncated?: boolean;
  typeCounts?: Record<string, number>;
  types?: FocusTimelineTypeMeta[];
}

export interface FocusTimelineAuditItem {
  action?: string;
  actionLabel?: string;
  id: string;
  module?: string;
  objName?: string;
  objType?: string;
  opTime?: string;
  operatorMask?: string;
  result?: string;
  source: 'access' | 'audit' | string;
  summary?: string;
}

export interface FocusTimelineAuditData {
  accessCount?: number;
  auditCount?: number;
  childId: number | string;
  childNameMask?: string;
  childNo?: string;
  items?: FocusTimelineAuditItem[];
  total?: number;
}

export interface FocusGuardianGrantAccessItem {
  accessDesc?: string;
  accessTime?: string;
  accessorMask?: string;
  scopeKey?: string;
  scopeLabel?: string;
  toTenantId?: string;
  toTenantName?: string;
}

export interface FocusGuardianGrantItem {
  accessCount?: number;
  createdAt?: string;
  direction?: 'in' | 'out' | string;
  directionLabel?: string;
  expireAt?: string;
  fromTenantId?: string;
  fromTenantName?: string;
  grantNo?: string;
  id: number | string;
  lastAccessAt?: string;
  lastAccessScopeKey?: string;
  lastAccessScopeLabel?: string;
  lastAccessorMask?: string;
  lastRenewAt?: string;
  purpose?: string;
  receiverConfirmed?: boolean;
  receiverConfirmedAt?: string;
  recentAccesses?: FocusGuardianGrantAccessItem[];
  remainingDays?: number;
  renewCount?: number;
  revokeReason?: string;
  revokedAt?: string;
  scopeKeys?: string[];
  scopeLabels?: string[];
  scopesJson?: string;
  startTime?: string;
  status?: string;
  statusLabel?: string;
  toTenantId?: string;
  toTenantName?: string;
}

export interface FocusGuardianGrantTrailItem {
  action?: string;
  actionLabel?: string;
  actorMask?: string;
  detail?: string;
  grantNo?: string;
  time?: string;
}

export interface FocusGuardianGrantViewData {
  activeCount?: number;
  childId: number | string;
  childNameMask?: string;
  childNo?: string;
  expiredCount?: number;
  generatedAt?: string;
  grants?: FocusGuardianGrantItem[];
  revokedCount?: number;
  total?: number;
  trails?: FocusGuardianGrantTrailItem[];
}

/** 360 时间轴 GET /focus/lifecycle/timeline/{childId} */
export async function getFocusTimelineApi(
  childId: number | string,
  params: { beginTime?: string; endTime?: string; types?: string } = {},
) {
  const res = await requestClient.get<{ data: FocusTimelineData }>(
    `/focus/lifecycle/timeline/${childId}`,
    {
      params: {
        types: params.types || undefined,
        beginTime: params.beginTime || undefined,
        endTime: params.endTime || undefined,
      },
    },
  );
  return res.data;
}

/** 时间轴审计摘要 GET /focus/lifecycle/timeline/{childId}/audit */
export async function getFocusTimelineAuditApi(
  childId: number | string,
  limit = 30,
) {
  const res = await requestClient.get<{ data: FocusTimelineAuditData }>(
    `/focus/lifecycle/timeline/${childId}/audit`,
    { params: { limit } },
  );
  return res.data;
}

/** 家长授权中心（管理侧只读）GET /focus/lifecycle/guardian-grants/{childId} */
export async function getFocusGuardianGrantsApi(childId: number | string) {
  const res = await requestClient.get<{ data: FocusGuardianGrantViewData }>(
    `/focus/lifecycle/guardian-grants/${childId}`,
  );
  return res.data;
}