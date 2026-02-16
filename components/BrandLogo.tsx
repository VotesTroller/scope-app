import React from 'react';
import { Layers } from 'lucide-react';

interface BrandLogoProps {
  className?: string;
  textSize?: string;
}

const BrandLogo: React.FC<BrandLogoProps> = ({ className = "", textSize = "text-xl" }) => {
  return (
    <div className={`flex items-center gap-3 ${className}`}>
      {/* Icon wrapped in Grey Rounded Square (Mobile Style) */}
      <div className="bg-slate-800 text-slate-200 p-2 rounded-xl shadow-lg shadow-black/20 ring-1 ring-white/10">
        <Layers className="w-5 h-5" />
      </div>
      <h1 className={`${textSize} font-medium tracking-tight text-white`}>Scope</h1>
    </div>
  );
};

export default BrandLogo;