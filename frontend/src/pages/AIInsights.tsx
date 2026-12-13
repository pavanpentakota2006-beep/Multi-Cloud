import React, { useEffect, useState } from 'react';
import { Bot, Send, ShieldAlert, Sparkles, Wand2 } from 'lucide-react';
import { useFilters } from '../context/FilterContext';
import { aiService } from '../services/aiService';
import type { AiChatResponse, AiInsight, AnomalyFinding } from '../types';
import { StatusBadge } from '../components/common/StatusBadge';
import { LoadingSkeleton } from '../components/common/Loading';

const SUGGESTED_QUESTIONS = [
  'Why is my AWS CPU utilization increasing?',
  'Which cloud provider has the highest infrastructure spending?',
  'Identify resources that are underutilized.',
  'Explain the latest critical alerts and security findings.',
];

export const AIInsights: React.FC = () => {
  const { provider } = useFilters();
  const [insights, setInsights] = useState<AiInsight[]>([]);
  const [anomalies, setAnomalies] = useState<AnomalyFinding[]>([]);
  const [question, setQuestion] = useState('');
  const [chatHistory, setChatHistory] = useState<Array<{ q: string; res: AiChatResponse }>>([]);
  const [loading, setLoading] = useState(true);
  const [asking, setAsking] = useState(false);
  const [scanning, setScanning] = useState(false);

  const load = () => {
    setLoading(true);
    Promise.all([aiService.listInsights(provider), aiService.detectAnomalies(provider)])
      .then(([ins, anom]) => {
        setInsights(ins);
        setAnomalies(anom);
      })
      .finally(() => setLoading(false));
  };

  useEffect(() => {
    load();
  }, [provider]);

  const handleScan = async () => {
    setScanning(true);
    try {
      const updated = await aiService.generateInsights();
      setInsights(updated);
      const anom = await aiService.detectAnomalies(provider);
      setAnomalies(anom);
    } finally {
      setScanning(false);
    }
  };

  const handleAsk = async (promptText?: string) => {
    const q = (promptText ?? question).trim();
    if (!q) return;
    setAsking(true);
    if (!promptText) setQuestion('');
    try {
      const res = await aiService.chat(q, provider);
      setChatHistory((prev) => [...prev, { q, res }]);
    } finally {
      setAsking(false);
    }
  };

  if (loading) return <LoadingSkeleton />;

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-xl font-bold">AI Infrastructure Copilot & Anomaly Detection</h1>
          <p className="text-xs text-muted mt-0.5">
            Statistical Z-score outlier detection + Gemini-grounded advisory assistant (strictly read-only advisory)
          </p>
        </div>

        <button
          onClick={handleScan}
          disabled={scanning}
          className="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-lg bg-cyan-500 hover:bg-cyan-400 text-slate-950 text-xs font-semibold transition"
        >
          <Wand2 className="h-4 w-4" /> {scanning ? 'Scanning Telemetry...' : 'Run Anomaly & AI Scan'}
        </button>
      </div>

      <div className="rounded-lg border border-amber-500/30 bg-amber-500/10 px-4 py-2.5 flex items-center gap-2 text-xs text-amber-200 dark:text-amber-200 text-slate-700">
        <ShieldAlert className="h-4 w-4 text-amber-400 shrink-0" />
        <span>
          <strong>Advisory Safeguard:</strong> AI diagnostics explain observed statistical evidence and never automatically terminate servers or mutate IAM policies without explicit human approval.
        </span>
      </div>

      <div className="grid grid-cols-1 xl:grid-cols-2 gap-6">
        <div className="card-panel p-5 flex flex-col h-[560px]">
          <div className="flex items-center justify-between pb-3 border-b border-border">
            <div className="flex items-center gap-2">
              <Bot className="h-4 w-4 text-cyan-400" />
              <h2 className="text-sm font-semibold">AI Infrastructure Copilot</h2>
            </div>
            <span className="text-[10px] px-2 py-0.5 rounded bg-elevated text-cyan-400">Grounded Telemetry</span>
          </div>

          <div className="flex-1 overflow-y-auto py-4 space-y-4">
            {chatHistory.length === 0 && (
              <div className="space-y-3">
                <p className="text-xs text-muted">
                  Ask natural-language questions about your live metrics, costs, alerts, and security posture:
                </p>
                <div className="grid grid-cols-1 gap-2">
                  {SUGGESTED_QUESTIONS.map((sq) => (
                    <button
                      key={sq}
                      onClick={() => handleAsk(sq)}
                      className="text-left p-2.5 rounded-lg border border-border bg-elevated/60 hover:border-cyan-500/40 text-xs text-foreground transition"
                    >
                      {sq}
                    </button>
                  ))}
                </div>
              </div>
            )}

            {chatHistory.map((item, idx) => (
              <div key={idx} className="space-y-2.5">
                <div className="ml-auto max-w-[85%] rounded-lg bg-cyan-500/15 border border-cyan-500/30 p-3 text-xs font-medium">
                  {item.q}
                </div>
                <div className="rounded-lg bg-elevated/80 border border-border p-3.5 text-xs space-y-2.5">
                  <div className="flex items-center justify-between text-[10px] text-cyan-400 font-mono">
                    <span>Engine: {item.res.engineMode}</span>
                    <span>Advisory Only: {String(item.res.advisoryOnly)}</span>
                  </div>
                  <pre className="whitespace-pre-wrap font-sans text-xs leading-relaxed text-foreground">
                    {item.res.answer}
                  </pre>
                  {item.res.evidenceCitations.length > 0 && (
                    <div className="pt-2 border-t border-border space-y-1">
                      <div className="text-[10px] font-semibold text-muted uppercase">Observed Evidence</div>
                      {item.res.evidenceCitations.map((c, cIdx) => (
                        <div key={cIdx} className="text-[11px] text-muted">• {c}</div>
                      ))}
                    </div>
                  )}
                </div>
              </div>
            ))}
            {asking && <div className="text-xs text-cyan-400 animate-pulse">Analyzing live infrastructure context...</div>}
          </div>

          <form
            onSubmit={(e) => {
              e.preventDefault();
              handleAsk();
            }}
            className="pt-3 border-t border-border flex gap-2"
          >
            <input
              value={question}
              onChange={(e) => setQuestion(e.target.value)}
              placeholder="Ask about CPU spikes, spending forecasts, or active alerts..."
              className="flex-1 px-3 py-2 text-xs rounded-lg bg-elevated border border-border text-foreground focus:outline-none focus:border-cyan-500"
            />
            <button
              type="submit"
              disabled={asking}
              className="px-3.5 py-2 rounded-lg bg-cyan-500 hover:bg-cyan-400 text-slate-950 font-semibold text-xs inline-flex items-center gap-1"
            >
              <Send className="h-3.5 w-3.5" /> Ask
            </button>
          </form>
        </div>

        <div className="space-y-4">
          <div className="card-panel p-5 space-y-3">
            <div className="flex items-center justify-between">
              <h2 className="text-sm font-semibold">Statistical Anomalies ({anomalies.length})</h2>
              <span className="text-[11px] text-muted">Z-score & Isolation Outlier Model</span>
            </div>
            {anomalies.length === 0 ? (
              <p className="text-xs text-muted">No statistical outliers detected in the 24-hour window.</p>
            ) : (
              <div className="space-y-2.5 max-h-60 overflow-y-auto pr-1">
                {anomalies.map((a, idx) => (
                  <div key={idx} className="p-3 rounded-lg bg-elevated/60 border border-border space-y-1">
                    <div className="flex items-center justify-between gap-2">
                      <div className="flex items-center gap-2">
                        <StatusBadge status={a.severity} />
                        <StatusBadge status={a.provider} />
                        <span className="text-xs font-semibold">{a.resourceName}</span>
                      </div>
                      <span className="text-[11px] font-mono text-rose-400">
                        Z={a.zScore} | Score={a.isolationScore}
                      </span>
                    </div>
                    <p className="text-xs text-muted">{a.summary}</p>
                  </div>
                ))}
              </div>
            )}
          </div>

          <div className="card-panel p-5 space-y-3">
            <div className="flex items-center gap-2">
              <Sparkles className="h-4 w-4 text-cyan-400" />
              <h2 className="text-sm font-semibold">Persisted AI Recommendations ({insights.length})</h2>
            </div>
            <div className="space-y-2.5 max-h-64 overflow-y-auto pr-1">
              {insights.map((ins) => (
                <div key={ins.id} className="p-3 rounded-lg bg-elevated/60 border border-border space-y-1">
                  <div className="flex items-center justify-between gap-2">
                    <span className="text-xs font-bold">{ins.title}</span>
                    <StatusBadge status={ins.priority} />
                  </div>
                  <p className="text-xs text-muted">{ins.observation}</p>
                  <p className="text-[11px] text-cyan-400">{ins.recommendation}</p>
                  <div className="text-[10px] font-mono text-muted">Evidence: {ins.evidence}</div>
                </div>
              ))}
            </div>
          </div>
        </div>
      </div>
    </div>
  );
};
