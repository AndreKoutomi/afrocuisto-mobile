import React, { useEffect, useRef } from 'react';
import {
  motion,
  useMotionTemplate,
  useMotionValue,
  useSpring,
  useTransform,
} from 'framer-motion';

export const DASHBOARD_EASE: [number, number, number, number] = [0.22, 1, 0.36, 1];

export const staggerContainer = {
  hidden: { opacity: 0 },
  show: {
    opacity: 1,
    transition: {
      staggerChildren: 0.06,
      delayChildren: 0.04,
    },
  },
};

export const bentoItemVariant = {
  hidden: { opacity: 0, y: 16, scale: 0.985 },
  show: {
    opacity: 1,
    y: 0,
    scale: 1,
    transition: {
      duration: 0.5,
      ease: DASHBOARD_EASE,
    },
  },
};

interface SpotlightCardProps {
  children: React.ReactNode;
  className?: string;
  accentColor?: string;
  style?: React.CSSProperties;
}

/**
 * Interactive Card with subtle neutral light sheen (zero orange drop-shadow).
 */
export function SpotlightCard({
  children,
  className = '',
  accentColor = 'rgba(120, 113, 108, 0.08)',
  style,
}: SpotlightCardProps) {
  const cardRef = useRef<HTMLDivElement>(null);
  const mouseX = useMotionValue(-300);
  const mouseY = useMotionValue(-300);

  const smoothX = useSpring(mouseX, { stiffness: 320, damping: 32, mass: 0.5 });
  const smoothY = useSpring(mouseY, { stiffness: 320, damping: 32, mass: 0.5 });

  const spotlightBg = useMotionTemplate`radial-gradient(260px circle at ${smoothX}px ${smoothY}px, ${accentColor}, transparent 72%)`;

  const handleMouseMove = (e: React.MouseEvent<HTMLDivElement>) => {
    const rect = cardRef.current?.getBoundingClientRect();
    if (!rect) return;
    mouseX.set(e.clientX - rect.left);
    mouseY.set(e.clientY - rect.top);
  };

  const handleMouseLeave = () => {
    mouseX.set(-300);
    mouseY.set(-300);
  };

  return (
    <motion.div
      ref={cardRef}
      variants={bentoItemVariant}
      onMouseMove={handleMouseMove}
      onMouseLeave={handleMouseLeave}
      whileHover={{ y: -3, transition: { type: 'spring', stiffness: 420, damping: 28 } }}
      className={className}
      style={{ position: 'relative', overflow: 'hidden', ...style }}
    >
      <motion.div
        aria-hidden="true"
        style={{
          position: 'absolute',
          inset: 0,
          pointerEvents: 'none',
          zIndex: 0,
          background: spotlightBg,
        }}
      />
      <div style={{ position: 'relative', zIndex: 1, height: '100%' }}>{children}</div>
    </motion.div>
  );
}

interface AnimatedCounterProps {
  value: number;
  loading?: boolean;
  suffix?: string;
  decimals?: number;
}

export function AnimatedCounter({
  value,
  loading = false,
  suffix = '',
  decimals = 0,
}: AnimatedCounterProps) {
  const motionVal = useMotionValue(0);
  const springVal = useSpring(motionVal, { stiffness: 90, damping: 20, mass: 0.8 });
  const display = useTransform(springVal, (latest) => {
    if (decimals > 0) return latest.toFixed(decimals);
    return Math.round(latest).toLocaleString('fr-FR');
  });

  useEffect(() => {
    if (!loading) {
      motionVal.set(value);
    }
  }, [value, loading, motionVal]);

  if (loading) {
    return <span className="dash-skeleton-num" />;
  }

  return (
    <span className="dash-odometer">
      <motion.span>{display}</motion.span>
      {suffix && <span className="dash-odometer-suffix">{suffix}</span>}
    </span>
  );
}

/**
 * 1. Animated Cubic-Bezier Area Sparkline with live pulsing endpoint (Recettes Card)
 */
