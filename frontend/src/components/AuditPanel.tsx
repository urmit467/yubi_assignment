import React from 'react';

interface AuditPanelProps {
  audit: {
    engine_ver: string;
    term_sheet_ver: number;
    snapshot_hash: string | null;
    elasticity_ver: number;
    input_hash: string | null;
    settled_on: string;
  };
}

export const AuditPanel: React.FC<AuditPanelProps> = ({ audit }) => {
  return (
    <div className="card">
      <div className="card-body">
        <div className="card-header">
          <div>
            <div className="card-title">Audit / Replay</div>
            <div className="card-sub">
              Bit-replayable record keyed by SHA-256 of all inputs
            </div>
          </div>
        </div>

        <div className="audit-row">
          <div className="audit-field">
            <div className="audit-label">Engine version</div>
            <div className="audit-value">{audit.engine_ver}</div>
          </div>
          <div className="audit-field">
            <div className="audit-label">Elasticity version</div>
            <div className="audit-value">{audit.elasticity_ver}</div>
          </div>
          <div className="audit-field">
            <div className="audit-label">Term sheet version</div>
            <div className="audit-value">{audit.term_sheet_ver}</div>
          </div>
          <div className="audit-field">
            <div className="audit-label">Settled on</div>
            <div className="audit-value">{audit.settled_on}</div>
          </div>
        </div>

        <div className="audit-row">
          <div className="audit-field" style={{ flex: 1, minWidth: 'unset' }}>
            <div className="audit-label">Input hash</div>
            <div className="audit-value hash">
              {audit.input_hash ?? '—'}
            </div>
          </div>
          <div className="audit-field" style={{ flex: 1, minWidth: 'unset' }}>
            <div className="audit-label">Snapshot hash</div>
            <div className="audit-value hash">
              {audit.snapshot_hash ?? '—'}
            </div>
          </div>
        </div>
      </div>
    </div>
  );
};
