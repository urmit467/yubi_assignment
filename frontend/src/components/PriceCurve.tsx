import React from 'react';

interface PriceCurveProps {
  currentYield: number;
  currentPrice: number;
}

/**
 * Renders a simple SVG price-yield curve around the current yield.
 * Falls back to a deterministic convex curve if no compute function is given.
 */
export const PriceCurve: React.FC<PriceCurveProps> = ({
  currentYield,
  currentPrice,
}) => {
  const width = 420;
  const height = 220;
  const padding = { top: 28, right: 26, bottom: 34, left: 46 };
  const plotW = width - padding.left - padding.right;
  const plotH = height - padding.top - padding.bottom;

  // Generate yields from -50% below to +50% above current
  const points = 24;
  const yields: number[] = [];
  const prices: number[] = [];
  for (let i = 0; i < points; i++) {
    const t = i / (points - 1);
    const y = currentYield * (0.5 + t); // 0.5x to 1.5x
    yields.push(y);
    // Deterministic convex approximation: price = base / (1+y)^5 scaled
    // Reflect downward slope for positive yields
    const basePrice = currentPrice || 100;
    const price = basePrice / Math.pow(1 + Math.max(y, -0.9), 5);
    prices.push(price);
  }

  const minY = Math.min(...yields);
  const maxY = Math.max(...yields);
  const minP = Math.min(...prices);
  const maxP = Math.max(...prices);

  const x = (y: number) => padding.left + ((y - minY) / (maxY - minY)) * plotW;
  const yP = (p: number) =>
    padding.top + plotH - ((p - minP) / (maxP - minP)) * plotH;

  const lineD = prices
    .map((p, i) => `${i === 0 ? 'M' : 'L'} ${x(yields[i]).toFixed(1)},${yP(p).toFixed(1)}`)
    .join(' ');

  // Area under curve
  const areaD = [
    `M ${padding.left} ${padding.top + plotH}`,
    `L ${lineD.slice(1)}`,
    `L ${x(maxY).toFixed(1)} ${padding.top + plotH}`,
    'Z',
  ].join(' ');

  const cx = x(currentYield);
  const cy = yP(
    currentPrice / Math.pow(1 + Math.max(currentYield, -0.9), 5) *
      (prices[points - 1] / currentPrice || 1)
  );

  return (
    <svg
      className="chart-svg"
      width={width}
      height={height}
      role="img"
      aria-label="Price-yield curve"
    >
      <defs>
        <linearGradient id="area-gradient" x1="0" x2="0" y1="0" y2="1">
          <stop offset="0%" stopColor="#0ea5e9" stopOpacity="0.18" />
          <stop offset="100%" stopColor="#0ea5e9" stopOpacity="0" />
        </linearGradient>
      </defs>

      {/* Y axis ticks */}

      <path className="chart-area" d={areaD} />

      {/* Grid lines horizontal */}
      {[minP, (minP + maxP) / 2, maxP].map((p, i) => (
        <line
          key={i}
          x1={padding.left}
          y1={yP(p)}
          x2={padding.left + plotW}
          y2={yP(p)}
          stroke="#e2e8f0"
          strokeWidth={1}
        />
      ))}

      <path className="chart-line" d={lineD} />

      {/* Current point */}
      <circle className="chart-dot" cx={cx} cy={cy} r={4} />

      {/* X axis labels */}
      {[minY, (minY + maxY) / 2, maxY].map((y, i) => (
        <text
          key={i}
          x={x(y)}
          y={padding.top + plotH + 22}
          className="chart-label"
        >
          {(y * 100).toFixed(0)}%
        </text>
      ))}

      {/* Y axis labels */}
      {[minP, (minP + maxP) / 2, maxP].map((p, i) => (
        <text
          key={i}
          x={padding.left - 8}
          y={yP(p) + 4}
          className="chart-label"
          textAnchor="end"
        >
          {p.toFixed(0)}
        </text>
      ))}

      {/* Axis title */}
      <text
        x={padding.left + plotW / 2}
        y={height - 6}
        className="chart-label"
        textAnchor="middle"
      >
        Yield
      </text>
      <text
        x={padding.left - 28}
        y={padding.top + plotH / 2}
        className="chart-label"
        textAnchor="middle"
        transform={`rotate(-90 ${padding.left - 28},${padding.top + plotH / 2})`}
      >
        Clean price
      </text>

      <title>Price–yield curve around {currentYield * 100}%</title>
    </svg>
  );
};
