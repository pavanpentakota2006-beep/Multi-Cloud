export type CloudProvider = 'AWS' | 'AZURE' | 'GCP';
export type UserRole = 'ADMIN' | 'DEVOPS' | 'SECURITY_ANALYST' | 'VIEWER';

export interface ApiResponse<T> {
  success: boolean;
  message: string;
  data: T;
  timestamp: string;
  demoMode: boolean;
}

export interface UserSummary {
  id: number;
  name: string;
  email: string;
  role: UserRole;
  organizationId: number;
  organizationName: string;
  active: boolean;
  createdAt: string;
}

export interface AuthResponse {
  token: string;
  tokenType: string;
  user: UserSummary;
}

export interface CloudHealth {
  provider: CloudProvider;
  healthScore: number;
  totalResources: number;
  healthyResources: number;
  degradedResources: number;
  status: string;
  dataSource: string;
  message: string;
}

export interface CloudAccountSummary {
  id: number;
  provider: CloudProvider;
  accountName: string;
  externalAccountId: string;
  credentialReference: string;
  authMode: 'DEMO_SIMULATED' | 'LIVE_API';
  status: 'CONNECTED' | 'DISCONNECTED';
  lastError: string | null;
  regions: string[];
  resourceCount: number;
  lastSyncedAt: string | null;
  createdAt: string;
}

export interface CloudResource {
  id: number;
  accountId: number;
  provider: CloudProvider;
  resourceId: string;
  name: string;
  resourceType: string;
  category: string;
  region: string;
  status: string;
  instanceSize: string | null;
  monthlyCostEstimate: number | null;
  uptimePercent: number | null;
  dataSource: string;
  tagsJson: string | null;
  lastSeenAt: string;
}

export interface MetricPoint {
  resourceId: string;
  resourceName: string;
  provider: CloudProvider;
  cpuUsage: number | null;
  memoryUsage: number | null;
  diskUsage: number | null;
  networkInMbps: number | null;
  networkOutMbps: number | null;
  latencyMs: number | null;
  availabilityPercent: number | null;
  dataSource: string;
  recordedAt: string;
}

export interface TimeSeriesBucket {
  timestamp: string;
  avgCpu: number | null;
  avgMemory: number | null;
  avgDisk: number | null;
  avgNetworkMbps: number | null;
  avgLatencyMs: number | null;
  awsCpu: number | null;
  azureCpu: number | null;
  gcpCpu: number | null;
}

export interface InfrastructureHealthSummary {
  cpuUsage: number | null;
  memoryUsage: number | null;
  diskUsage: number | null;
  availability: number | null;
  totalResources: number;
  healthyResources: number;
  warningResources: number;
  criticalResources: number;
  connectedProviders: number;
  demoMode: boolean;
  evaluatedAt: string;
}

export interface SlaReportItem {
  resourceId: string;
  resourceName: string;
  provider: CloudProvider;
  resourceType: string;
  uptimePercent: number | null;
  slaTargetPercent: number;
  downtimeMinutes30d: number;
  complianceStatus: string;
}

export interface Alert {
  id: number;
  ruleId: number | null;
  resourceId: string;
  resourceName: string;
  provider: CloudProvider;
  metric: string;
  observedValue: number | null;
  thresholdValue: number | null;
  message: string;
  severity: 'CRITICAL' | 'WARNING' | 'INFO';
  status: 'OPEN' | 'ACKNOWLEDGED' | 'RESOLVED';
  occurrenceCount: number;
  acknowledgedBy: string | null;
  firstSeenAt: string;
  lastSeenAt: string;
}

export interface AlertRule {
  id: number;
  name: string;
  provider: CloudProvider | null;
  metric: string;
  operator: string;
  threshold: number;
  severity: string;
  enabled: boolean;
  notifyEmail: boolean;
  createdBy: string;
  createdAt: string;
}