export function AnimatedAreaChart({
  points = [2, 4, 3.5, 6, 5.2, 7.4, 8.5],
  color = '#fb5607',
  id = 'recipes-area',
}: {
  points?: number[];
  color?: string;
  id?: string;
}) {
  const safe = points.length >= 2 ? points : [2, 4, 3.5, 6, 5.2, 7.4, 8.5];
  const width = 160;
  const height = 44;
  const padX = 5;
  const padY = 6;
  const max = Math.max(...safe, 1);
  const min = Math.min(...safe, 0);
  const range = Math.max(max - min, 1);

  const coords = safe.map((val, idx) => ({
    x: padX + (idx / (safe.length - 1)) * (width - padX * 2),
    y: height - padY - ((val - min) / range) * (height - padY * 2),
  }));

  let line = `M ${coords[0].x} ${coords[0].y}`;
  for (let i = 0; i < coords.length - 1; i++) {
    const p0 = coords[i];
    const p1 = coords[i + 1];
    const midX = (p0.x + p1.x) / 2;
    line += ` C ${midX} ${p0.y}, ${midX} ${p1.y}, ${p1.x} ${p1.y}`;
  }
  const last = coords[coords.length - 1];
  const area = `${line} L ${last.x} ${height} L ${coords[0].x} ${height} Z`;

  return (
    <svg viewBox={`0 0 ${width} ${height}`} style={{ width: '100%', height: 44, display: 'block', overflow: 'visible' }} aria-hidden="true">
      <defs>
        <linearGradient id={`area-${id}`} x1="0" y1="0" x2="0" y2="1">
          <stop offset="0%" stopColor={color} stopOpacity="0.28" />
          <stop offset="100%" stopColor={color} stopOpacity="0.0" />
        </linearGradient>
      </defs>
      {[0.25, 0.5, 0.75].map((t, i) => (
        <line
          key={i}
          x1={width * t}
          y1={4}
          x2={width * t}
          y2={height - 2}
          stroke="var(--border)"
          strokeDasharray="2 3"
          strokeWidth="1"
        />
      ))}
      <motion.path
        d={area}
        fill={`url(#area-${id})`}
        initial={{ opacity: 0 }}
        animate={{ opacity: 1 }}
        transition={{ duration: 0.8, delay: 0.2 }}
      />
      <motion.path
        d={line}
        fill="none"
        stroke={color}
        strokeWidth="2.2"
        strokeLinecap="round"
        initial={{ pathLength: 0 }}
        animate={{ pathLength: 1 }}
        transition={{ duration: 1.15, ease: DASHBOARD_EASE }}
      />
      <motion.circle
        cx={last.x}
        cy={last.y}
        r="6"
        fill={color}
        initial={{ opacity: 0.35, scale: 0.6 }}
        animate={{ opacity: [0.38, 0.08, 0.38], scale: [0.7, 1.55, 0.7] }}
        transition={{ duration: 2.2, repeat: Infinity, ease: 'easeInOut' }}
      />
      <circle cx={last.x} cy={last.y} r="3" fill={color} />
    </svg>
  );
}

/**
 * 2. Animated Mobile Layout Tracks Graphic (Sections actives Card)
 */
export function AnimatedLayoutGraphic({ color = '#10b981' }: { color?: string }) {
  const bars = [
    { y: 6, w: 112, delay: 0 },
    { y: 20, w: 144, delay: 0.14 },
    { y: 34, w: 86, delay: 0.28 },
  ];

  return (
    <svg viewBox="0 0 160 44" style={{ width: '100%', height: 44, display: 'block' }} aria-hidden="true">
      {bars.map((b, i) => (
        <g key={i}>
          <rect
            x="2"
            y={b.y}
            width="154"
            height="7"
            rx="3.5"
            fill="var(--surface-muted)"
          />
          <motion.rect
            x="2"
            y={b.y}
            height="7"
            rx="3.5"
            fill={i === 1 ? color : i === 0 ? '#34d399' : 'rgba(16, 185, 129, 0.45)'}
            initial={{ width: 0 }}
            animate={{ width: [b.w * 0.88, b.w, b.w * 0.88] }}
            transition={{
              width: {
                duration: 3.2,
                delay: 0.4 + b.delay,
                repeat: Infinity,
                ease: 'easeInOut',
              },
            }}
          />
        </g>
      ))}
    </svg>
  );
}

