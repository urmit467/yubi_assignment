/// <reference types="vite/client" />

import { useQuery } from '@tanstack/react-query';

export type PriceResult = {
  isin: string;
  clean_price: string;
  dirty_price: string;
  accrued: string;
  yield: string;
  mod_duration: string;
  convexity: string;
  dv01: string;
  audit: {
    engine_ver: string;
    term_sheet_ver: number;
    snapshot_hash: string;
    elasticity_ver: number;
    input_hash: string;
    settled_on: string;
  };
};

const API_BASE = import.meta.env.VITE_API_BASE ?? '';

export const usePrice = (
  isin: string,
  settle: string,
  yield_: string
) => {
  return useQuery<PriceResult, Error>({
    queryKey: ['price', isin, settle, yield_],
    queryFn: async () => {
      const res = await fetch(`${API_BASE}/v1/price`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ isin, settle, yield: yield_ }),
      });
      if (!res.ok) {
        const text = await res.text().catch(() => '');
        throw new Error(text || `HTTP ${res.status}`);
      }
      return res.json();
    },
    enabled: Boolean(isin && settle && yield_),
    staleTime: Infinity, // deterministic: same inputs ⇒ same output
    refetchOnWindowFocus: false,
    refetchOnReconnect: false,
  });
};
