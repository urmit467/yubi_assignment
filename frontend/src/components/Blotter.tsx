import React, { useCallback, useEffect, useState } from 'react';

interface TermSheetView {
  isin: string;
  coupon: string;
  freq: number;
  day_count: string;
  maturity: string;
}

interface BlotterProps {
  bonds?: TermSheetView[]; // optional override; if omitted, fetched live from /v1/term-sheet
  selected: string | null;
  onSelect: (isin: string) => void;
}

const mapTermSheet = (ts: Record<string, unknown>): TermSheetView => ({
  isin: String(ts["id"] ?? "?"),
  coupon: `${(Number(ts["coupon_rate"]) * 100).toFixed(2)}%`,
  freq: Number(ts["frequency"]) || 1,
  day_count: String(ts["day_count"] ?? "—"),
  maturity: String(ts["maturity"] ?? "—"),
});

export const Blotter: React.FC<BlotterProps> = ({
  bonds: bondsProp,
  selected,
  onSelect,
}) => {
  const [bonds, setBonds] = useState<TermSheetView[]>(bondsProp ?? []);
  const [loading, setLoading] = useState(!bondsProp);
  const [error, setError] = useState<string | null>(null);

  const fetchBonds = useCallback(() => {
    // An explicit bond list takes priority (tests / static configs). Otherwise the
    // blotter discovers instruments dynamically from the engine registry, so it is
    // never a hardcoded lookup table.
    if (bondsProp) {
      setLoading(false);
      return;
    }
    let cancelled = false;
    setLoading(true);
    fetch('/v1/term-sheet')
      .then(async (res) => {
        if (!res.ok) throw new Error(`HTTP ${res.status}`);
        return res.json();
      })
      .then((list) => {
        if (!cancelled) {
          setBonds(Array.isArray(list) ? list.map(mapTermSheet) : []);
          setError(null);
        }
      })
      .catch((err) => {
        if (!cancelled) setError(err.message);
      })
      .finally(() => {
        if (!cancelled) setLoading(false);
      });
    return () => {
      cancelled = true;
    };
  }, [bondsProp]);

  useEffect(() => {
    const cleanup = fetchBonds();
    return () => {
      if (typeof cleanup === 'function') {
        cleanup();
      }
    };
  }, [fetchBonds]);

  const list = bondsProp ?? bonds;

  if (loading) {
    return (
      <div className="blotter-list">
        <div className="empty-state">
          <span className="emoji">⏳</span>
          <div>Loading instruments from pricing engine…</div>
        </div>
      </div>
    );
  }
  if (error) {
    return (
      <div className="blotter-list">
        <div className="error-banner">Unable to load instruments: {error}</div>
      </div>
    );
  }
  if (list.length === 0) {
    return (
      <div className="blotter-list">
        <div className="empty-state">
          <span className="emoji">📭</span>
          <div>
            No instruments registered. Register one via POST /v1/term-sheet.
          </div>
        </div>
      </div>
    );
  }

  return (
    <div className="blotter-list">
      {list.map((bond) => (
        <div
          key={bond.isin}
          className={`blotter-item ${selected === bond.isin ? 'selected' : ''}`}
          onClick={() => onSelect(bond.isin)}
        >
          <div className="isin">{bond.isin}</div>
          <div className="meta">
            <span className={`badge ${bond.coupon.startsWith('0.00') ? 'ok' : ''}`}>
              {bond.day_count}
            </span>
            <span>{bond.freq}x / yr</span>
            <span>{bond.maturity}</span>
          </div>
          <button className="blotter-btn" onClick={(e) => e.stopPropagation()}>
            Price
          </button>
        </div>
      ))}
    </div>
  );
};

export default Blotter;
