export type WorkflowPhase =
  | 'IDLE'
  | 'PUBLISHING_TO_LSEG'
  | 'PUBLISH_OK'
  | 'PUBLISH_FAILED'
  | 'PRICE_THRESHOLD_BREACHED';

export interface WorkflowStatus {
  basketName: string;
  phase: WorkflowPhase;
  detail: string | null;
  lastSuccessAt: string | null;
  lastAttemptAt: string | null;
  updatedAt: string | null;
  version: number | null;
}
