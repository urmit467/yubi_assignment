import React from 'react';

interface SampleBond {
  isin: string;
  coupon: string;
  freq: number;
  day_count: string;
  maturity: string;
}

interface BlotterProps {
  bonds?: SampleBond[];
  selected: string | null;
  onSelect: (isin: string) => void;
}

const SAMPLES: SampleBond[] = [
  {
    isin: 'UST-2Y-5.00',
    coupon: '5.00%',
    freq: 2,
    day_count: 'ACT/ACT ICMA',
    maturity: '2027-06-15',
  },
  {
    isin: 'GILT-10Y-4.25',
    coupon: '4.25%',
    freq: 2,
    day_count: 'ACT/ACT ICMA',
    maturity: '2034-01-31',
  },
  {
    isin: 'ZERO-5Y',
    coupon: '0.00%',
    freq: 1,
    day_count: 'ACT/365F',
    maturity: '2030-01-01',
  },
  {
    isin: 'CORP-5Y-6.00',
    coupon: '6.00%',
    freq: 4,
    day_count: '30/360 US',
    maturity: '2030-03-31',
  },
];

export const Blotter: React.FC<BlotterProps> = ({
  bonds = SAMPLES,
  selected,
  onSelect,
}) => {
  return (
    <div className="blotter-list">
      {bonds.map((bond) => (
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
export { SAMPLES };
