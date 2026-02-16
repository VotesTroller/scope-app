
import React, { useState, useEffect, useMemo } from 'react';
import { Task } from '../types';
import { Clock, Trash2 } from 'lucide-react';

interface TaskItemProps {
  task: Task;
  onUpdate: (updatedTask: Task) => void;
  onDelete: (taskId: string) => void;
  averagePace: number; // Units per Hour from Subject
}

const TaskItem: React.FC<TaskItemProps> = ({ task, onUpdate, onDelete, averagePace }) => {
  const [localProgress, setLocalProgress] = useState(task.completedUnits);
  const [localTotal, setLocalTotal] = useState(task.totalUnits);
  const [isMounted, setIsMounted] = useState(false);
  const [justCompleted, setJustCompleted] = useState(false);

  useEffect(() => {
    setLocalProgress(task.completedUnits);
    setLocalTotal(task.totalUnits);
  }, [task]);

  useEffect(() => {
    const timer = setTimeout(() => setIsMounted(true), 100);
    return () => clearTimeout(timer);
  }, []);

  const percentage = Math.min(100, Math.max(0, (localProgress / task.totalUnits) * 100));
  const isComplete = percentage >= 100;
  
  // Trigger flash effect when completion reaches 100%
  useEffect(() => {
      if (isComplete && !justCompleted) {
          setJustCompleted(true);
          const timer = setTimeout(() => setJustCompleted(false), 500);
          return () => clearTimeout(timer);
      }
  }, [isComplete]);

  const activeColor = useMemo(() => {
      const start = { r: 239, g: 68, b: 68 };
      const mid = { r: 234, g: 179, b: 8 };
      const end = { r: 34, g: 197, b: 94 };
      
      let r, g, b;
      
      if (percentage <= 50) {
          const ratio = percentage / 50;
          r = start.r + (mid.r - start.r) * ratio;
          g = start.g + (mid.g - start.g) * ratio;
          b = start.b + (mid.b - start.b) * ratio;
      } else {
          const ratio = (percentage - 50) / 50;
          r = mid.r + (end.r - mid.r) * ratio;
          g = mid.g + (end.g - mid.g) * ratio;
          b = mid.b + (end.b - mid.b) * ratio;
      }
      
      return `rgb(${Math.round(r)}, ${Math.round(g)}, ${Math.round(b)})`;
  }, [percentage]);

  const calculatePredictedTime = () => {
    // If we have subject average pace (units per hour)
    if (averagePace > 0) {
        const remainingUnits = task.totalUnits - localProgress;
        if (remainingUnits <= 0) return null;
        
        const hoursNeeded = remainingUnits / averagePace;
        const h = Math.floor(hoursNeeded);
        const m = Math.round((hoursNeeded - h) * 60);
        
        if (h > 0) return `${h}h ${m}m`;
        return `${m}m`;
    }
    
    // Fallback to task specific pace if subject pace is 0 (new subject)
    if (localProgress > 0 && task.timeSpentMinutes > 0) {
        const rate = task.timeSpentMinutes / localProgress; // mins per unit
        const remainingUnits = task.totalUnits - localProgress;
        const remainingMins = rate * remainingUnits;
        
        const hours = Math.floor(remainingMins / 60);
        const mins = Math.round(remainingMins % 60);
        
        if (hours > 0) return `${hours}h ${mins}m`;
        return `${mins}m`;
    }

    return null;
  };

  const handleTotalUnitsBlur = () => {
      if (localTotal !== task.totalUnits) {
          onUpdate({ ...task, totalUnits: localTotal });
      }
  }

  const handleDelete = () => {
    if (window.confirm(`Are you sure you want to remove "${task.name}"?`)) {
        onDelete(task.id);
    }
  };

  return (
    <div className={`group relative bg-slate-900 rounded-[16px] p-5 transition-all duration-300 border border-slate-800/50 hover:border-slate-700 hover:shadow-lg ${isComplete ? 'opacity-75 hover:opacity-100' : ''} overflow-hidden`}>
      
      {/* Success Flash Effect */}
      <div 
        className={`absolute inset-0 bg-green-500/20 pointer-events-none transition-opacity duration-500 ${justCompleted ? 'opacity-100' : 'opacity-0'}`} 
      />
      
      {/* Progress Bar Background (Behind Content) */}
      <div className="absolute bottom-0 left-0 h-1 bg-slate-800 w-full z-0">
         <div 
            className="h-full transition-all duration-500 ease-out"
            style={{ 
                width: `${isMounted ? percentage : 0}%`, 
                backgroundColor: activeColor
            }}
         />
      </div>
        
      {/* Header Row */}
      <div className="flex items-start gap-4 mb-4 relative z-10">
          <div className="flex-1">
             <div className="flex justify-between items-start">
                 <h4 className={`text-base font-normal text-slate-200 transition-all ${isComplete ? 'line-through text-slate-500' : ''}`}>
                    {task.name}
                 </h4>
                 <button 
                    onClick={handleDelete}
                    className="text-slate-600 hover:text-red-400 p-2 -mr-2 -mt-2 opacity-0 group-hover:opacity-100 transition-opacity rounded-full hover:bg-white/5"
                    title="Delete task"
                 >
                    <Trash2 className="w-4 h-4" />
                 </button>
             </div>
             <div className="flex items-center gap-1 mt-1">
                 <strong className="text-slate-200 font-medium">{localProgress}</strong>
                 <span className="text-sm text-slate-400">/</span>
                 {/* Editable Total Units */}
                 <input 
                    type="number"
                    value={localTotal}
                    onChange={(e) => setLocalTotal(Number(e.target.value))}
                    onBlur={handleTotalUnitsBlur}
                    className="bg-transparent text-sm text-slate-400 font-medium w-16 outline-none border-b border-transparent hover:border-slate-600 focus:border-indigo-500 focus:text-indigo-400 transition-colors"
                 />
                 <span className="text-sm text-slate-400">{task.unitType.toLowerCase()}</span>
             </div>
          </div>
      </div>

      {/* Footer / Inputs */}
      <div className="flex flex-wrap items-center gap-4 relative z-10">
           {/* M3 Filled Text Field for Time (Read Only now) */}
           <div className="relative flex items-center bg-slate-800/30 rounded-t-lg border-b border-slate-700 h-12 px-3 min-w-[140px]">
                <Clock className="w-4 h-4 text-slate-500 mr-3" />
                <div className="flex flex-col justify-center h-full pt-1">
                    <label className="text-[10px] text-slate-500 absolute top-2 left-10 pointer-events-none">
                        Time Spent (min)
                    </label>
                    <div className="w-full bg-transparent text-sm font-medium text-slate-300 mt-2">
                        {task.timeSpentMinutes}
                    </div>
                </div>
           </div>

           {/* Prediction Chip */}
           {calculatePredictedTime() && !isComplete && (
               <div className="flex items-center gap-2 px-3 py-1.5 bg-indigo-500/10 rounded-lg border border-indigo-500/20 text-indigo-200 animate-in fade-in zoom-in duration-300 ml-auto">
                    <span className="text-xs font-medium text-indigo-300">
                        Est: {calculatePredictedTime()}
                    </span>
               </div>
           )}
      </div>
    </div>
  );
};

export default TaskItem;
