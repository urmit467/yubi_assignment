import React from 'react';

interface MetricData {
  clean_price: string;
  dirty_price: string;
  accrued: string;
  yield: string;
  mod_duration: string;
  convexity: string;
  dv01: string;
}

interface PriceCardProps {
  data: MetricData;
}

export const PriceCard: React.FC<PriceCardProps> = ({ data }) => (
  <div className="card">
    <div className="card-body">
      <div className="card-header">
        <div>
          <div className="card-title">Pricing metrics</div>
          <div className="card-sub">
            Fixed-point decimal output from the pricing engine
          </div>
        </div>
        <span className="badge" style={{ background: '#e0f2fe', color: '#0369a1' }}>
          Decimal
        </span>
      </div>

      <div className="metric-grid">
        <div className="metric">
          <div className="metric-label">Clean price</div>
          <div className="metric-value accent">{data.clean_price}</div>
        </div>
        <div className="metric">
          <div className="metric-label">Dirty price</div>
          <div className="metric-value">{data.dirty_price}</div>
        </div>
        <div className="metric">
          <div className="metric-label">Accrued interest</div>
          <div className="metric-value">{data.accrued}</div>
        </div>
        <div className="metric">
          <div className="metric-label">Yield</div>
          <div className="metric-value">{data.yield}</div>
        </div>
        <div className="metric">
          <div className="metric-label">Modified duration</div>
          <div className="metric-value">{data.mod_duration}</div>
        </div>
        <div className="metric">
          <div className="metric-label">Convexity</div>
          <div className="metric-value">{data.convexity}</div>
        </div>
        <div className="metric">
          <div className="metric-label">DV01 (per bp)</div>
          <div className="metric-value ok">{data.dv01}</div>
        </div>
      </div>
    </div>
  </div>
);
