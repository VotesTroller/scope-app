import React, { useMemo } from 'react';
import { AlertTriangle, Wand2, Sparkles } from 'lucide-react';

const PRESETS = [
  '#ef4444', // Red
  '#ea580c', // Orange
  '#d97706', // Amber
  '#16a34a', // Green
  '#0d9488', // Teal
  '#3b82f6', // Blue
  '#6366f1', // Indigo
  '#9333ea', // Purple
  '#db2777', // Pink
  '#475569', // Slate
];

const KEYWORD_COLORS: Record<string, string> = {
  'math': '#3b82f6', // Blue
  'calc': '#3b82f6',
  'alg': '#3b82f6',
  'phys': '#8b5cf6', // Violet
  'chem': '#10b981', // Emerald
  'bio': '#22c55e', // Green
  'sci': '#22c55e',
  'eng': '#f59e0b', // Amber
  'lit': '#f59e0b',
  'hist': '#d97706', // Amber (Darker)
  'geo': '#059669', // Teal
  'art': '#ec4899', // Pink
  'des': '#ec4899',
  'mus': '#db2777', // Pink
  'comp': '#64748b', // Slate
  'code': '#64748b',
  'dev': '#64748b',
  'tech': '#64748b',
  'bus': '#0ea5e9', // Sky
  'econ': '#0ea5e9',
};

interface ColorPickerProps {
  selectedColor: string;
  onSelect: (color: string) => void;
  subjectName?: string;
}

// --- Utility Functions ---

const hexToRgb = (hex: string) => {
  const result = /^#?([a-f\d]{2})([a-f\d]{2})([a-f\d]{2})$/i.exec(hex);
  return result ? {
    r: parseInt(result[1], 16),
    g: parseInt(result[2], 16),
    b: parseInt(result[3], 16)
  } : null;
};

const rgbToHex = (r: number, g: number, b: number) => {
  return "#" + ((1 << 24) + (r << 16) + (g << 8) + b).toString(16).slice(1);
};

// Calculate relative luminance (per WCAG 2.0)
const getLuminance = (r: number, g: number, b: number) => {
  const a = [r, g, b].map(v => {
    v /= 255;
    return v <= 0.03928 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4);
  });
  return a[0] * 0.2126 + a[1] * 0.7152 + a[2] * 0.0722;
};

// Calculate contrast ratio between two hex colors
const getContrast = (hex1: string, hex2: string) => {
    const rgb1 = hexToRgb(hex1);
    const rgb2 = hexToRgb(hex2);
    if (!rgb1 || !rgb2) return 1;
    
    const l1 = getLuminance(rgb1.r, rgb1.g, rgb1.b);
    const l2 = getLuminance(rgb2.r, rgb2.g, rgb2.b);
    
    const lighter = Math.max(l1, l2);
    const darker = Math.min(l1, l2);
    
    return (lighter + 0.05) / (darker + 0.05);
};

const lightenColor = (hex: string, percent: number) => {
    const rgb = hexToRgb(hex);
    if (!rgb) return hex;
    
    // Mix with white
    const r = Math.min(255, Math.round(rgb.r + (255 - rgb.r) * percent));
    const g = Math.min(255, Math.round(rgb.g + (255 - rgb.g) * percent));
    const b = Math.min(255, Math.round(rgb.b + (255 - rgb.b) * percent));
    
    return rgbToHex(r, g, b);
};

const BACKGROUND_COLOR = '#0f172a'; // slate-900

const findReadableColor = (hex: string): string => {
    let currentHex = hex;
    let attempts = 0;
    // Aim for good visibility (WCAG AA 4.5ish or at least 3.0 for graphics)
    while (getContrast(currentHex, BACKGROUND_COLOR) < 4.5 && attempts < 20) {
        currentHex = lightenColor(currentHex, 0.15);
        attempts++;
    }
    return currentHex;
};

