import { useState } from 'react';
import { Blotter } from './components/Blotter';
import { BondPanel } from './components/BondPanel';

export default function App() {
  const [selectedIsin, setSelectedIsin] = useState<string | null>(
    'UST-2Y-5.00'
  );

  return (
    <div className="page">
      <header className="header">
        <div className="brand">
          <span className="brand-dot"></span>
          YUBI
        </div>
        <div>
          <h1>Bond Pricing Engine</h1>
          <div className="header-sub">
            Deterministic fixed-point pricing · Slate Terminal
          </div>
        </div>
      </header>

      <div className="well">
        <div className="grid">
          <div className="card">
            <div className="card-body">
              <div className="card-header">
                <div>
                  <div className="card-title">Instrument selector</div>
                  <div className="card-sub">
                    Click an ISIN to price against the engine
                  </div>
                </div>
              </div>
              <div className="blotter-list">
                <Blotter
                  selected={selectedIsin}
                  onSelect={(isin) => {
                    setSelectedIsin(isin);
                  }}
                />
              </div>
            </div>
          </div>

          <div className="card">
            <BondPanel isin={selectedIsin} />
          </div>
        </div>
      </div>
    </div>
  );
}
