import React from 'react';
import { Home, Target, BarChart2, User } from 'lucide-react';
import BrandLogo from './BrandLogo';

interface SidebarProps {
  currentView: 'dashboard' | 'focus' | 'statistics' | 'profile';
  setCurrentView: (view: 'dashboard' | 'focus' | 'statistics' | 'profile') => void;
  setActiveSubjectId: (id: string | null) => void;
}

const Sidebar: React.FC<SidebarProps> = ({ currentView, setCurrentView, setActiveSubjectId }) => {
  return (
    // Changed: md:flex -> lg:flex, md:sticky -> lg:sticky, md:top-0 -> lg:top-0
    // This ensures Sidebar is hidden on Tablets (<1024px) and only shows on Laptops/PCs
    <aside className="hidden lg:flex flex-col w-64 h-screen lg:sticky lg:top-0 bg-slate-950 border-r border-slate-800/50 z-40 transition-all duration-300 shrink-0">
      {/* Brand - Updated to use BrandLogo for consistency */}
      <div className="h-20 flex items-center px-6 border-b border-slate-800/50">
        <BrandLogo textSize="text-xl" />
      </div>

      {/* Navigation */}
      <div className="flex-1 py-6 px-3 space-y-1">
          <button 
            onClick={() => {
                setCurrentView('dashboard');
                setActiveSubjectId(null);
            }}
            className={`w-full flex items-center gap-3 px-4 py-3 rounded-xl transition-all duration-200 group text-left ${
                currentView === 'dashboard' 
                ? 'bg-indigo-600/10 text-indigo-400' 
                : 'text-slate-400 hover:text-slate-200 hover:bg-slate-900'
            }`}
          >
              <Home className={`w-5 h-5 ${currentView === 'dashboard' ? 'text-indigo-400' : 'text-slate-500 group-hover:text-slate-300'}`} />
              <span className="font-medium text-sm">Dashboard</span>
          </button>
          
          <button 
            onClick={() => setCurrentView('focus')}
            className={`w-full flex items-center gap-3 px-4 py-3 rounded-xl transition-all duration-200 group text-left ${
                currentView === 'focus' 
                ? 'bg-indigo-600/10 text-indigo-400' 
                : 'text-slate-400 hover:text-slate-200 hover:bg-slate-900'
            }`}
          >
              <Target className={`w-5 h-5 ${currentView === 'focus' ? 'text-indigo-400' : 'text-slate-500 group-hover:text-slate-300'}`} />
              <span className="font-medium text-sm">Focus Mode</span>
          </button>

          <button 
            onClick={() => setCurrentView('statistics')}
            className={`w-full flex items-center gap-3 px-4 py-3 rounded-xl transition-all duration-200 group text-left ${
                currentView === 'statistics' 
                ? 'bg-indigo-600/10 text-indigo-400' 
                : 'text-slate-400 hover:text-slate-200 hover:bg-slate-900'
            }`}
          >
              <BarChart2 className={`w-5 h-5 ${currentView === 'statistics' ? 'text-indigo-400' : 'text-slate-500 group-hover:text-slate-300'}`} />
              <span className="font-medium text-sm">Statistics</span>
          </button>

          <button 
            onClick={() => setCurrentView('profile')}
            className={`w-full flex items-center gap-3 px-4 py-3 rounded-xl transition-all duration-200 group text-left ${
                currentView === 'profile' 
                ? 'bg-indigo-600/10 text-indigo-400' 
                : 'text-slate-400 hover:text-slate-200 hover:bg-slate-900'
            }`}
          >
              <User className={`w-5 h-5 ${currentView === 'profile' ? 'text-indigo-400' : 'text-slate-500 group-hover:text-slate-300'}`} />
              <span className="font-medium text-sm">Profile</span>
          </button>
      </div>

      {/* Footer Info */}
      <div className="p-6 border-t border-slate-800/50 text-center">
          <p className="text-[10px] text-slate-600 font-medium uppercase tracking-widest">Scope App v1.2</p>
      </div>
    </aside>
  );
};

export default Sidebar;