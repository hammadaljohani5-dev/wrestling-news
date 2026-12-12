import React from 'react';

export function BrandMark({ className = 'w-8 h-8' }: { className?: string }) {
  return (
    <svg
      viewBox="0 0 40 40"
      fill="none"
      xmlns="http://www.w3.org/2000/svg"
      className={className}
      aria-hidden="true"
    >
      <rect width="40" height="40" rx="10" className="fill-[var(--app-accent)]" />
      {/* Wrestling ring ropes geometric mark */}
      <path
        d="M9 14.5L20 9.5L31 14.5"
        stroke="white"
        strokeWidth="2.2"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
      <path
        d="M9 20L20 15L31 20"
        stroke="white"
        strokeOpacity="0.85"
        strokeWidth="2"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
      <path
        d="M9 25.5L20 20.5L31 25.5"
        stroke="white"
        strokeOpacity="0.7"
        strokeWidth="1.8"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
      {/* Corner turnbuckle posts */}
      <line x1="9" y1="13" x2="9" y2="29" stroke="white" strokeWidth="2.2" strokeLinecap="round" />
      <line x1="31" y1="13" x2="31" y2="29" stroke="white" strokeWidth="2.2" strokeLinecap="round" />
      <line x1="20" y1="9" x2="20" y2="31" stroke="#FBBF24" strokeWidth="2.4" strokeLinecap="round" />
    </svg>
  );
}
