import React, { useEffect, useState } from 'react';
import { CalendarClock, Download, FileSpreadsheet, FileText } from 'lucide-react';
import { useFilters } from '../context/FilterContext';
import { platformService } from '../services/platformService';
import { LoadingSkeleton } from '../components/common/Loading';
import { StatusBadge } from '../components/common/StatusBadge';

interface ReportScheduleItem {
  id: number;
  name: string;
  reportType: string;
  format: string;
  frequency: string;
  recipientEmail: string;
  enabled: boolean;
}

const REPORT_TYPES = [
  { id: 'EXECUTIVE_SUMMARY', label: 'Executive Multi-Cloud Overview', desc: 'Fleet health, costs, open alerts, and security posture.' },
  { id: 'FINOPS_COST', label: 'FinOps Cost Allocation', desc: 'Service-level spending breakdown across AWS, Azure, and GCP.' },
  { id: 'SECURITY_AUDIT', label: 'Security Posture Audit', desc: 'IAM, public storage, network rules, and risk findings.' },
  { id: 'SLA_COMPLIANCE', label: 'SLA Uptime & Availability', desc: '30-day availability percentages and downtime minutes.' },
];

export const Reports: React.FC = () => {
  const { provider } = useFilters();
  const [schedules, setSchedules] = useState<ReportScheduleItem[]>([]);
  const [loading, setLoading] = useState(true);
  const [schedForm, setSchedForm] = useState({
    name: '',
    reportType: 'EXECUTIVE_SUMMARY',
    format: 'PDF',
    frequency: 'WEEKLY',
    recipientEmail: 'admin@cloudpulse.ai',
  });

  const load = () => {
    setLoading(true);
    platformService
      .getReportsOverview()
      .then((res) => setSchedules(res.schedules || []))
      .finally(() => setLoading(false));
  };

  useEffect(() => {
    load();
  }, []);

  const triggerDownload = async (format: 'pdf' | 'csv', type: string) => {
    const blob = await platformService.downloadReport(format, type, provider);
    const url = window.URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `cloudpulse-${type.toLowerCase()}.${format}`;
    a.click();
    window.URL.revokeObjectURL(url);
  };

  const handleSchedule = async (e: React.FormEvent) => {
    e.preventDefault();
    await platformService.createReportSchedule(schedForm);
    setSchedForm({ ...schedForm, name: '' });
    load();
  };

  if (loading) return <LoadingSkeleton />;

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-xl font-bold">Reports & Automated Exports</h1>
        <p className="text-xs text-muted mt-0.5">
          Generate PDF executive briefings, export CSV datasets, and manage scheduled report deliveries
        </p>
      </div>

      <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
        {REPORT_TYPES.map((rt) => (
          <div key={rt.id} className="card-panel p-5 flex flex-col justify-between gap-4">
            <div>
              <h3 className="text-sm font-bold">{rt.label}</h3>
              <p className="text-xs text-muted mt-1">{rt.desc}</p>
            </div>
            <div className="flex items-center gap-2">
              <button
                onClick={() => triggerDownload('pdf', rt.id)}
                className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg bg-cyan-500 hover:bg-cyan-400 text-slate-950 text-xs font-semibold transition"
              >
                <FileText className="h-3.5 w-3.5" /> Export PDF
              </button>
              <button
                onClick={() => triggerDownload('csv', rt.id)}
                className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg border border-border bg-elevated hover:border-cyan-500/40 text-xs font-medium transition"
              >
                <FileSpreadsheet className="h-3.5 w-3.5" /> Export CSV
              </button>
            </div>
          </div>
        ))}
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-4">
        <form onSubmit={handleSchedule} className="card-panel p-5 space-y-3 text-xs">
          <div className="flex items-center gap-2">
            <CalendarClock className="h-4 w-4 text-cyan-400" />
            <h3 className="text-sm font-semibold">Schedule Recurring Report</h3>
          </div>
          <input
            required
            placeholder="Schedule name (e.g. Monthly FinOps Review)"
            value={schedForm.name}
            onChange={(e) => setSchedForm({ ...schedForm, name: e.target.value })}
            className="w-full px-3 py-2 rounded-lg bg-elevated border border-border text-foreground"
          />
          <div className="grid grid-cols-3 gap-2">
            <select
              value={schedForm.reportType}
              onChange={(e) => setSchedForm({ ...schedForm, reportType: e.target.value })}
              className="px-2.5 py-2 rounded-lg bg-elevated border border-border text-foreground"
            >
              {REPORT_TYPES.map((rt) => (
                <option key={rt.id} value={rt.id}>{rt.id}</option>
              ))}
            </select>
            <select
              value={schedForm.format}
              onChange={(e) => setSchedForm({ ...schedForm, format: e.target.value })}
              className="px-2.5 py-2 rounded-lg bg-elevated border border-border text-foreground"
            >
              <option value="PDF">PDF</option>
              <option value="CSV">CSV</option>
            </select>
            <select
              value={schedForm.frequency}
              onChange={(e) => setSchedForm({ ...schedForm, frequency: e.target.value })}
              className="px-2.5 py-2 rounded-lg bg-elevated border border-border text-foreground"
            >
              <option value="DAILY">DAILY</option>
              <option value="WEEKLY">WEEKLY</option>
              <option value="MONTHLY">MONTHLY</option>
            </select>
          </div>
          <input
            type="email"
            required
            value={schedForm.recipientEmail}
            onChange={(e) => setSchedForm({ ...schedForm, recipientEmail: e.target.value })}
            className="w-full px-3 py-2 rounded-lg bg-elevated border border-border text-foreground"
          />
          <button
            type="submit"
            className="inline-flex items-center gap-1.5 px-4 py-2 rounded-lg bg-cyan-500 hover:bg-cyan-400 text-slate-950 font-semibold"
          >
            <Download className="h-3.5 w-3.5" /> Save Schedule
          </button>
        </form>

        <div className="card-panel p-5 space-y-3">
          <h3 className="text-sm font-semibold">Active Report Schedules ({schedules.length})</h3>
          <div className="space-y-2">
            {schedules.map((s) => (
              <div key={s.id} className="p-3 rounded-lg bg-elevated/60 border border-border flex items-center justify-between gap-2 text-xs">
                <div>
                  <div className="font-semibold">{s.name}</div>
                  <div className="text-[11px] text-muted">{s.reportType} • {s.frequency} • {s.recipientEmail}</div>
                </div>
                <StatusBadge status={s.format} />
              </div>
            ))}
          </div>
        </div>
      </div>
    </div>
  );
};
