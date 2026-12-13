import React, { useEffect, useState } from 'react';
import { Check, LayoutGrid, Palette, RotateCcw, Shapes, Type, X } from 'lucide-react';
import {
  ACCENT_COLOR_PRESETS,
  APP_FONT_LABELS,
  APP_SHAPE_LABELS,
  BOTTOM_NAV_STYLE_LABELS,
  type AppFontStyle,
  type AppShapeStyle,
  type BottomNavStyle,
} from '../types/wrestling';
import { sanitizeHexColor } from '../lib/wrestlingService';

interface ColorPickerModalProps {
  open: boolean;
  currentColor: string;
  currentFont: AppFontStyle;
  currentShape: AppShapeStyle;
  currentBottomStyle: BottomNavStyle;
  showBottomBookmarks: boolean;
  onClose: () => void;
  onSelectColor: (hex: string) => void;
  onSelectFont: (font: AppFontStyle) => void;
  onSelectShape: (shape: AppShapeStyle) => void;
  onSelectBottomStyle: (style: BottomNavStyle) => void;
  onToggleBottomBookmarks: (show: boolean) => void;
}

export function ColorPickerModal({
  open,
  currentColor,
  currentFont,
  currentShape,
  currentBottomStyle,
  showBottomBookmarks,
  onClose,
  onSelectColor,
  onSelectFont,
  onSelectShape,
  onSelectBottomStyle,
  onToggleBottomBookmarks,
}: ColorPickerModalProps) {
  const [hexDraft, setHexDraft] = useState(currentColor);

  useEffect(() => {
    if (open) {
      setHexDraft(currentColor);
    }
  }, [open, currentColor]);

  if (!open) return null;

  const validDraft = sanitizeHexColor(hexDraft, currentColor);

  const handleApplyHex = (nextHex: string) => {
    const clean = sanitizeHexColor(nextHex, '#DC2626');
    setHexDraft(clean);
    onSelectColor(clean);
  };

  return (
    <div
      className="fixed inset-0 z-50 bg-black/75 backdrop-blur-sm flex items-center justify-center p-4"
      onClick={onClose}
    >
      <div
        onClick={(e) => e.stopPropagation()}
        className="w-full max-w-md max-h-[90vh] overflow-y-auto rounded-2xl border border-zinc-200 dark:border-zinc-800 bg-white dark:bg-[#12141A] p-5 space-y-5"
      >
        <div className="flex items-center justify-between">
          <div className="flex items-center gap-2">
            <Palette className="w-5 h-5 text-[var(--app-accent-ink)]" />
            <h3 className="text-base font-bold text-zinc-900 dark:text-zinc-100">
              تخصيص المظهر واللون والخيارات
            </h3>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="إغلاق"
            className="p-1.5 rounded-lg text-zinc-500 hover:bg-zinc-100 dark:hover:bg-zinc-800 cursor-pointer"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        <p className="text-xs text-zinc-500 dark:text-zinc-400 leading-relaxed">
          اختر اللون المفضل (بما فيها الأسود الملكي)، نوع الخط، شكل الأزرار، وخيارات الشريط السفلي.
        </p>

        {/* Preset Swatches */}
        <div className="grid grid-cols-3 gap-2.5">
          {ACCENT_COLOR_PRESETS.map((preset) => {
            const active = validDraft.toUpperCase() === preset.hex.toUpperCase();
            const isBlack = preset.hex.toUpperCase() === '#000000';
            return (
              <button
                key={preset.hex}
                type="button"
                onClick={() => handleApplyHex(preset.hex)}
                className={`flex flex-col items-center gap-1.5 p-2 rounded-xl border transition-colors cursor-pointer ${
                  active
                    ? 'border-[var(--app-accent-border)] bg-[var(--app-accent-soft)]'
                    : 'border-zinc-200 dark:border-zinc-800 hover:bg-zinc-50 dark:hover:bg-zinc-900'
                }`}
              >
                <div className="relative w-9 h-9 flex items-center justify-center">
                  <svg viewBox="0 0 36 36" className="w-9 h-9">
                    <circle
                      cx="18"
                      cy="18"
                      r="16.5"
                      fill={preset.hex}
                      stroke={isBlack ? '#52525B' : 'transparent'}
                      strokeWidth={isBlack ? '1.5' : '0'}
                    />
                  </svg>
                  {active && <Check className="w-4 h-4 text-white absolute" />}
                </div>
                <span className="text-[11px] font-semibold text-zinc-700 dark:text-zinc-300 truncate max-w-full">
                  {preset.name}
                </span>
              </button>
            );
          })}
        </div>

        {/* Custom Color Picker + Hex Input */}
        <div className="p-3.5 rounded-xl border border-zinc-200 dark:border-zinc-800 bg-zinc-50 dark:bg-zinc-900/70 space-y-2.5">
          <label className="block text-xs font-bold text-zinc-700 dark:text-zinc-300">
            لون مخصص حسب رغبتك
          </label>
          <div className="flex items-center gap-3">
            <input
              type="color"
              value={validDraft}
              onChange={(e) => handleApplyHex(e.target.value)}
              aria-label="اختيار لون مخصص"
              className="w-12 h-10 rounded-lg border border-zinc-300 dark:border-zinc-700 bg-transparent cursor-pointer shrink-0"
            />
            <input
              type="text"
              dir="ltr"
              maxLength={7}
              value={hexDraft}
              onChange={(e) => {
                const raw = e.target.value;
                setHexDraft(raw);
                if (/^#[0-9A-Fa-f]{6}$/.test(raw.trim())) {
                  onSelectColor(raw.trim().toUpperCase());
                }
              }}
              placeholder="#000000"
              className="flex-1 h-10 px-3 rounded-lg border border-zinc-200 dark:border-zinc-800 bg-white dark:bg-zinc-950 font-mono-tabular text-sm text-zinc-900 dark:text-zinc-100 focus:outline-none focus:ring-2 focus:ring-[var(--app-accent-border)]"
            />
          </div>
        </div>

        {/* App Font Style */}
        <div className="space-y-2">
          <div className="flex items-center gap-1.5 text-xs font-bold text-zinc-700 dark:text-zinc-300">
            <Type className="w-3.5 h-3.5 text-[var(--app-accent-ink)]" />
            <span>خط التطبيق العام</span>
          </div>
          <div className="grid grid-cols-2 gap-2">
            {(Object.keys(APP_FONT_LABELS) as AppFontStyle[]).map((fontKey) => {
              const selected = currentFont === fontKey;
              return (
                <button
                  key={fontKey}
                  type="button"
                  onClick={() => onSelectFont(fontKey)}
                  className={`px-3 py-2 rounded-xl border text-xs font-bold transition-colors cursor-pointer ${
                    selected
                      ? 'border-[var(--app-accent-border)] bg-[var(--app-accent-soft)] text-[var(--app-accent-ink)]'
                      : 'border-zinc-200 dark:border-zinc-800 text-zinc-600 dark:text-zinc-400 hover:bg-zinc-50 dark:hover:bg-zinc-900'
                  }`}
                >
                  {APP_FONT_LABELS[fontKey]}
                </button>
              );
            })}
          </div>
        </div>

        {/* App Shape Style */}
        <div className="space-y-2">
          <div className="flex items-center gap-1.5 text-xs font-bold text-zinc-700 dark:text-zinc-300">
            <Shapes className="w-3.5 h-3.5 text-[var(--app-accent-ink)]" />
            <span>شكل الأزرار والبطاقات</span>
          </div>
          <div className="grid grid-cols-3 gap-2">
            {(Object.keys(APP_SHAPE_LABELS) as AppShapeStyle[]).map((shapeKey) => {
              const selected = currentShape === shapeKey;
              return (
                <button
                  key={shapeKey}
                  type="button"
                  onClick={() => onSelectShape(shapeKey)}
                  className={`px-2.5 py-2 rounded-xl border text-xs font-bold transition-colors cursor-pointer ${
                    selected
                      ? 'border-[var(--app-accent-border)] bg-[var(--app-accent-soft)] text-[var(--app-accent-ink)]'
                      : 'border-zinc-200 dark:border-zinc-800 text-zinc-600 dark:text-zinc-400 hover:bg-zinc-50 dark:hover:bg-zinc-900'
                  }`}
                >
                  {APP_SHAPE_LABELS[shapeKey]}
                </button>
              );
            })}
          </div>
        </div>

        {/* Bottom Navigation Bar Options */}
        <div className="p-3.5 rounded-xl border border-zinc-200 dark:border-zinc-800 bg-zinc-50 dark:bg-zinc-900/70 space-y-3">
          <div className="flex items-center gap-1.5 text-xs font-bold text-zinc-700 dark:text-zinc-300">
            <LayoutGrid className="w-3.5 h-3.5 text-[var(--app-accent-ink)]" />
            <span>الخيارات السفلية (الشريط السفلي)</span>
          </div>

          <div className="grid grid-cols-3 gap-1.5">
            {(Object.keys(BOTTOM_NAV_STYLE_LABELS) as BottomNavStyle[]).map((styleKey) => {
              const selected = currentBottomStyle === styleKey;
              return (
                <button
                  key={styleKey}
                  type="button"
                  onClick={() => onSelectBottomStyle(styleKey)}
                  className={`px-2 py-2 rounded-lg border text-[11px] font-bold transition-colors cursor-pointer ${
                    selected
                      ? 'border-[var(--app-accent-border)] bg-[var(--app-accent)] text-[var(--app-accent-on)]'
                      : 'border-zinc-200 dark:border-zinc-800 bg-white dark:bg-zinc-950 text-zinc-600 dark:text-zinc-400'
                  }`}
                >
                  {BOTTOM_NAV_STYLE_LABELS[styleKey]}
                </button>
              );
            })}
          </div>

          <label className="flex items-center justify-between gap-2 pt-1 cursor-pointer">
            <span className="text-xs font-semibold text-zinc-700 dark:text-zinc-300">
              إظهار زر المحفوظات في الخيارات السفلية
            </span>
            <input
              type="checkbox"
              checked={showBottomBookmarks}
              onChange={(e) => onToggleBottomBookmarks(e.target.checked)}
              className="w-4 h-4 accent-[var(--app-accent)] cursor-pointer"
            />
          </label>
        </div>

        {/* Live Preview */}
        <div className="p-3.5 app-card-shape border border-zinc-200 dark:border-zinc-800 flex items-center justify-between gap-3">
          <div className="space-y-0.5">
            <span className="text-xs font-bold text-[var(--app-accent-ink)]">معاينة فورية</span>
            <p className="text-xs text-zinc-500">سيظهر لون وشكل التطبيق بهذا النمط</p>
          </div>
          <span className="px-4 py-2 app-btn-shape border border-[var(--app-accent-border)] bg-[var(--app-accent)] text-[var(--app-accent-on)] text-xs font-bold">
            زر رئيسي
          </span>
        </div>

        <div className="flex items-center justify-between gap-2 pt-1">
          <button
            type="button"
            onClick={() => {
              handleApplyHex('#DC2626');
              onSelectFont('default');
              onSelectShape('rounded');
              onSelectBottomStyle('glass');
              onToggleBottomBookmarks(false);
            }}
            className="inline-flex items-center gap-1.5 px-3 py-2 rounded-lg text-xs font-semibold text-zinc-600 dark:text-zinc-300 hover:bg-zinc-100 dark:hover:bg-zinc-800 cursor-pointer"
          >
            <RotateCcw className="w-3.5 h-3.5" />
            <span>الوضع الافتراضي</span>
          </button>

          <button
            type="button"
            onClick={onClose}
            className="px-5 py-2 app-btn-shape border border-[var(--app-accent-border)] bg-[var(--app-accent)] hover:bg-[var(--app-accent-hover)] text-[var(--app-accent-on)] text-xs font-bold cursor-pointer"
          >
            تم
          </button>
        </div>
      </div>
    </div>
  );
}
