import React, { useState } from 'react';
import { usePrice } from '../hooks/usePrice';
import { PriceCard } from './PriceCard';
import { PriceCurve } from './PriceCurve';
import { AuditPanel } from './AuditPanel';

interface BondPanelProps {
  isin: string | null;
}

const DEFAULT_SETTLE = '2026-12-07';
const DEFAULT_YIELD = '0.0525';

export const BondPanel: React.FC<BondPanelProps> = ({ isin }) => {
  const [settle, setSettle] = useState(DEFAULT_SETTLE);
  const [yield_, setYield] = useState(DEFAULT_YIELD);

  const { data, isLoading, error, refetch } = usePrice(
    isin ?? '',
    settle,
    yield_
  );

  const currentPrice = data ? parseFloat(data.clean_price) : 100;
  const currentYield = data ? parseFloat(data.yield) : 0.0525;

  return (
    <div className="card" style={{ display: 'flex', flexDirection: 'column', height: '100%' }}>
      <div className="card-body" style={{ flex: 1, display: 'flex', flexDirection: 'column', gap: '1rem' }}>
        <div className="card-header" style={{ marginBottom: '0.5rem' }}>
          <div>
            <div className="card-title">
              {isin ? `Bond detail — ${isin}` : 'Select a bond'}
            </div>
            <div className="card-sub">
              Settlement · Yield · Re-price
            </div>
          </div>
          <button
            className="slate-btn"
            onClick={() => refetch()}
            disabled={!isin || isLoading}
          >
            {isLoading ? <span style={{ display: 'inline-block', width: 16, height: 16, border: '2px solid #fff', borderTopColor: 'transparent', borderRadius: '50%', animation: 'spin 0.8s linear infinite' }} /> : 'Re-price'}
          </button>
        </div>

        <div className="controls">
          <div className="control-group">
            <div className="control-label">Settlement date</div>
            <input
              type="date"
              className="slate-input"
              value={settle}
              onChange={(e) => setSettle(e.target.value)}
            />
          </div>
          <div className="control-group">
            <div className="control-label">Yield (decimal)</div>
            <input
              type="text"
              className="slate-input"
              placeholder="e.g. 0.0525"
              value={yield_}
              onChange={(e) => setYield(e.target.value)}
            />
          </div>
          <button
            className="slate-btn secondary"
            onClick={() => {
              setSettle(DEFAULT_SETTLE);
              setYield(DEFAULT_YIELD);
            }}
          >
            Reset
          </button>
        </div>

        {error && (
          <div className="error-banner">
            Pricing failed for {isin}. Please check your inputs.
          </div>
        )}

        {!isLoading && data && isin ? (
          <>
            <PriceCard data={data} />

            <div className="card chart-card" style={{ border: 'none', boxShadow: 'none', background: 'transparent' }}>
              <div className="card-body" style={{ padding: 0, background: 'transparent', border: 'none', boxShadow: 'none' }}>
                <div className="card-header" style={{ borderBottom: 'none', marginBottom: '0.5rem' }}>
                  <div>
                    <div className="card-title">Price–yield curve</div>
                    <div className="card-sub">
                      Local convexity preview around current yield
                    </div>
                  </div>
                </div>
                <PriceCurve currentYield={currentYield} currentPrice={currentPrice} />
              </div>
            </div>

            <AuditPanel audit={data.audit} />
          </>
        ) : isLoading ? (
          <div style={{ display: 'flex', flexDirection: 'column', gap: '0.5rem', paddingTop: '2rem', alignItems: 'center', color: '#64748b' }}>
            <div className="loading-skeleton h2" style={{ width: '40%' }}></div>
            <div className="loading-skeleton p"></div>
            <div className="loading-skeleton p" style={{ width: '70%' }}></div>
          </div>
        ) : (
          <div className="empty-state">
            <span className="emoji">📊</span>
            <div>Select a bond from the blotter to begin pricing</div>
          </div>
        )}
      </div>
    </div>
  );
};