export interface CostSummaryResponse {
  totalMonthlySpend: number;
  previousPeriodSpend: number;
  changePercent: number;
  spendByProvider: Record<string, number>;
  dailyTrend: Array<{ date: string; aws: number; azure: number; gcp: number; total: number }>;
  topServices: Array<{ provider: CloudProvider; serviceName: string; amount: number; sharePercent: number }>;
  budgets: Array<{
    id: number;
    name: string;
    provider: CloudProvider | null;
    limitAmount: number;
    spentAmount: number;
    utilizationPercent: number;
    alertThresholdPercent: number;
    status: string;
  }>;
  idleOptimizations: Array<{
    resourceId: string;
    resourceName: string;
    provider: CloudProvider;
    resourceType: string;
    avgCpu: number | null;
    avgMemory: number | null;
    currentMonthlyCost: number;
    estimatedMonthlySavings: number;
    recommendation: string;
  }>;
  totalPotentialSavings: number;
  demoMode: boolean;
}

export interface CostForecastResponse {
  projectedNext30Days: number;
  dailyGrowthSlope: number;
  trendDirection: string;
  methodology: string;
  points: Array<{
    date: string;
    actualAmount: number | null;
    predictedAmount: number | null;
    lowerBound: number | null;
    upperBound: number | null;
  }>;
}

export interface Incident {
  id: number;
  title: string;
  description: string | null;
  priority: 'P1' | 'P2' | 'P3' | 'P4';
  status: 'OPEN' | 'INVESTIGATING' | 'MITIGATED' | 'RESOLVED';
  provider: CloudProvider | null;
  resourceId: string | null;
  alertId: number | null;
  assigneeId: number | null;
  aiSummary: string | null;
  createdBy: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface SecurityFinding {
  id: number;
  provider: CloudProvider;
  resourceId: string;
  category: string;
  title: string;
  description: string;
  remediation: string;
  severity: 'CRITICAL' | 'HIGH' | 'MEDIUM' | 'LOW';
  status: string;
  riskPoints: number;
  detectedAt: string;
}

export interface SecuritySummaryResponse {
  securityScore: number;
  openFindings: number;
  criticalCount: number;
  highCount: number;
  findingsByProvider: Record<string, number>;
  findings: SecurityFinding[];
}

export interface KubernetesCluster {
  id: number;
  provider: CloudProvider;
  clusterName: string;
  region: string;
  kubernetesVersion: string;
  nodeCount: number;
  readyNodes: number;
  podCount: number;
  runningPods: number;
  deploymentCount: number;
  cpuUtilization: number | null;
  memoryUtilization: number | null;
  status: string;
  dataSource: string;
}

export interface InfrastructureLog {
  id: number;
  provider: CloudProvider;
  resourceId: string;
  serviceName: string;
  level: 'ERROR' | 'WARN' | 'INFO';
  message: string;
  traceId: string | null;
  timestamp: string;
}

export interface AiInsight {
  id: number;
  provider: CloudProvider | null;
  resourceId: string | null;
  category: string;
  title: string;
  observation: string;
  recommendation: string;
  evidence: string;
  confidence: number;
  priority: string;
  advisoryOnly: boolean;
  createdAt: string;
}

export interface AnomalyFinding {
  resourceId: string;
  resourceName: string;
  provider: CloudProvider;
  metric: string;
  observedValue: number;
  baselineRange: string;
  zScore: number;
  isolationScore: number;
  severity: string;
  summary: string;
  recommendations: string[];
  detectedAt: string;
}

export interface AiChatResponse {
  answer: string;
  engineMode: string;
  advisoryOnly: boolean;
  evidenceCitations: string[];
  recommendedActions: string[];
  generatedAt: string;
}

export interface NotificationItem {
  id: number;
  title: string;
  message: string;
  severity: string;
  readStatus: boolean;
  createdAt: string;
}

export interface AuditLogItem {
  id: number;
  userEmail: string | null;
  action: string;
  targetType: string | null;
  targetId: string | null;
  details: string | null;
  createdAt: string;
}

export interface DashboardOverview {
  health: InfrastructureHealthSummary;
  providerHealth: CloudHealth[];
  timeSeries: TimeSeriesBucket[];
  monthlySpend: number;
  spendByProvider: Record<string, number>;
  potentialSavings: number;
  activeAlertsCount: number;
  recentAlerts: Alert[];
  securityScore: number;
  openFindingsCount: number;
  topInsights: AiInsight[];
  demoMode: boolean;
}
