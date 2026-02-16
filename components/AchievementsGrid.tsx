
import React, { useState } from 'react';
import { Achievement } from '../utils/achievementSystem';
import { Lock } from 'lucide-react';

interface AchievementsGridProps {
    achievements: Achievement[];
}

const AchievementsGrid: React.FC<AchievementsGridProps> = ({ achievements }) => {
    const [selectedId, setSelectedId] = useState<string | null>(null);

    // Sort: Unlocked first, then by tier (platinum > gold > silver > bronze)
    const sortedAchievements = [...achievements].sort((a, b) => {
        if (a.isUnlocked && !b.isUnlocked) return -1;
        if (!a.isUnlocked && b.isUnlocked) return 1;
        
        const tierValue = { platinum: 4, gold: 3, silver: 2, bronze: 1, common: 0 };
        return tierValue[b.tier] - tierValue[a.tier];
    });

    return (
        <div className="space-y-6">
            <h2 className="text-xl font-normal text-white px-1">Achievements</h2>
            <div className="grid grid-cols-2 md:grid-cols-4 gap-4">
                {sortedAchievements.map((achievement) => {
                    const isLocked = !achievement.isUnlocked;
                    
                    // Style logic
                    let bgClass = "bg-slate-900";
                    let borderClass = "border-slate-800";
                    let iconColor = "text-slate-500";
                    let titleColor = "text-slate-400";
                    let glowClass = "";

                    if (!isLocked) {
                        titleColor = "text-slate-200";
                        if (achievement.tier === 'bronze') {
                            borderClass = "border-amber-700/50";
                            bgClass = "bg-gradient-to-br from-amber-900/20 to-slate-900";
                            iconColor = "text-amber-600";
                        } else if (achievement.tier === 'silver') {
                            borderClass = "border-slate-400/50";
                            bgClass = "bg-gradient-to-br from-slate-700/20 to-slate-900";
                            iconColor = "text-slate-300";
                        } else if (achievement.tier === 'gold') {
                            borderClass = "border-yellow-500/50";
                            bgClass = "bg-gradient-to-br from-yellow-900/20 to-slate-900";
                            iconColor = "text-yellow-400";
                            glowClass = "animate-pulse shadow-[0_0_15px_rgba(234,179,8,0.2)]";
                        } else if (achievement.tier === 'platinum') {
                            borderClass = "border-indigo-400/50";
                            bgClass = "bg-gradient-to-br from-indigo-900/20 to-slate-900";
                            iconColor = "text-indigo-300";
                            glowClass = "animate-shimmer shadow-[0_0_20px_rgba(99,102,241,0.3)]";
                        } else {
                            // Common
                            borderClass = "border-slate-700";
                            iconColor = "text-slate-300";
                        }
                    }

                    const Icon = achievement.icon;

                    return (
                        <div 
                            key={achievement.id}
                            onClick={() => setSelectedId(selectedId === achievement.id ? null : achievement.id)}
                            className={`
                                relative p-4 rounded-2xl border ${bgClass} ${borderClass} ${glowClass}
                                flex flex-col items-center justify-center text-center gap-3
                                transition-all duration-300 cursor-pointer overflow-hidden
                                ${isLocked ? 'opacity-60 grayscale hover:opacity-80 hover:grayscale-0' : 'hover:scale-[1.03] hover:shadow-xl'}
                            `}
                        >
                            {/* Gold/Platinum Shimmer Effect Overlay */}
                            {!isLocked && (achievement.tier === 'gold' || achievement.tier === 'platinum') && (
                                <div className="absolute inset-0 bg-gradient-to-r from-transparent via-white/5 to-transparent animate-shimmer pointer-events-none" />
                            )}

                            {/* Icon Circle */}
                            <div className={`
                                w-12 h-12 rounded-full flex items-center justify-center border relative z-10
                                ${isLocked ? 'bg-slate-800 border-slate-700' : 'bg-slate-950/50 border-white/10'}
                            `}>
                                {isLocked ? <Lock className="w-5 h-5 text-slate-600" /> : <Icon className={`w-6 h-6 ${iconColor}`} />}
                            </div>

                            {/* Text Info */}
                            <div className="w-full relative z-10">
                                <h3 className={`text-xs font-bold uppercase tracking-wider mb-1 truncate ${titleColor}`}>
                                    {achievement.title}
                                </h3>
                                
                                {/* Progress Bar for Locked */}
                                {isLocked && achievement.maxProgress > 1 && (
                                    <div className="w-full h-1.5 bg-slate-800 rounded-full mt-2 overflow-hidden">
                                        <div 
                                            className="h-full bg-slate-600 rounded-full transition-all duration-500"
                                            style={{ width: `${Math.min(100, (achievement.progress / achievement.maxProgress) * 100)}%` }}
                                        />
                                    </div>
                                )}
                                
                                {isLocked && achievement.maxProgress > 1 && (
                                    <p className="text-[10px] text-slate-500 mt-1 font-mono">
                                        {achievement.progress}/{achievement.maxProgress}
                                    </p>
                                )}
                            </div>

                            {/* Details Overlay (Mobile/Desktop Click) */}
                            {selectedId === achievement.id && (
                                <div className="absolute inset-0 bg-slate-950/95 backdrop-blur-sm rounded-xl flex flex-col items-center justify-center p-4 z-20 animate-in fade-in zoom-in-95">
                                    <h4 className={`font-bold text-sm mb-1 ${!isLocked ? iconColor : 'text-slate-400'}`}>{achievement.title}</h4>
                                    <p className="text-xs text-slate-400 leading-relaxed">
                                        {isLocked ? '???' : achievement.description}
                                    </p>
                                    {isLocked && (
                                        <p className="text-[10px] text-slate-600 mt-2 italic">
                                            {achievement.description} 
                                        </p>
                                    )}
                                </div>
                            )}
                        </div>
                    );
                })}
            </div>
        </div>
    );
};

export default AchievementsGrid;
