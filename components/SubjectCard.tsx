
import React, { useEffect, useState, useRef, useMemo } from 'react';
import { Subject, FocusSession } from '../types';
import DonutProgress from './DonutProgress';
import { ArrowRight, Clock, CheckCircle2, TrendingUp, TrendingDown, Anchor, Minus, AlertCircle, Gauge, Activity, Calendar, AlertTriangle, Zap, Flame, Rocket, Scale, Snail } from 'lucide-react';

interface SubjectCardProps {
  subject: Subject;
  onClick: () => void;
  sessions?: FocusSession[];
  isAnimated?: boolean; // New prop for battery optimization
}

// Hook for counting up numbers smoothly handling updates
const useCountUp = (end: number, duration: number = 1000) => {
  const [count, setCount] = useState(0);
  const countRef = useRef(0);

  useEffect(() => {
    const start = countRef.current;
    const change = end - start;
    
    if (change === 0) return;

    let startTime: number | null = null;
    let animationFrameId: number;

    const animate = (timestamp: number) => {
      if (!startTime) startTime = timestamp;
      const progress = timestamp - startTime;
      const percentage = Math.min(progress / duration, 1);
      
      const ease = 1 - Math.pow(1 - percentage, 4);
      
      const newValue = start + (change * ease);
      setCount(newValue);
      countRef.current = newValue;

      if (progress < duration) {
        animationFrameId = requestAnimationFrame(animate);
      } else {
        setCount(end); 
        countRef.current = end;
      }
    };

    animationFrameId = requestAnimationFrame(animate);

    return () => cancelAnimationFrame(animationFrameId);
  }, [end, duration]);

  return Math.round(count);
};