/**
 * 3. Animated Multi-Column Rhythm Histogram (Utilisateurs Card)
 */
export function AnimatedHistogramGraphic({ color = '#f59e0b' }: { color?: string }) {
  const heights = [16, 26, 20, 32, 24, 38, 30, 40];

  return (
    <svg viewBox="0 0 160 44" style={{ width: '100%', height: 44, display: 'block' }} aria-hidden="true">
      {heights.map((h, idx) => {
        const x = 4 + idx * 19.5;
        const isPeak = idx >= 5;
        return (
          <g key={idx}>
            <rect
              x={x}
              y={4}
              width="11"
              height="38"
              rx="5.5"
              fill="var(--surface-muted)"
            />
            <motion.rect
              x={x}
              width="11"
              rx="5.5"
              fill={isPeak ? color : 'rgba(245, 158, 11, 0.45)'}
              initial={{ y: 42, height: 0 }}
              animate={{
                y: [42 - h, 42 - Math.min(40, h + (isPeak ? 3 : 1)), 42 - h],
                height: [h, Math.min(40, h + (isPeak ? 3 : 1)), h],
              }}
              transition={{
                duration: 2.6,
                delay: idx * 0.08,
                repeat: Infinity,
                ease: 'easeInOut',
              }}
            />
          </g>
        );
      })}
    </svg>
  );
}

/**
 * 4. Animated Dual Harmonic Spline Wave (Suggestions Card)
 */
export function AnimatedDualWaveGraphic({ color = '#fb5607' }: { color?: string }) {
  return (
    <svg viewBox="0 0 160 44" style={{ width: '100%', height: 44, display: 'block', overflow: 'visible' }} aria-hidden="true">
      <motion.path
        d="M 2 30 C 32 10, 56 38, 84 22 C 112 6, 134 28, 158 14"
        fill="none"
        stroke="rgba(251, 86, 7, 0.28)"
        strokeWidth="2"
        strokeDasharray="4 4"
        initial={{ pathLength: 0 }}
        animate={{ pathLength: 1 }}
        transition={{ duration: 1.2, ease: DASHBOARD_EASE }}
      />
      <motion.path
        d="M 2 34 C 28 24, 54 12, 82 24 C 110 36, 132 10, 158 18"
        fill="none"
        stroke={color}
        strokeWidth="2.2"
        strokeLinecap="round"
        initial={{ pathLength: 0 }}
        animate={{ pathLength: 1 }}
        transition={{ duration: 1.1, delay: 0.12, ease: DASHBOARD_EASE }}
      />
      {[
        { cx: 44, cy: 17, d: 0 },
        { cx: 96, cy: 27, d: 0.35 },
        { cx: 142, cy: 14, d: 0.7 },
      ].map((pt, i) => (
        <motion.circle
          key={i}
          cx={pt.cx}
          cy={pt.cy}
          r="3.2"
          fill={color}
          stroke="var(--surface)"
          strokeWidth="1.5"
          animate={{ y: [-1.8, 1.8, -1.8] }}
          transition={{ duration: 2.3, delay: pt.d, repeat: Infinity, ease: 'easeInOut' }}
        />
      ))}
    </svg>
  );
}

/**
 * 5. Animated Concentric Radar & Health Arc Graphic (Bugs Card)
 */
