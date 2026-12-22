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

export interface FocusAiConfig {
  configKey?: string;
  enabled?: boolean;
  kbVersion?: string;
  modelVersion?: string;
  notice?: string;
  qaNotice?: string;
  scenes?: string[];
}

export interface FocusAiGoalSuggestion {
  baselineHint?: string;
  dimensionCode?: string;
  dimensionName?: string;
  goalDesc?: string;
  measureFreq?: string;
  measureMethod?: string;
  rationale?: string;
  targetHint?: string;
}

export interface FocusAiPlanSuggest {
  aiFlag?: boolean;
  assessmentDate?: string;
  assessmentNo?: string;
  assessmentSummary?: string;
  childId?: number | string;
  childName?: string;
  disclaimer?: string;
  inputDigest?: string;
  logId?: number | string;
  modelVersion?: string;
  notice?: string;
  scene?: string;
  sceneLabel?: string;
  suggestions: FocusAiGoalSuggestion[];
}

export interface FocusAiReportSuggest {
  aiFlag?: boolean;
  cautions: string[];
  childId?: number | string;
  childName?: string;
  disclaimer?: string;
  inputDigest?: string;
  interpretation?: string;
  logId?: number | string;
  modelVersion?: string;
  notice?: string;
  reportId?: number | string;
  reportNo?: string;
  scene?: string;
  sceneLabel?: string;
  suggestions: string[];
}

export interface FocusAiQa {
  aiFlag?: boolean;
  answer?: string;
  citations: {
    clause?: string;
    excerpt?: string;
    title?: string;
  }[];
  grounded?: boolean;
  inputDigest?: string;
  logId?: number | string;
  modelVersion?: string;
  notice?: string;
  question?: string;
  scene?: string;
  sceneLabel?: string;
}

export interface FocusAiLog {
  adopted?: string;
  adoptedTime?: string;
  createTime?: string;
  id: number | string;
  inputDigest?: string;
  modelVersion?: string;
  outputJson?: string;
  scene?: string;
  sceneLabel?: string;
  userId?: number | string;
  userName?: string;
}

export async function getFocusAiConfigApi() {
  const res = await requestClient.get<{ data?: FocusAiConfig }>(
    '/focus/ai/config',
  );
  return res.data ?? { enabled: false };
}

export async function getFocusAiPlanSuggestApi(data: {
  childId?: number | string;
  planId?: number | string;
}) {
  const res = await requestClient.post<{ data?: FocusAiPlanSuggest }>(
    '/focus/ai/plan-suggest',
    data,
  );
  return res.data as FocusAiPlanSuggest;
}

export async function getFocusAiReportSuggestApi(data: {
  childId?: number | string;
  reportId?: number | string;
}) {
  const res = await requestClient.post<{ data?: FocusAiReportSuggest }>(
    '/focus/ai/report-suggest',
    data,
  );
  return res.data as FocusAiReportSuggest;
}

export async function askFocusAiQaApi(question: string) {
  const res = await requestClient.post<{ data?: FocusAiQa }>('/focus/ai/qa', {
    question,
  });
  return res.data as FocusAiQa;
}

export async function getFocusAiLogListApi(
  page: PageQuery,
  values: Record<string, any> = {},
) {
  const [from, to] = values.dateRange ?? [];
  const res = await requestClient.get<PlusListResult<FocusAiLog>>(
    '/focus/ai/log/list',
    {
      params: {
        pageNum: page.currentPage,
        pageSize: page.pageSize,
        scene: values.scene || undefined,
        adopted: values.adopted || undefined,
        keyword: values.keyword || undefined,
        from: from || undefined,
        to: to || undefined,
      },
    },
  );
  return { items: res.rows ?? [], total: res.total ?? 0 };
}

export async function adoptFocusAiLogApi(id: number | string) {
  const res = await requestClient.post<{ data?: FocusAiLog }>(
    `/focus/ai/log/${id}/adopt`,
  );
  return res.data;
}