const ColorPicker: React.FC<ColorPickerProps> = ({ selectedColor, onSelect, subjectName }) => {
    
  // Check contrast against the dashboard background
  const contrast = useMemo(() => getContrast(selectedColor, BACKGROUND_COLOR), [selectedColor]);
  
  // Warn if contrast is low (meaning color is too dark and blends into background)
  // 3.0 is the WCAG AA minimum for graphical objects/large text
  const isPoorContrast = contrast < 3.0; 
  
  const suggestedColor = useMemo(() => isPoorContrast ? findReadableColor(selectedColor) : null, [selectedColor, isPoorContrast]);

  const handleSmartSuggest = () => {
    if (!subjectName) {
        // Random if no name
        const random = PRESETS[Math.floor(Math.random() * PRESETS.length)];
        onSelect(random);
        return;
    }

    const lower = subjectName.toLowerCase();
    
    // 1. Check keywords
    for (const [key, color] of Object.entries(KEYWORD_COLORS)) {
        if (lower.includes(key)) {
            onSelect(color);
            return;
        }
    }

    // 2. Fallback: Hash the string to pick a stable random color from presets
    let hash = 0;
    for (let i = 0; i < lower.length; i++) {
        hash = lower.charCodeAt(i) + ((hash << 5) - hash);
    }
    const index = Math.abs(hash) % PRESETS.length;
    onSelect(PRESETS[index]);
  };

  return (
    <div className="space-y-3">
      <div className="flex justify-between items-center">
        <label className="block text-xs font-bold text-slate-500 uppercase">Subject Color</label>
        <button 
            onClick={handleSmartSuggest}
            type="button"
            className="flex items-center gap-1.5 text-[10px] font-bold uppercase tracking-wider text-indigo-400 hover:text-indigo-300 transition-colors bg-indigo-500/10 px-2 py-1 rounded-md border border-indigo-500/20 hover:border-indigo-500/40"
            title="Auto-select color based on name"
        >
            <Sparkles className="w-3 h-3" />
            Suggest
        </button>
      </div>
      
      <div className="flex flex-wrap gap-3">
        {PRESETS.map((color) => (
          <button
            key={color}
            onClick={() => onSelect(color)}
            className={`w-8 h-8 rounded-full transition-transform hover:scale-110 focus:outline-none ring-2 ring-offset-2 ring-offset-slate-900 ${
              selectedColor === color ? 'ring-slate-400 scale-110' : 'ring-transparent'
            }`}
            style={{ backgroundColor: color }}
            aria-label={`Select color ${color}`}
          />
        ))}
        <div className="relative">
          <input
            type="color"
            value={selectedColor}
            onChange={(e) => onSelect(e.target.value)}
            className="w-8 h-8 rounded-full overflow-hidden opacity-0 absolute inset-0 cursor-pointer"
          />
          <div 
            className="w-8 h-8 rounded-full border-2 border-slate-700 bg-slate-800 flex items-center justify-center text-slate-400 hover:border-slate-500 cursor-pointer"
            style={{ backgroundColor: PRESETS.includes(selectedColor) ? undefined : selectedColor }}
          >
             {!PRESETS.includes(selectedColor) ? '' : '+'}
          </div>
        </div>
      </div>
      
      <div className="flex items-center gap-2 mt-2">
         <span className="text-xs text-slate-500 uppercase font-bold">Hex</span>
         <input
            type="text"
            value={selectedColor}
            onChange={(e) => onSelect(e.target.value)}
            className="w-24 bg-slate-950 border border-slate-800 rounded-lg px-2 py-1 text-xs font-mono outline-none focus:ring-2 focus:ring-slate-700 uppercase text-white"
         />
      </div>

      {isPoorContrast && suggestedColor && (
          <div className="flex items-start gap-3 p-3 bg-amber-900/20 border border-amber-900/50 rounded-xl text-amber-200 text-sm animate-in slide-in-from-top-2">
              <AlertTriangle className="w-5 h-5 shrink-0 text-amber-500 mt-0.5" />
              <div className="flex-1">
                  <p className="font-bold mb-1 text-amber-400">Low Visibility Warning</p>
                  <p className="text-xs text-amber-200/70 mb-2 leading-relaxed">
                      This color is too dark. It may be hard to see against the dashboard background.
                  </p>
                  <button 
                    onClick={() => onSelect(suggestedColor)}
                    className="flex items-center gap-1.5 text-xs font-bold bg-amber-500/20 hover:bg-amber-500/30 text-amber-200 px-3 py-1.5 rounded-lg transition-colors border border-amber-500/20"
                  >
                      <Wand2 className="w-3.5 h-3.5" />
                      Auto-fix to {suggestedColor}
                  </button>
              </div>
          </div>
      )}
    </div>
  );
};

export default ColorPicker;