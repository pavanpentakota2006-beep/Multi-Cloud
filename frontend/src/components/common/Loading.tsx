import React from 'react';

export const LoadingSkeleton: React.FC<{ rows?: number }> = ({ rows = 4 }) => {
  return (
    <div className="space-y-4 animate-pulse" aria-label="Loading content">
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        {[1, 2, 3, 4].map((i) => (
          <div key={i} className="card-panel p-5 h-28 bg-elevated/60" />
        ))}
      </div>
      <div className="card-panel p-6 space-y-3">
        <div className="h-4 w-44 rounded bg-elevated" />
        {Array.from({ length: rows }).map((_, idx) => (
          <div key={idx} className="h-10 w-full rounded bg-elevated/70" />
        ))}
      </div>
    </div>
  );
};
