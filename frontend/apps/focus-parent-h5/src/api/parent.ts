import { request } from '#/api/request';

export interface ParentProfile {
  guardianId: number;
  phoneMask: string;
  name?: string;
  nameMask?: string;
  relation?: string;
  relationLabel: string;
  status: string;
  statusLabel: string;
  privacyAgreed: boolean;
  privacyAgreedAt?: string;
  lastLoginAt?: string;
  childrenCount: number;
  primaryGuardian: boolean;
  privacyPolicyVersion: string;
  notifyPref: Record<string, any>;
}

export interface ParentLoginResult {
  token: string;
  tokenType: string;
  expireIn: number;
  guardianId: number;
  phoneMask: string;
  name?: string;
  relation?: string;
  relationLabel: string;
  privacyAgreed: boolean;
  privacyPolicyVersion: string;
  childrenCount: number;
  firstLogin: boolean;
  devCode?: string;
}

export interface ParentChild {
  bindingId: number;
  childId: number;
  childNo: string;
  nameMask: string;
  gender?: string;
  genderLabel?: string;
  birthDate?: string;
  age?: number;
  childStatus?: string;
  childStatusLabel?: string;
  institutionName?: string;
  bindSource?: string;
  bindSourceLabel?: string;
  isPrimary: boolean;
  isPrimaryLabel: string;
  status: string;
  statusLabel: string;
  bindAt?: string;
  unbindAt?: string;
  unbindReason?: string;
  permissions: string[];
  permissionLabels: string[];
}

export interface ParentGrantAccess {
  id: number;
  operatorMask: string;
  scopeKey?: string;
  scopeLabel: string;
  accessTime?: string;
  accessDesc?: string;
}

export interface ParentGrant {
  id: number;
  grantNo: string;
  childId: number;
  childNameMask: string;
  fromTenantId: string;
  fromTenantName: string;
  toTenantId: string;
  toTenantName: string;
  scopes: number[];
  scopeLabels: string[];
  shareDays: number;
  startTime?: string;
  expireAt?: string;
  remainingDays: number;
  status: string;
  statusLabel: string;
  receiverConfirmed: boolean;
  receiverConfirmedAt?: string;
  renewCount: number;
  lastRenewAt?: string;
  purpose?: string;
  revokeReason?: string;
  accessCount: number;
  recentAccesses: ParentGrantAccess[];
  canOperate: boolean;
  isPrimary: boolean;
  renewMaxed: boolean;
  maxRenewDays: number;
}

export interface ParentMessage {
  id: string;
  type: string;
  typeLabel: string;
  title: string;
  content: string;
  time?: string;
  read: boolean;
  link?: string;
}

export function sendCodeApi(phone: string) {
  return request<{ expireSeconds: number; resendAfter: number; devCode?: string }>({
    method: 'POST',
    url: '/parent/auth/send-code',
    data: { phone },
  });
}

export function loginApi(data: { phone: string; code: string; privacyAgreed?: boolean }) {
  return request<ParentLoginResult>({
    method: 'POST',
    url: '/parent/auth/login',
    data,
  });
}

export function logoutApi() {
  return request<void>({ method: 'POST', url: '/parent/auth/logout' });
}

export function getMeApi() {
  return request<ParentProfile>({ method: 'GET', url: '/parent/me' });
}

export function updateMeApi(data: { name?: string; relation?: string }) {
  return request<ParentProfile>({ method: 'PUT', url: '/parent/me', data });
}

export function updateNotifyPrefApi(data: Record<string, any>) {
  return request<ParentProfile>({ method: 'PUT', url: '/parent/me/notify-pref', data });
}

export function agreePrivacyApi() {
  return request<ParentProfile>({ method: 'POST', url: '/parent/me/privacy-agree' });
}

export function closeAccountApi(data: { confirm: boolean; reason?: string }) {
  return request<void>({ method: 'POST', url: '/parent/me/close', data });
}

export function getChildrenApi() {
  return request<ParentChild[]>({ method: 'GET', url: '/parent/children' });
}

export function bindChildApi(data: { code: string; source?: string }) {
  return request<ParentChild>({ method: 'POST', url: '/parent/bind', data });
}

export function unbindChildApi(bindingId: number, data: { confirm: boolean; reason?: string }) {
  return request<void>({ method: 'POST', url: `/parent/children/${bindingId}/unbind`, data });
}

export function setPrimaryApi(bindingId: number) {
  return request<ParentChild>({ method: 'POST', url: `/parent/children/${bindingId}/primary` });
}

export function getConsentsApi(childId: number) {
  return request<any[]>({ method: 'GET', url: `/parent/children/${childId}/consents` });
}

export function getGrantsApi() {
  return request<ParentGrant[]>({ method: 'GET', url: '/parent/grants' });
}

export function revokeGrantApi(grantId: number, data: { confirm: boolean; reason?: string }) {
  return request<ParentGrant>({ method: 'POST', url: `/parent/grants/${grantId}/revoke`, data });
}

export function renewGrantApi(grantId: number, data: { confirm: boolean; additionalDays: number }) {
  return request<ParentGrant>({ method: 'POST', url: `/parent/grants/${grantId}/renew`, data });
}

export function getMessagesApi(unreadOnly?: boolean) {
  return request<ParentMessage[]>({
    method: 'GET',
    url: '/parent/messages',
    params: unreadOnly ? { unreadOnly: true } : undefined,
  });
}

export function readMessageApi(id: string) {
  return request<{ messageId: string; read: boolean; unreadCount: number }>({
    method: 'POST',
    url: `/parent/messages/${encodeURIComponent(id)}/read`,
  });
}