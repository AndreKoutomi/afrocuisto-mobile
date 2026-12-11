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
  hidden: { opacity: 0, y: 20, scale: 0.985 },
  show: {
    opacity: 1,
    y: 0,
    scale: 1,
    transition: {
      duration: 0.55,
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
 * Interactive Bento Card with cursor-following radial spotlight,
 * subtle border illumination, and spring hover elevation.
 */
export function SpotlightCard({
  children,
  className = '',
  accentColor = 'rgba(251, 86, 7, 0.16)',
  style,
}: SpotlightCardProps) {
  const cardRef = useRef<HTMLDivElement>(null);
  const mouseX = useMotionValue(-300);
  const mouseY = useMotionValue(-300);

  const smoothX = useSpring(mouseX, { stiffness: 320, damping: 32, mass: 0.5 });
  const smoothY = useSpring(mouseY, { stiffness: 320, damping: 32, mass: 0.5 });

  const spotlightBg = useMotionTemplate`radial-gradient(320px circle at ${smoothX}px ${smoothY}px, ${accentColor}, transparent 72%)`;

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
      className={`dash-bento-card ${className}`}
      style={style}
    >
      <motion.div
        aria-hidden="true"
        className="dash-spotlight-layer"
        style={{ background: spotlightBg }}
      />
      <div className="dash-bento-inner">{children}</div>
    </motion.div>
  );
}

interface AnimatedCounterProps {
  value: number;
  loading?: boolean;
  suffix?: string;
  decimals?: number;
}

/**
 * Spring-driven numeric counter that smoothly counts up to the target value.
 */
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

interface RadialGaugeProps {
  percentage: number;
  size?: number;
  strokeWidth?: number;
  label?: string;
}

/**
 * Animated SVG circular gauge with spring path drawing.
 */
export function RadialGauge({
  percentage,
  size = 86,
  strokeWidth = 7,
  label = 'Santé',
}: RadialGaugeProps) {
  const clamped = Math.max(0, Math.min(100, percentage));
  const radius = (size - strokeWidth) / 2;
  const circumference = 2 * Math.PI * radius;
  const offset = circumference - (clamped / 100) * circumference;

  return (
    <div className="dash-radial-gauge" style={{ width: size, height: size }}>
      <svg width={size} height={size} viewBox={`0 0 ${size} ${size}`}>
        <defs>
          <linearGradient id="dashGaugeGrad" x1="0%" y1="0%" x2="100%" y2="100%">
            <stop offset="0%" stopColor="#fb5607" />
            <stop offset="55%" stopColor="#ff8c38" />
            <stop offset="100%" stopColor="#10b981" />
          </linearGradient>
        </defs>
        <circle
          cx={size / 2}
          cy={size / 2}
          r={radius}
          fill="none"
          stroke="rgba(255, 255, 255, 0.12)"
          strokeWidth={strokeWidth}
        />
        <motion.circle
          cx={size / 2}
          cy={size / 2}
          r={radius}
          fill="none"
          stroke="url(#dashGaugeGrad)"
          strokeWidth={strokeWidth}
          strokeLinecap="round"
          strokeDasharray={circumference}
          initial={{ strokeDashoffset: circumference }}
          animate={{ strokeDashoffset: offset }}
          transition={{ duration: 1.15, ease: DASHBOARD_EASE, delay: 0.25 }}
          transform={`rotate(-90 ${size / 2} ${size / 2})`}
        />
      </svg>
      <div className="dash-radial-center">
        <span className="dash-radial-value">{clamped}%</span>
        <span className="dash-radial-label">{label}</span>
      </div>
    </div>
  );
}

interface AreaSparklineProps {
  points: number[];
  color?: string;
  height?: number;
  id?: string;
}

/**
 * Smooth cubic-bezier SVG area sparkline with pathLength draw animation.
 */
export function AreaSparkline({
  points,
  color = '#fb5607',
  height = 54,
  id = 'spark',
}: AreaSparklineProps) {
  const safePoints = points.length >= 2 ? points : [1, 2, 2, 3, 4, 5, 6];
  const width = 220;
  const padY = 6;
  const max = Math.max(...safePoints, 1);
  const min = Math.min(...safePoints, 0);
  const range = Math.max(max - min, 1);

  const coords = safePoints.map((val, idx) => {
    const x = (idx / (safePoints.length - 1)) * width;
    const y = height - padY - ((val - min) / range) * (height - padY * 2);
    return { x, y };
  });

  let linePath = `M ${coords[0].x} ${coords[0].y}`;
  for (let i = 0; i < coords.length - 1; i++) {
    const p0 = coords[i];
    const p1 = coords[i + 1];
    const midX = (p0.x + p1.x) / 2;
    linePath += ` C ${midX} ${p0.y}, ${midX} ${p1.y}, ${p1.x} ${p1.y}`;
  }

  const areaPath = `${linePath} L ${width} ${height} L 0 ${height} Z`;
  const last = coords[coords.length - 1];

  return (
    <svg
      viewBox={`0 0 ${width} ${height}`}
      className="dash-sparkline-svg"
      preserveAspectRatio="none"
      style={{ height }}
    >
      <defs>
        <linearGradient id={`grad-${id}`} x1="0" y1="0" x2="0" y2="1">
          <stop offset="0%" stopColor={color} stopOpacity="0.32" />
          <stop offset="100%" stopColor={color} stopOpacity="0" />
        </linearGradient>
      </defs>
      <motion.path
        d={areaPath}
        fill={`url(#grad-${id})`}
        initial={{ opacity: 0 }}
        animate={{ opacity: 1 }}
        transition={{ duration: 0.9, delay: 0.25 }}
      />
      <motion.path
        d={linePath}
        fill="none"
        stroke={color}
        strokeWidth="2.4"
        strokeLinecap="round"
        initial={{ pathLength: 0, opacity: 0.4 }}
        animate={{ pathLength: 1, opacity: 1 }}
        transition={{ duration: 1.1, ease: DASHBOARD_EASE, delay: 0.15 }}
      />
      <motion.circle
        cx={last.x}
        cy={last.y}
        r="3.6"
        fill={color}
        stroke="var(--surface)"
        strokeWidth="2"
        initial={{ scale: 0, opacity: 0 }}
        animate={{ scale: 1, opacity: 1 }}
        transition={{ delay: 1.05, type: 'spring', stiffness: 400, damping: 20 }}
      />
    </svg>
  );
}
