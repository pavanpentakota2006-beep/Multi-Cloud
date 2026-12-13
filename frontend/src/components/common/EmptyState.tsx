import React from 'react';
import { Inbox } from 'lucide-react';

interface EmptyStateProps {
  title: string;
  description: string;
  action?: React.ReactNode;
}

export const EmptyState: React.FC<EmptyStateProps> = ({ title, description, action }) => (
  <div className="card-panel p-10 flex flex-col items-center justify-center text-center">
    <div className="h-12 w-12 rounded-xl bg-elevated flex items-center justify-center text-muted mb-3">
      <Inbox className="h-6 w-6" />
    </div>
    <h3 className="text-sm font-semibold text-foreground">{title}</h3>
    <p className="text-xs text-muted mt-1 max-w-md">{description}</p>
    {action && <div className="mt-4">{action}</div>}
  </div>
);
