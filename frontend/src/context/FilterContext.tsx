import React, { createContext, useContext, useState } from 'react';
import type { CloudProvider } from '../types';

interface FilterContextValue {
  provider: CloudProvider | undefined;
  setProvider: (p: CloudProvider | undefined) => void;
  hours: number;
  setHours: (h: number) => void;
  searchQuery: string;
  setSearchQuery: (q: string) => void;
}

const FilterContext = createContext<FilterContextValue | undefined>(undefined);

export const FilterProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const [provider, setProvider] = useState<CloudProvider | undefined>(undefined);
  const [hours, setHours] = useState<number>(24);
  const [searchQuery, setSearchQuery] = useState<string>('');

  return (
    <FilterContext.Provider value={{ provider, setProvider, hours, setHours, searchQuery, setSearchQuery }}>
      {children}
    </FilterContext.Provider>
  );
};

export function useFilters() {
  const ctx = useContext(FilterContext);
  if (!ctx) throw new Error('useFilters must be used inside FilterProvider');
  return ctx;
}