export function AnimatedRadarGraphic({ hasAlert }: { hasAlert: boolean }) {
  const color = hasAlert ? '#ef4444' : '#10b981';
  const soft = hasAlert ? 'rgba(239, 68, 68, 0.22)' : 'rgba(16, 185, 129, 0.22)';
  const baseHeights = hasAlert ? [24, 16, 28, 18, 26, 20] : [14, 18, 15, 20, 16, 19];

  return (
    <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', height: 44 }}>
      <svg viewBox="0 0 104 44" style={{ width: 104, height: 44, display: 'block' }} aria-hidden="true">
        {baseHeights.map((bh, idx) => {
          const x = 8 + idx * 16;
          const peak = Math.min(34, bh + (hasAlert ? 7 : 4));
          return (
            <motion.rect
              key={x}
              x={x}
              width="4.5"
              rx="2.25"
              fill={idx % 2 === 0 ? color : soft}
              initial={{ y: 38 - bh, height: bh }}
              animate={{
                y: [38 - bh, 38 - peak, 38 - bh],
                height: [bh, peak, bh],
              }}
              transition={{
                duration: hasAlert ? 1.5 : 2.6,
                delay: idx * 0.1,
                repeat: Infinity,
                ease: 'easeInOut',
              }}
            />
          );
        })}
      </svg>

      <svg width="42" height="42" viewBox="0 0 42 42" style={{ display: 'block' }} aria-hidden="true">
        <circle cx="21" cy="21" r="16" fill="none" stroke={soft} strokeWidth="2" />
        <circle cx="21" cy="21" r="9" fill="none" stroke={soft} strokeWidth="1.5" strokeDasharray="2 2" />
        <motion.g
          style={{ transformOrigin: '21px 21px' }}
          animate={{ rotate: 360 }}
          transition={{ duration: hasAlert ? 2.6 : 5, repeat: Infinity, ease: 'linear' }}
        >
          <line x1="21" y1="21" x2="21" y2="5" stroke={color} strokeWidth="2" strokeLinecap="round" />
        </motion.g>
        <circle cx="21" cy="21" r="3" fill={color} />
      </svg>
    </div>
  );
}

/**
 * 6. Animated Radial Donut Ring (for Santé & Répartition)
 */
export function AnimatedDonutRing({
  segments,
  total,
}: {
  segments: Array<{ value: number; color: string }>;
  total: number;
}) {
  const size = 112;
  const stroke = 11;
  const r = (size - stroke) / 2;
  const circ = 2 * Math.PI * r;
  const safeTotal = Math.max(total, 1);

  let cumulative = 0;

  return (
    <div style={{ position: 'relative', width: size, height: size, flexShrink: 0 }}>
      <svg width={size} height={size} viewBox={`0 0 ${size} ${size}`} style={{ display: 'block' }}>
        <circle
          cx={size / 2}
          cy={size / 2}
          r={r}
          fill="none"
          stroke="var(--surface-muted)"
          strokeWidth={stroke}
        />
        {segments.map((seg, i) => {
          const frac = seg.value / safeTotal;
          const gap = seg.value > 0 && frac < 0.99 ? 4 : 0;
          const dash = Math.max(2, frac * circ - gap);
          const offset = -cumulative * circ;
          cumulative += frac;
          if (seg.value <= 0) return null;

          return (
            <motion.circle
              key={i}
              cx={size / 2}
              cy={size / 2}
              r={r}
              fill="none"
              stroke={seg.color}
              strokeWidth={stroke}
              strokeLinecap="round"
              strokeDashoffset={offset}
              transform={`rotate(-90 ${size / 2} ${size / 2})`}
              initial={{ strokeDasharray: `0 ${circ}`, opacity: 0 }}
              animate={{ strokeDasharray: `${dash} ${circ}`, opacity: 1 }}
              transition={{ duration: 0.85, delay: 0.1 * i, ease: DASHBOARD_EASE }}
            />
          );
        })}
      </svg>
      <div
        style={{
          position: 'absolute',
          inset: 0,
          display: 'flex',
          flexDirection: 'column',
          alignItems: 'center',
          justifyContent: 'center',
          lineHeight: 1.1,
        }}
      >
        <span style={{ fontSize: 20, fontWeight: 800, color: 'var(--text-main)', fontFamily: 'var(--font-mono)' }}>
          {total}
        </span>
        <span style={{ fontSize: 9.5, fontWeight: 700, color: 'var(--text-muted)', textTransform: 'uppercase', letterSpacing: '0.06em' }}>
          Actifs
        </span>
      </div>
    </div>
  );
}