const SubjectCard: React.FC<SubjectCardProps> = ({ subject, onClick, sessions = [], isAnimated = true }) => {
  // Aggregate stats
  let totalUnits = 0;
  let completedUnits = 0;
  let totalTimeMinutes = 0;
  let nearestDeadline: number | undefined = undefined;
  
  subject.tasks.forEach(t => {
    totalUnits += t.totalUnits;
    completedUnits += t.completedUnits;
    totalTimeMinutes += t.timeSpentMinutes || 0;
    if (t.deadline) {
        if (!nearestDeadline || t.deadline < nearestDeadline) {
            nearestDeadline = t.deadline;
        }
    }
  });

  const overallPercentage = totalUnits > 0 ? (completedUnits / totalUnits) * 100 : 0;
  const animationDuration = 1000;
  const animatedPercentage = useCountUp(overallPercentage, animationDuration);
  const remainingUnits = Math.round(totalUnits - completedUnits);
  
  const themeColor = subject.color || '#3b82f6';
  
  const progressColor = themeColor;

  // Calculate Average Pace (Units / Hour) based on history
  // EXPLICIT FILTER: Ignore Revision Sessions
  const averagePace = useMemo(() => {
    if (sessions.length === 0) return 0;
    const validSessions = sessions.filter(s => !s.isRevisionSession);
    const totalSessUnits = validSessions.reduce((acc, s) => acc + (s.unitsCompleted || 0), 0);
    const totalSessMins = validSessions.reduce((acc, s) => acc + s.durationMinutes, 0);
    if (totalSessMins === 0) return 0;
    return Math.round((totalSessUnits / totalSessMins) * 60 * 10) / 10;
  }, [sessions]);
  
  // --- "Common Sense" Logic (Fixed Standard) ---
  const cardStats = useMemo(() => {
    
    let totalAllowedTime = 0;
    let totalActualTime = 0;
    
    // EXPLICIT FILTER: Ignore Revision Sessions
    sessions.filter(s => !s.isRevisionSession).forEach(s => {
        const units = s.unitsCompleted || 0;
        const duration = Math.max(1, s.durationMinutes);
        const d = s.difficulty || 3;
        
        // Find task to check unit type
        const task = subject.tasks.find(t => t.id === s.taskId);
        const isProblem = task?.unitType === 'Problems';

        let allowed = 0;

        if (isProblem) {
            // Problem Logic
            let minsPerUnit = 4.5;
            if (d <= 2) minsPerUnit = 1.8;
            if (d >= 4) minsPerUnit = 12.0;
            allowed = units * minsPerUnit;
        } else {
            // Standard Logic
            const BASE_MINUTES = 10;
            let multiplier = 1; 
            if (d === 3) multiplier = 1.5;
            if (d >= 4) multiplier = 3.0;
            allowed = units * BASE_MINUTES * multiplier;
        }
        
        totalAllowedTime += allowed;
        totalActualTime += duration;
    });

    // 2. Efficiency Score = Allowed / Actual
    let efficiencyScore = 1.0;
    if (totalActualTime > 0) {
        efficiencyScore = Math.round((totalAllowedTime / totalActualTime) * 100) / 100;
    }

    // 3. Verdict
    let visualType: 'high' | 'solid' | 'low' = 'solid';
    if (efficiencyScore >= 1.2) visualType = 'high';
    else if (efficiencyScore < 0.8) visualType = 'low';

    // 4. Calculate Deadline Health (Risk)
    let deadlineStats = null;
    if (nearestDeadline && remainingUnits > 0) {
        const DAILY_HOURS = 2; // Assumption
        const daysUntil = Math.max(1, (nearestDeadline - Date.now()) / (86400000));
        
        // Necessity: Units per hour needed
        const requiredSpeedHour = remainingUnits / (daysUntil * DAILY_HOURS);
        
        // Effective Velocity (Recent avg adjusted for difficulty)
        const recentSessions = [...sessions].filter(s => !s.isRevisionSession).sort((a,b) => b.timestamp - a.timestamp).slice(0, 5);
        let recentWeightedSpeedSum = 0;
        let recentWeightDivisor = 0;
        
        if (recentSessions.length > 0) {
            recentSessions.forEach(s => {
                const sSpeed = (s.unitsCompleted || 0) / (Math.max(1, s.durationMinutes) / 60);
                let factor = 1.0;
                if (s.difficulty === 3) factor = 1.5;
                if (s.difficulty >= 4) factor = 2.0;
                
                recentWeightedSpeedSum += (sSpeed * factor);
                recentWeightDivisor++;
            });
        } else {
             recentWeightedSpeedSum = 0; 
             recentWeightDivisor = 1;
        }

        const effectiveVelocity = recentWeightDivisor > 0 ? (recentWeightedSpeedSum / recentWeightDivisor) : 0;
        const ratio = requiredSpeedHour > 0 ? effectiveVelocity / requiredSpeedHour : 1;
        
        deadlineStats = {
            daysLeft: Math.round(daysUntil),
            status: ratio >= 1.0 ? 'track' : 'risk'
        };
    }

    return {
        efficiencyScore,
        visualType,
        deadlineStats
    };
  }, [sessions, nearestDeadline, remainingUnits, subject.tasks]);


  const formatTime = (mins: number) => {
    if (mins === 0) return '0m';
    const h = Math.floor(mins / 60);
    const m = mins % 60;
    if (h > 0) return `${h}h ${m}m`;
    return `${m}m`;
  };

  return (
    <div 
      onClick={onClick}
      className="group relative overflow-hidden rounded-[24px] bg-slate-900 transition-all duration-300 hover:shadow-2xl hover:shadow-black/60 hover:scale-[1.02] hover:-translate-y-1 hover:border-white/20 cursor-pointer active:scale-[0.98] border border-white/5"
    >
      <div 
          className="absolute -top-[50%] -right-[50%] w-[100%] h-[100%] rounded-full blur-[80px] opacity-[0.15] transition-all duration-[3s] group-hover:opacity-[0.25] group-hover:scale-125 animate-blob" 
          style={{ 
              backgroundColor: themeColor,
              animationPlayState: isAnimated ? 'running' : 'paused'
          }} 
      />
      <div className="absolute inset-0 pointer-events-none opacity-[0.05] transition-colors duration-500" style={{ backgroundColor: themeColor }} />
      <div className="absolute inset-0 bg-white opacity-0 group-hover:opacity-[0.05] transition-opacity duration-300 pointer-events-none" />

      <div className="relative p-6 flex flex-col h-full z-10">
        <div className="flex justify-between items-start mb-6">
          <div>
             <h3 className="text-[22px] font-normal text-slate-100 leading-tight tracking-tight group-hover:text-white transition-colors">{subject.name}</h3>
             <p className="text-sm font-normal text-slate-400 mt-1">
                {subject.tasks.length} {subject.tasks.length === 1 ? 'task' : 'tasks'}
             </p>
          </div>
          <div className="w-10 h-10 rounded-full flex items-center justify-center text-slate-400 group-hover:bg-white/10 transition-colors">
              <ArrowRight className="w-6 h-6 opacity-0 group-hover:opacity-100 -ml-2 group-hover:translate-x-0 transition-all duration-300 transform -translate-x-2 text-slate-200" />
          </div>
        </div>

        <div className="flex items-center justify-between gap-4 mb-8">
            <div className="flex flex-col justify-center">
                 <div className="flex items-baseline gap-1">
                    <span 
                        key={animatedPercentage}
                        className="text-[44px] font-normal text-slate-100 tracking-tighter leading-none transition-all duration-300 animate-in fade-in zoom-in-50"
                    >
                        {animatedPercentage}
                    </span>
                    <span className="text-xl text-slate-500 font-normal">%</span>
                 </div>
                 
                 {remainingUnits > 0 ? (
                     (() => {
                        const { icon: EffIcon, label, colorClass, bgClass } = (() => {
                            if (cardStats.visualType === 'high') return { icon: Rocket, label: 'High Efficiency', colorClass: 'text-green-300', bgClass: 'bg-green-500/20 border-green-500/30' };
                            if (cardStats.visualType === 'low') return { icon: Snail, label: 'Low Efficiency', colorClass: 'text-red-300', bgClass: 'bg-red-500/20 border-red-500/30' };
                            return { icon: Scale, label: 'Moderate', colorClass: 'text-yellow-300', bgClass: 'bg-yellow-500/10 border-yellow-500/20' };
                        })();

                        return (
                            <div className={`inline-flex items-center gap-2 mt-3 px-3 py-1.5 rounded-lg border w-fit group-hover:bg-opacity-80 transition-colors ${bgClass}`}>
                                <EffIcon className={`w-3.5 h-3.5 ${colorClass}`} />
                                <span className={`text-xs font-medium flex items-center ${colorClass}`}>
                                    {label}
                                    <span className="opacity-75 ml-1">({cardStats.efficiencyScore}x)</span>
                                </span>
                            </div>
                        );
                     })()
                 ) : (
                     <div className="inline-flex items-center gap-2 mt-3 px-3 py-1.5 rounded-lg bg-green-500/10 border border-green-500/20 w-fit">
                         <CheckCircle2 className="w-3.5 h-3.5 text-green-400" />
                         <span className="text-xs font-medium text-green-300">Completed</span>
                     </div>
                 )}
            </div>

            <div className="relative shrink-0">
                 <DonutProgress 
                    percentage={animatedPercentage} 
                    color={progressColor} 
                    size={100}
                    animationDuration={animationDuration} 
                 />
                 <div className="absolute inset-0 flex items-center justify-center pointer-events-none opacity-50 group-hover:opacity-80 transition-opacity">
                     {remainingUnits === 0 ? <CheckCircle2 className="w-6 h-6 text-white" /> : <Activity className="w-6 h-6 text-slate-400" />}
                 </div>
            </div>
        </div>

        <div className="mt-auto grid grid-cols-3 gap-2 pt-4 border-t border-white/5">
             <div className="col-span-1">
                 <p className="text-[10px] uppercase font-bold text-slate-500 tracking-wider mb-0.5">Time</p>
                 <div className="flex items-center gap-1.5 text-slate-300">
                     <Clock className="w-3.5 h-3.5" />
                     <span className="text-xs font-medium truncate">{formatTime(totalTimeMinutes)}</span>
                 </div>
             </div>
             
             <div className="col-span-1">
                 <p className="text-[10px] uppercase font-bold text-slate-500 tracking-wider mb-0.5">Avg Pace</p>
                 <div className="flex items-center gap-1.5 text-slate-300">
                     <Zap className="w-3.5 h-3.5" />
                     <span className="text-xs font-medium truncate">{averagePace} u/hr</span>
                 </div>
             </div>
             
             <div className="col-span-1">
             {nearestDeadline ? (
                 <div>
                     <p className="text-[10px] uppercase font-bold text-slate-500 tracking-wider mb-0.5">Deadline</p>
                     <div className={`flex items-center gap-1.5 ${cardStats.deadlineStats?.status === 'risk' ? 'text-red-300' : 'text-slate-300'}`}>
                         {cardStats.deadlineStats?.status === 'risk' ? <AlertTriangle className="w-3.5 h-3.5" /> : <Calendar className="w-3.5 h-3.5" />}
                         <span className="text-xs font-medium truncate">
                            {cardStats.deadlineStats ? `${cardStats.deadlineStats.daysLeft}d left` : 'None'}
                         </span>
                     </div>
                 </div>
             ) : (
                 <div>
                     <p className="text-[10px] uppercase font-bold text-slate-500 tracking-wider mb-0.5">Left</p>
                     <div className="flex items-center gap-1.5 text-slate-300">
                         <Anchor className="w-3.5 h-3.5" />
                         <span className="text-xs font-medium truncate">{remainingUnits} units</span>
                     </div>
                 </div>
             )}
             </div>
        </div>

      </div>
    </div>
  );
};

export default SubjectCard;
