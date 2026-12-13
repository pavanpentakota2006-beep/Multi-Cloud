import React, { useState } from 'react';
import { Outlet } from 'react-router-dom';
import { Sidebar } from '../components/common/Sidebar';
import { Navbar } from '../components/common/Navbar';
import { useLiveTelemetry } from '../hooks/useLiveTelemetry';

export const DashboardLayout: React.FC = () => {
  const [mobileOpen, setMobileOpen] = useState(false);
  const telemetry = useLiveTelemetry(true);

  return (
    <div className="min-h-screen bg-canvas text-foreground flex">
      <Sidebar mobileOpen={mobileOpen} onCloseMobile={() => setMobileOpen(false)} />
      <div className="flex-1 lg:pl-64 flex flex-col min-w-0">
        <Navbar onOpenMobile={() => setMobileOpen(true)} wsConnected={telemetry.connected} />
        <main className="flex-1 p-4 lg:p-6 space-y-6 max-w-[1600px] w-full mx-auto">
          <Outlet context={telemetry} />
        </main>
      </div>
    </div>
  );
};
