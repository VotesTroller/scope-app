
import React, { useState, useEffect, useRef, useMemo } from 'react';
import { Subject, Task, FocusSession } from '../types';
import { Play, Pause, RotateCcw, CheckCircle2, ChevronDown, X, Menu, Folder, Settings2, FolderOpen, Zap, ZapOff, Square, Star, AlertTriangle, TrendingUp, Flame, Rocket, Scale, Snail, MoreVertical, Bell, Repeat, CheckSquare, ArrowUp } from 'lucide-react';
import { LocalNotifications } from '@capacitor/local-notifications';

interface FocusModeProps {
  subjects: Subject[];
  sessions: FocusSession[]; // Needed for Revision Checklist
  onSessionComplete: (subjectId: string, taskId: string, minutes: number, unitsCompleted: number, difficulty: number) => void;
  onRevisionComplete: (durationMinutes: number, revisedSessionIds: string[]) => void;
  onStatusChange?: (isActive: boolean) => void;
  isNavHidden?: boolean;
}

const PRESET_TIMES = [25, 30, 45, 60];
const NOTIFICATION_ID = 1001; // Constant ID for the sticky "In Progress" notification
const COMPLETION_ID = 1002;   // Constant ID for the "Time's Up" notification

const FocusMode: React.FC<FocusModeProps> = ({ subjects, sessions, onSessionComplete, onRevisionComplete, onStatusChange, isNavHidden }) => {
  // Mode State
  const [mode, setMode] = useState<'focus' | 'revision'>('focus');

  // State
  const [selectedSubjectId, setSelectedSubjectId] = useState<string>('');
  const [selectedTaskId, setSelectedTaskId] = useState<string>('');
  const [targetMinutes, setTargetMinutes] = useState(30);
  const [timeLeft, setTimeLeft] = useState(30 * 60);
  const [isActive, setIsActive] = useState(false);
  const [isPaused, setIsPaused] = useState(false);
  const [sessionCount, setSessionCount] = useState(0); // Mock session count for the badge

  // Timer Ref for Drift Correction
  const endTimeRef = useRef<number | null>(null);

  // UI State
  const [showSubjectPicker, setShowSubjectPicker] = useState(false);
  const [showTimePicker, setShowTimePicker] = useState(false);
  const [showSummary, setShowSummary] = useState(false);
  const [isAlarmRinging, setIsAlarmRinging] = useState(false);
  
  // Session Summary State
  const [completedUnits, setCompletedUnits] = useState(0);
  const [difficultyRating, setDifficultyRating] = useState(3); // 1-5
  const [sessionDuration, setSessionDuration] = useState(0);

  // Revision Checklist State
  const [revisedSessionIds, setRevisedSessionIds] = useState<string[]>([]);

  // Settings State
  const [keepScreenOn, setKeepScreenOn] = useState(true);
  const wakeLockRef = useRef<WakeLockSentinel | null>(null);

  // Audio Refs
  const audioContextRef = useRef<AudioContext | null>(null);
  const alarmIntervalRef = useRef<number | null>(null);

  // Cleanup Notification on Unmount
  useEffect(() => {
    return () => {
        // Cleanup audio on unmount
        if (alarmIntervalRef.current) clearInterval(alarmIntervalRef.current);
        if (audioContextRef.current) audioContextRef.current.close();
        // Clear notifications
        LocalNotifications.cancel({ notifications: [{ id: NOTIFICATION_ID }, { id: COMPLETION_ID }] }).catch(() => {});
    };
  }, []);

  // Sync active status with parent (for App.tsx back button handling)
  useEffect(() => {
     if (onStatusChange) {
         onStatusChange(isActive && !isPaused);
     }
  }, [isActive, isPaused, onStatusChange]);

  // Initialize Default Subject (Pick first one with incomplete tasks)
  useEffect(() => {
    if (mode === 'focus' && subjects.length > 0 && !selectedSubjectId) {
      // Find first subject that has at least one incomplete task
      const validSubject = subjects.find(s => s.tasks.some(t => t.completedUnits < t.totalUnits));
      
      if (validSubject) {
          setSelectedSubjectId(validSubject.id);
          const validTask = validSubject.tasks.find(t => t.completedUnits < t.totalUnits);
          if (validTask) {
              setSelectedTaskId(validTask.id);
          }
      }
    }
  }, [subjects, mode]);

  const selectedSubject = subjects.find(s => s.id === selectedSubjectId);
  const selectedTask = selectedSubject?.tasks.find(t => t.id === selectedTaskId);
  
  const themeColor = mode === 'focus' ? (selectedSubject?.color || '#cbd5e1') : '#f59e0b'; // Amber for Revision

  // --- STICKY NOTIFICATION LOGIC (FINISH TIME STRATEGY) ---
  const scheduleFocusNotification = async (finishTimeMs: number) => {
      const endDate = new Date(finishTimeMs);
      // Format: 4:30 PM
      const timeStr = endDate.toLocaleTimeString([], { hour: 'numeric', minute: '2-digit' });
      const title = mode === 'focus' ? (selectedSubject?.name || 'Focus Session') : 'Revision Session';

      try {
          await LocalNotifications.schedule({
              notifications: [{
                  id: NOTIFICATION_ID, 
                  channelId: 'scope_focus_channel', // Matches App.tsx (New ID)
                  title: `In Progress: ${title}`,
                  body: `Focusing until ${timeStr}`,
                  ongoing: true,        // Sticky (Android)
                  autoCancel: false,    // Don't dismiss on click
                  smallIcon: "notification_icon", // Custom Asset
                  sound: undefined,
                  schedule: { at: new Date(Date.now()) }, // Immediate
                  actionTypeId: "",
                  extra: null
              }]
          });
      } catch (e) {
          console.debug("Notification schedule failed (expected on web)", e);
      }
  };

  // --- PRE-SCHEDULED ALARM LOGIC ---
  const scheduleCompletionAlarm = async (targetTime: number) => {
      try {
          await LocalNotifications.schedule({
              notifications: [{
                  id: COMPLETION_ID,
                  channelId: 'scope_focus_channel',
                  title: 'Session Complete',
                  body: `${mode === 'focus' ? (selectedSubject?.name || 'Focus') : 'Revision'} session finished!`,
                  smallIcon: "notification_icon",
                  schedule: { at: new Date(targetTime) },
                  sound: 'beep.wav' // Native sound trigger
              }]
          });
      } catch (e) { console.error(e); }
  };

  const cancelStickyNotification = async () => {
      try {
          await LocalNotifications.cancel({ notifications: [{ id: NOTIFICATION_ID }] });
      } catch (e) {}
  };

  const cancelCompletionAlarm = async () => {
      try {
          await LocalNotifications.cancel({ notifications: [{ id: COMPLETION_ID }] });
      } catch (e) {}
  };

  // Timer Logic with Drift Correction
  useEffect(() => {
    let interval: number | null = null;

    if (isActive && !isPaused) {
      // Create interval - 1 second for UI updates only
      interval = window.setInterval(() => {
        if (!endTimeRef.current) return;

        const now = Date.now();
        const delta = endTimeRef.current - now;
        const remainingSeconds = Math.ceil(delta / 1000);

        if (remainingSeconds <= 0) {
           setTimeLeft(0);
           handleTimerFinish();
           if(interval) clearInterval(interval);
        } else {
           setTimeLeft(remainingSeconds);
        }
      }, 1000); 
    }

    return () => {
      if (interval) clearInterval(interval);
    };
  }, [isActive, isPaused]);

  // Wake Lock Logic
  useEffect(() => {
    const requestWakeLock = async () => {
      if ('wakeLock' in navigator && isActive && !isPaused && keepScreenOn) {
        try {
          // Release existing lock if any before requesting a new one
          if (wakeLockRef.current) {
             await wakeLockRef.current.release();
             wakeLockRef.current = null;
          }
          const sentinel = await navigator.wakeLock.request('screen');
          wakeLockRef.current = sentinel;
          console.log('Wake Lock active');
        } catch (err: any) {
          // If the error is not "NotAllowedError", log it. NotAllowedError is common if the tab is hidden or policy restricts it.
          if (err.name !== 'NotAllowedError') {
              console.warn("Wake Lock request failed:", err.message);
          }
        }
      }
    };

    const releaseWakeLock = async () => {
      if (wakeLockRef.current) {
        try {
            await wakeLockRef.current.release();
            wakeLockRef.current = null;
            console.log('Wake Lock released');
        } catch(e) {
            // Ignore release errors
        }
      }
    };

    if (isActive && !isPaused) {
      requestWakeLock();
    } else {
      releaseWakeLock();
    }

    // Re-acquire on visibility change (e.g. tab switching)
    const handleVisibilityChange = () => {
        if (document.visibilityState === 'visible' && isActive && !isPaused && keepScreenOn) {
            requestWakeLock();
        }
    };

    document.addEventListener('visibilitychange', handleVisibilityChange);

    return () => {
      document.removeEventListener('visibilitychange', handleVisibilityChange);
      releaseWakeLock();
    };
  }, [isActive, isPaused, keepScreenOn]);

  const triggerNotification = async () => {
      const title = "Session Complete";
      const body = `${mode === 'focus' ? (selectedSubject?.name || 'Focus') : 'Revision'} session finished!`;
      
      // Native Capacitor Notification
      try {
          // Cancel sticky first to avoid overlap
          await cancelStickyNotification();

          // NOTE: We rely on scheduleCompletionAlarm for the main alert.
          // This function is kept primarily for Web Notification API fallback or immediate triggers if needed.
          
      } catch (e) {
          // Native trigger failed (likely Web or permissions issue). 
          // Attempt standard Web Notification API fallback.
          if ('Notification' in window) {
              if (Notification.permission === 'granted') {
                  new Notification(title, {
                      body: body,
                      icon: '/icon.png', 
                  });
              } else if (Notification.permission !== 'denied') {
                  Notification.requestPermission().then(permission => {
                      if (permission === 'granted') {
                          new Notification(title, {
                              body: body,
                              icon: '/icon.png', 
                          });
                      }
                  });
              }
          }
      }
  };

  // --- AUDIO SYNTHESIZER ---
  const playAlarmTone = (ctx: AudioContext) => {
      const t = ctx.currentTime;
      const osc = ctx.createOscillator();
      const gain = ctx.createGain();
      
      const soundType = localStorage.getItem('scope_timer_sound') || 'Bell';

      osc.connect(gain);
      gain.connect(ctx.destination);

      if (soundType === 'Bell') {
          // Altair-ish Bell Sound: Sine wave with simple envelope
          osc.type = 'sine';
          osc.frequency.setValueAtTime(880, t); // A5
          osc.frequency.exponentialRampToValueAtTime(880, t + 0.1); 

          // Envelope: Fast attack, slow decay
          gain.gain.setValueAtTime(0, t);
          gain.gain.linearRampToValueAtTime(0.3, t + 0.05);
          gain.gain.exponentialRampToValueAtTime(0.001, t + 2.0);

          osc.start(t);
          osc.stop(t + 2.5);
      } else if (soundType === 'Chime') {
          osc.type = 'sine';
          osc.frequency.setValueAtTime(1200, t);
          osc.frequency.linearRampToValueAtTime(600, t + 0.5);
          
          gain.gain.setValueAtTime(0, t);
          gain.gain.linearRampToValueAtTime(0.2, t + 0.1);
          gain.gain.exponentialRampToValueAtTime(0.001, t + 1.5);
          
          osc.start(t);
          osc.stop(t + 1.5);
      } else if (soundType === 'Digital') {
          osc.type = 'square';
          osc.frequency.setValueAtTime(800, t);
          osc.frequency.setValueAtTime(1000, t + 0.1);
          osc.frequency.setValueAtTime(800, t + 0.2);

          gain.gain.setValueAtTime(0.1, t);
          gain.gain.setValueAtTime(0.1, t + 0.3);
          gain.gain.setValueAtTime(0, t + 0.35);

          osc.start(t);
          osc.stop(t + 0.4);
      } else if (soundType === 'Alarm') {
          osc.type = 'sawtooth';
          osc.frequency.setValueAtTime(440, t);
          osc.frequency.linearRampToValueAtTime(880, t + 0.5);

          gain.gain.setValueAtTime(0.1, t);
          gain.gain.linearRampToValueAtTime(0.01, t + 0.5);

          osc.start(t);
          osc.stop(t + 0.5);
      } else {
          // Default Bell
          osc.type = 'sine';
          osc.frequency.setValueAtTime(880, t); 
          osc.frequency.exponentialRampToValueAtTime(880, t + 0.1); 
          gain.gain.setValueAtTime(0, t);
          gain.gain.linearRampToValueAtTime(0.3, t + 0.05);
          gain.gain.exponentialRampToValueAtTime(0.001, t + 2.0);
          osc.start(t);
          osc.stop(t + 2.5);
      }
  };

  const startAlarmLoop = () => {
      // 1. Init AudioContext if needed
      if (!audioContextRef.current) {
          audioContextRef.current = new (window.AudioContext || (window as any).webkitAudioContext)();
      }
      
      const ctx = audioContextRef.current;
      
      // 2. Play immediately
      if(ctx.state === 'suspended') ctx.resume();
      playAlarmTone(ctx);

      // 3. Loop every 2.5s
      if (alarmIntervalRef.current) clearInterval(alarmIntervalRef.current);
      alarmIntervalRef.current = window.setInterval(() => {
          playAlarmTone(ctx);
      }, 2500);
  };

  const stopAlarmLoop = () => {
      if (alarmIntervalRef.current) {
          clearInterval(alarmIntervalRef.current);
          alarmIntervalRef.current = null;
      }
  };

  const handleTimerFinish = () => {
    setIsActive(false);
    endTimeRef.current = null; // Clear timestamp
    setSessionCount(prev => prev + 1);
    
    // Clear sticky
    cancelStickyNotification();
    // Try to clear completion alarm if we are in foreground (to avoid double banners if it hasn't fired yet)
    // If it fired already (background), this does nothing harmful.
    cancelCompletionAlarm();

    // Play sound (looping)
    startAlarmLoop();

    // Trigger Fallback Web Notification (if non-native env)
    triggerNotification();

    // Trigger Alarm UI
    setIsAlarmRinging(true);

    // Calculate elapsed time (target - remaining)
    setSessionDuration(targetMinutes); 
    // Note: We do NOT show summary yet. We wait for user to stop the alarm.
  };

  const handleStopAlarm = () => {
      stopAlarmLoop();
      setIsAlarmRinging(false);
      setShowSummary(true);
  };
  
  const handleFinishEarly = () => {
      setIsActive(false);
      endTimeRef.current = null;
      cancelStickyNotification(); 
      cancelCompletionAlarm(); // Cancel future alarm
      
      // Calculate elapsed minutes
      const elapsedSeconds = (targetMinutes * 60) - timeLeft;
      const elapsedMinutes = Math.max(1, Math.round(elapsedSeconds / 60));
      setSessionDuration(elapsedMinutes);
      setShowSummary(true);
  };

  const submitSession = () => {
      if (mode === 'focus') {
          if (selectedSubjectId && selectedTaskId) {
              onSessionComplete(selectedSubjectId, selectedTaskId, sessionDuration, completedUnits, difficultyRating);
          }
      } else {
          // Revision Mode
          onRevisionComplete(sessionDuration, revisedSessionIds);
      }
      
      setShowSummary(false);
      setTimeLeft(targetMinutes * 60); // Reset timer
      setCompletedUnits(0);
      setDifficultyRating(3);
      setRevisedSessionIds([]); // Clear checkboxes
  };

  const toggleTimer = () => {
    if (mode === 'focus' && !selectedSubjectId) {
       setShowSubjectPicker(true);
       return;
    }
    
    // Warm up audio context on user interaction
    if (!audioContextRef.current) {
        audioContextRef.current = new (window.AudioContext || (window as any).webkitAudioContext)();
    }
    if (audioContextRef.current.state === 'suspended') {
        audioContextRef.current.resume();
    }
    
    if (!isActive) {
      // STARTING
      const now = Date.now();
      const end = now + (timeLeft * 1000);
      endTimeRef.current = end;
      
      setIsActive(true);
      setIsPaused(false);
      
      // Schedule notifications
      scheduleFocusNotification(end);
      scheduleCompletionAlarm(end);
    } else {
      if (isPaused) {
          // RESUME
          const now = Date.now();
          const end = now + (timeLeft * 1000);
          endTimeRef.current = end;
          
          setIsPaused(false);
          
          // Reschedule notifications
          scheduleFocusNotification(end);
          scheduleCompletionAlarm(end);
      } else {
          // PAUSE
          setIsPaused(true);
          endTimeRef.current = null; // Clear end time so effect doesn't continue processing
          
          // Cancel notifications on pause
          cancelStickyNotification();
          cancelCompletionAlarm();
      }
    }
  };

  const adjustActiveSessionTime = (deltaMinutes: number) => {
      if (!isActive) return;
      
      const newTimeLeft = Math.max(60, timeLeft + (deltaMinutes * 60)); // Minimum 1 minute remaining
      setTimeLeft(newTimeLeft);
      
      // Update target minutes so the progress bar scales correctly
      setTargetMinutes(prev => Math.max(1, prev + deltaMinutes));

      if (!isPaused && endTimeRef.current) {
          const newEndTime = endTimeRef.current + (deltaMinutes * 60 * 1000);
          endTimeRef.current = newEndTime;
          
          // Reschedule
          scheduleFocusNotification(newEndTime);
          scheduleCompletionAlarm(newEndTime);
      }
      
      setShowTimePicker(false);
  };

  const handleTimeChange = (mins: number) => {
    setTargetMinutes(mins);
    setTimeLeft(mins * 60);
    setIsActive(false);
    setIsPaused(false);
    endTimeRef.current = null;
    cancelStickyNotification();
    cancelCompletionAlarm();
    setShowTimePicker(false);
  };

  const formatTime = (seconds: number) => {
    const mins = Math.floor(seconds / 60);
    const secs = seconds % 60;
    return `${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}`;
  };

  const getBackgroundTint = (hex: string, opacity: number) => {
      const result = /^#?([a-f\d]{2})([a-f\d]{2})([a-f\d]{2})$/i.exec(hex);
      if(!result) return `rgba(255,255,255,${opacity})`;
      const r = parseInt(result[1], 16);
      const g = parseInt(result[2], 16);
      const b = parseInt(result[3], 16);
      return `rgba(${r},${g},${b},${opacity})`;
  }

  // --- Today's Sessions (for Revision Checklist) ---
  const todaySessions = useMemo(() => {
      const today = new Date();
      today.setHours(0,0,0,0);
      return sessions.filter(s => s.timestamp >= today.getTime() && !s.isRevisionSession);
  }, [sessions]);

  // --- Efficiency Logic (Only for Focus Mode) ---
  const efficiencyVerdict = useMemo(() => {
      if (mode !== 'focus' || sessionDuration <= 0 || completedUnits <= 0) return null;

      let allowedTime = 0;
      const isProblemTask = selectedTask?.unitType === 'Problems';

      if (isProblemTask) {
          let minutesPerUnit = 4.5; // Default Moderate
          if (difficultyRating <= 2) minutesPerUnit = 1.8; // Easy
          if (difficultyRating >= 4) minutesPerUnit = 12.0; // Hard

          allowedTime = completedUnits * minutesPerUnit;
      } else {
          const BASE_MINUTES_PER_UNIT = 10;
          let multiplier = 1; // Easy
          if (difficultyRating === 3) multiplier = 1.5; // Medium
          if (difficultyRating >= 4) multiplier = 3.0;  // Hard
          
          allowedTime = completedUnits * BASE_MINUTES_PER_UNIT * multiplier;
      }

      const score = allowedTime / sessionDuration;

      let result = { rating: 'Moderate', color: 'text-yellow-400', bg: 'bg-yellow-500/10', border: 'border-yellow-500/20', icon: Scale, message: 'Solid pace. You matched the standard.' };
      
      if (score >= 1.2) {
          result = { rating: 'High Efficiency', color: 'text-green-400', bg: 'bg-green-500/10', border: 'border-green-500/20', icon: Rocket, message: 'Excellent! Faster than expected.' };
      } else if (score < 0.8) {
          result = { rating: 'Low Efficiency', color: 'text-red-400', bg: 'bg-red-500/10', border: 'border-red-500/20', icon: Snail, message: 'A bit slow. Try breaking it down.' };
      }

      return result;
  }, [sessionDuration, completedUnits, difficultyRating, selectedTask, mode]);

  // --- Deadline Health Logic (Only for Focus Mode) ---
  const deadlineHealth = React.useMemo(() => {
      if (mode !== 'focus' || !selectedTask || !selectedTask.deadline || completedUnits === 0) return null;

      const DAILY_HOURS = 2; // Assumption per prompt
      
      const now = Date.now();
      const deadline = selectedTask.deadline;
      const daysUntilDeadline = Math.max(1, (deadline - now) / (1000 * 60 * 60 * 24));
      
      const remainingUnits = selectedTask.totalUnits - selectedTask.completedUnits; // Before this session
      
      const requiredSpeed = remainingUnits / (daysUntilDeadline * DAILY_HOURS);
      
      let factor = 1.0;
      if (difficultyRating === 3) factor = 1.5;
      if (difficultyRating >= 4) factor = 2.0;

      const actualSpeedPerHour = completedUnits / (Math.max(1, sessionDuration) / 60);
      const effectiveVelocity = actualSpeedPerHour * factor;

      const projectedDays = remainingUnits / (effectiveVelocity * DAILY_HOURS);
      const daysDifference = daysUntilDeadline - projectedDays;
      
      return {
          impactDays: Math.round(daysDifference * 10) / 10,
          status: daysDifference >= 0 ? (factor >= 2 ? 'excellent' : 'good') : 'risk'
      };

  }, [selectedTask, completedUnits, sessionDuration, difficultyRating, mode]);

  const progressPct = ((targetMinutes * 60) - timeLeft) / (targetMinutes * 60) * 100;

  // Swipe Gesture State
  const [swipeOffset, setSwipeOffset] = useState(0);
  const [showPlusFiveBubble, setShowPlusFiveBubble] = useState(false);
  const touchStartY = useRef<number | null>(null);

  const handleTouchStart = (e: React.TouchEvent) => {
      if (!isActive) return;
      touchStartY.current = e.touches[0].clientY;
      if (onStatusChange) {
          onStatusChange(true); // Hide nav bar again if user interacts with focus area
      }
  };

  const handleTouchMove = (e: React.TouchEvent) => {
      if (!isActive || touchStartY.current === null) return;
      const currentY = e.touches[0].clientY;
      const diff = touchStartY.current - currentY; // Positive = Swiping Up
      
      // Only track upward swipes
      if (diff > 0) {
          setSwipeOffset(diff);
      }
  };

  const handleTouchEnd = () => {
      if (!isActive) return;
      
      // Threshold for trigger (e.g., 100px)
      if (swipeOffset > 100) {
          adjustActiveSessionTime(5);
          setShowPlusFiveBubble(true);
          setTimeout(() => setShowPlusFiveBubble(false), 1500);
      }
      
      // Reset
      setSwipeOffset(0);
      touchStartY.current = null;
  };

  return (
    <div 
      className="fixed inset-0 bg-black flex flex-col items-center justify-between text-white z-50"
      onClick={(e) => {
        // Only trigger if clicking directly on the background or non-interactive elements
        // and if the nav is currently not hidden during an active session
        if (isActive && !isNavHidden && onStatusChange) {
            onStatusChange(true);
        }
      }}
    >
      
      {/* Subtle Top Progress Bar */}
      <div className="fixed top-0 left-0 h-1 bg-slate-900 w-full z-10">
           <div 
             className="h-full bg-white/90 transition-all duration-1000 ease-linear shadow-[0_0_15px_rgba(255,255,255,0.3)]" 
             style={{ width: `${progressPct}%`, opacity: isActive ? 1 : 0 }} 
           />
      </div>

      {/* Top Bar - Mode Switch & Status */}
      <div 
        className="w-full flex items-center px-6 pt-6 h-20 relative"
        onClick={(e) => e.stopPropagation()}
      >
        {/* Left: Mode Label (Only when active) */}
        {isActive && (
            <div className="absolute left-6 text-sm font-bold text-slate-500 tracking-widest uppercase animate-in fade-in duration-700">
                {mode === 'focus' ? 'Focus Mode' : 'Revision Mode'}
            </div>
        )}

        {/* Center: Toggle (Only when INACTIVE) */}
        {!isActive && (
            <div className="absolute left-1/2 -translate-x-1/2 flex bg-slate-900 rounded-full p-1 border border-white/10 z-20">
                <button 
                    onClick={() => setMode('focus')}
                    disabled={isActive}
                    className={`px-4 py-1.5 rounded-full text-[10px] font-bold uppercase tracking-wider transition-all ${mode === 'focus' ? 'bg-slate-700 text-white shadow-sm' : 'text-slate-500 hover:text-slate-300'} disabled:opacity-50`}
                >
                    Focus
                </button>
                <button 
                    onClick={() => setMode('revision')}
                    disabled={isActive}
                    className={`px-4 py-1.5 rounded-full text-[10px] font-bold uppercase tracking-wider transition-all ${mode === 'revision' ? 'bg-amber-700/50 text-amber-200 shadow-sm border border-amber-500/20' : 'text-slate-500 hover:text-slate-300'} disabled:opacity-50`}
                >
                    Revision
                </button>
            </div>
        )}
        
        {/* Right: Wake Lock (Only when active) */}
        {keepScreenOn && isActive && (
            <div className="absolute right-6 flex items-center gap-2 px-3 py-1 bg-slate-900/50 rounded-full border border-white/5 animate-pulse" title="Screen Wake Lock Active">
                <Zap className="w-3 h-3 text-slate-400" />
                <span className="text-[10px] font-bold text-slate-500 uppercase tracking-wider">Screen On</span>
            </div>
        )}
      </div>

      {/* Main Timer Display */}
      <div className="flex-1 flex flex-col items-center justify-center w-full relative">
        {/* Decorative Ring */}
        <div className="absolute w-[80vw] h-[80vw] md:w-[500px] md:h-[500px] rounded-full border border-white/5 pointer-events-none opacity-0 scale-90 transition-all duration-1000"
             style={{ opacity: isActive ? 0.1 : 0, transform: isActive ? 'scale(1)' : 'scale(0.9)' }}
        />
        
        <div 
            onClick={(e) => {
                e.stopPropagation();
                toggleTimer();
            }}
            onTouchStart={handleTouchStart}
            onTouchMove={handleTouchMove}
            onTouchEnd={handleTouchEnd}
            className={`text-[20vw] md:text-[180px] font-thin tabular-nums leading-none tracking-tighter transition-all duration-700 select-none cursor-pointer ${isActive && !isPaused ? 'animate-breathe' : ''}`}
            style={{ 
                color: isActive ? '#ffffff' : themeColor,
                textShadow: isActive ? `0 0 60px ${themeColor}30` : 'none',
                fontFamily: 'Roboto, sans-serif',
                transform: `translateY(-${Math.min(swipeOffset, 150)}px)`
            }}
        >
          {formatTime(timeLeft)}
        </div>

        {/* Swipe Feedback Indicator */}
        <div 
            className="absolute top-1/2 left-1/2 -translate-x-1/2 mt-24 pointer-events-none transition-opacity duration-300"
            style={{ opacity: Math.min(swipeOffset / 100, 1) }}
        >
            <div className="flex flex-col items-center gap-1 text-indigo-400 font-bold">
                <div className="w-1 h-8 bg-gradient-to-t from-indigo-500 to-transparent rounded-full" />
                <span>+5m</span>
            </div>
        </div>

        {/* Bubble Animation for +5m */}
        {showPlusFiveBubble && (
            <div className="absolute top-1/2 left-1/2 -translate-x-1/2 -translate-y-1/2 pointer-events-none z-50 animate-in fade-in zoom-in duration-500">
                <div className="bg-indigo-600 text-white text-xl font-bold px-6 py-3 rounded-full shadow-lg shadow-indigo-500/50 flex items-center gap-2 animate-bounce">
                    <ArrowUp className="w-5 h-5" /> +5m
                </div>
            </div>
        )}
        
        {/* Status Text & Finish Early */}
        <div className="mt-12 flex flex-col items-center gap-6 h-24">
            {isActive ? (
                <div className="flex flex-col items-center gap-6 animate-in fade-in slide-in-from-bottom-4 duration-500">
                    <div className="text-xs font-bold uppercase tracking-[0.3em] text-slate-500">
                        {isPaused ? 'Session Paused' : mode === 'focus' ? 'Focusing' : 'Revising'}
                    </div>
                    {isPaused && (
                         <button 
                            onClick={(e) => { e.stopPropagation(); handleFinishEarly(); }}
                            className="flex items-center gap-2 px-6 py-3 bg-red-950/20 border border-red-900/30 rounded-full text-xs font-bold uppercase tracking-wider text-red-400 hover:bg-red-900/40 hover:border-red-800/50 transition-all active:scale-95"
                        >
                            <Square className="w-3 h-3 fill-current" />
                            Finish Session
                        </button>
                    )}
                </div>
            ) : (
                <div onClick={toggleTimer} className="group cursor-pointer flex flex-col items-center gap-2">
                    {/* Material 3 Large FAB Style Start Button */}
                    <div className="w-20 h-20 rounded-[24px] bg-slate-800 flex items-center justify-center text-white shadow-lg shadow-black/40 group-hover:bg-slate-700 group-hover:scale-105 transition-all duration-300 relative overflow-hidden">
                        <div className="absolute inset-0 bg-white/5 opacity-0 group-hover:opacity-100 transition-opacity" />
                        <Play className="w-8 h-8 ml-1 fill-white" />
                    </div>
                    <div className="text-xs font-medium uppercase tracking-[0.2em] text-slate-500 group-hover:text-slate-300 transition-colors mt-3">
                        Start {mode === 'focus' ? 'Focus' : 'Revision'}
                    </div>
                </div>
            )}
        </div>
        
        {/* Current Task Pill (Only Focus Mode) */}
        {mode === 'focus' && selectedTask && isActive && (
            <div className="mt-8 px-5 py-2.5 bg-slate-900/80 rounded-full border border-white/5 backdrop-blur-sm max-w-[80%] animate-in fade-in slide-in-from-bottom-2">
                 <p className="text-slate-300 text-sm font-medium truncate text-center flex items-center gap-2">
                    <span className="w-1.5 h-1.5 rounded-full bg-green-500 animate-pulse" />
                    {selectedSubject?.name} : {selectedTask.name}
                </p>
            </div>
        )}
      </div>

      {/* Bottom Controls Bar */}
      <div 
        className={`w-full px-6 py-8 flex justify-between items-center transition-all duration-500 ${isNavHidden ? 'pb-8 lg:pb-12' : 'pb-24 lg:pb-12'}`}
        onClick={(e) => e.stopPropagation()}
      >
          
          {/* Left: Time Settings */}
          <button 
            onClick={() => setShowTimePicker(true)}
            className="w-12 h-12 rounded-full flex items-center justify-center bg-slate-900 text-slate-400 hover:bg-slate-800 hover:text-white border border-slate-800 transition-all active:scale-95"
          >
            <Settings2 className="w-5 h-5" />
          </button>

          {/* Right: Subject Pill & Session Count */}
          <div className="flex items-center gap-3">
             {/* Subject Chip - Only in Focus Mode */}
             {mode === 'focus' && !isActive && (
                 <button 
                    onClick={() => setShowSubjectPicker(true)}
                    className="flex items-center gap-2 pl-3 pr-4 py-2.5 rounded-xl transition-all active:scale-95 hover:brightness-125 border border-white/5"
                    style={{ 
                        backgroundColor: getBackgroundTint(themeColor, 0.15),
                    }}
                 >
                    <div className="w-2 h-8 rounded-full opacity-60" style={{ backgroundColor: themeColor }} />
                    <div className="flex flex-col items-start mr-2">
                        <span className="text-[10px] uppercase font-bold text-slate-400 tracking-wider leading-none mb-0.5">Subject</span>
                        <span className="text-sm font-medium text-slate-100 leading-none truncate max-w-[120px]">
                            {selectedSubject ? selectedSubject.name : 'Select'}
                        </span>
                    </div>
                    <ChevronDown className="w-4 h-4 text-slate-400" />
                 </button>
             )}
             
             {mode === 'revision' && (
                 <div className="flex items-center gap-2 px-4 py-2.5 rounded-xl bg-amber-900/20 border border-amber-500/20">
                     <Repeat className="w-4 h-4 text-amber-500" />
                     <span className="text-sm font-medium text-amber-200">Revision Mode</span>
                 </div>
             )}

             {/* Session Count Badge */}
             {!isActive && (
                 <div className="flex flex-col items-center justify-center w-12 h-12 rounded-xl bg-slate-900 text-slate-400 border border-slate-800 shadow-sm">
                     <span className="text-lg font-bold text-white leading-none">{sessionCount}</span>
                     <span className="text-[9px] uppercase font-bold opacity-50">Done</span>
                 </div>
             )}
          </div>
      </div>

      {/* --- Alarm Ringing Overlay --- */}
      {isAlarmRinging && (
          <div className="fixed inset-0 z-[80] flex flex-col items-center justify-center bg-black/95 backdrop-blur-md animate-in fade-in duration-300">
              <div className="relative">
                  {/* Pulsing Rings */}
                  <div className="absolute inset-0 rounded-full bg-indigo-500/20 animate-ping duration-[2s]" />
                  <div className="absolute inset-0 rounded-full bg-indigo-500/10 animate-ping delay-150 duration-[2s]" />
                  
                  <div className="relative z-10 p-8 rounded-full bg-slate-900 border border-slate-700 shadow-2xl">
                      <Bell className="w-16 h-16 text-indigo-400 animate-bounce" />
                  </div>
              </div>
              
              <h2 className="mt-8 text-4xl font-thin text-white tracking-widest uppercase">Time's Up</h2>
              <p className="text-slate-400 mt-2 text-lg font-light">
                  {mode === 'focus' ? selectedSubject?.name : 'Revision Complete'}
              </p>

              <button 
                  onClick={handleStopAlarm}
                  className="mt-12 px-12 py-5 bg-white text-black font-bold text-lg rounded-full shadow-[0_0_40px_rgba(255,255,255,0.3)] hover:scale-105 active:scale-95 transition-all animate-pulse"
              >
                  Stop Alarm
              </button>
          </div>
      )}

      {/* --- Session Summary Modal --- */}
      {showSummary && (
          <div className="fixed inset-0 z-[70] flex items-center justify-center bg-black/90 backdrop-blur-xl animate-in fade-in">
              <div className="bg-slate-900 w-full max-w-sm rounded-[32px] p-8 border border-slate-800 shadow-2xl animate-in zoom-in-95 duration-200 relative overflow-hidden">
                  
                  {/* Header */}
                  <div className="absolute top-0 left-0 w-full h-1 bg-gradient-to-r from-indigo-500 via-purple-500 to-pink-500" />

                  <div className="text-center mb-8">
                      <h3 className="text-3xl font-light text-white mb-2">Session Complete</h3>
                      <p className="text-slate-400 text-sm font-medium">
                          {mode === 'focus' ? selectedTask?.name : 'Revision Session Logged'}
                      </p>
                  </div>

                  {/* MODE: FOCUS SUMMARY */}
                  {mode === 'focus' && (
                    <div className="space-y-8">
                      {/* Units Input */}
                      <div>
                          <label className="block text-[10px] font-bold text-slate-500 uppercase tracking-widest mb-4 text-center">
                             Units Completed
                          </label>
                          <div className="flex items-center justify-center gap-6">
                              <button onClick={() => setCompletedUnits(Math.max(0, completedUnits - 1))} className="w-12 h-12 rounded-full bg-slate-800 text-white hover:bg-slate-700 active:scale-90 transition-all text-xl font-light border border-slate-700">-</button>
                              <div className="w-24 text-center">
                                  <input 
                                      type="number" 
                                      value={completedUnits}
                                      onChange={(e) => setCompletedUnits(Number(e.target.value))}
                                      className="w-full bg-transparent text-center text-5xl font-light text-white outline-none"
                                  />
                                  <div className="text-xs text-slate-500 uppercase mt-1 font-bold">{selectedTask?.unitType}</div>
                              </div>
                              <button onClick={() => setCompletedUnits(completedUnits + 1)} className="w-12 h-12 rounded-full bg-slate-800 text-white hover:bg-slate-700 active:scale-90 transition-all text-xl font-light border border-slate-700">+</button>
                          </div>
                      </div>

                      {/* Difficulty Rating */}
                      <div className="bg-slate-950/50 rounded-2xl p-4 border border-slate-800">
                          <label className="block text-[10px] font-bold text-slate-500 uppercase tracking-widest mb-3 text-center">
                              Difficulty
                          </label>
                          <div className="flex justify-center gap-3">
                              {[1, 2, 3, 4, 5].map((star) => (
                                  <button 
                                    key={star}
                                    onClick={() => setDifficultyRating(star)}
                                    className="p-1 focus:outline-none transition-transform active:scale-90 hover:scale-110"
                                  >
                                      <Star 
                                        className={`w-8 h-8 ${star <= difficultyRating ? 'fill-yellow-400 text-yellow-400 drop-shadow-[0_0_10px_rgba(250,204,21,0.4)]' : 'text-slate-800 fill-slate-900'}`} 
                                        strokeWidth={1}
                                      />
                                  </button>
                              ))}
                          </div>
                          <p className="text-center text-xs text-slate-500 mt-3 font-medium">
                              {difficultyRating <= 2 ? 'Easy (1x)' : 
                               difficultyRating === 3 ? 'Moderate (1.5x)' : 
                               'Hard (3x)'}
                          </p>
                      </div>

                      {/* EFFICIENCY VERDICT WIDGET */}
                      {efficiencyVerdict && (
                          <div className={`p-4 rounded-2xl border flex items-center gap-4 animate-in fade-in slide-in-from-bottom-4 ${efficiencyVerdict.bg} ${efficiencyVerdict.border}`}>
                               <div className={`w-10 h-10 rounded-full flex items-center justify-center ${efficiencyVerdict.bg} border ${efficiencyVerdict.border}`}>
                                   <efficiencyVerdict.icon className={`w-5 h-5 ${efficiencyVerdict.color}`} />
                               </div>
                               <div>
                                   <p className={`text-sm font-bold ${efficiencyVerdict.color}`}>
                                       {efficiencyVerdict.rating}
                                   </p>
                                   <p className="text-xs text-slate-300/80 mt-0.5">
                                       {efficiencyVerdict.message}
                                   </p>
                               </div>
                          </div>
                      )}
                      
                      {/* Deadline Impact Widget */}
                      {!efficiencyVerdict && deadlineHealth && (
                           <div className={`p-4 rounded-2xl border flex items-center gap-4 ${
                              deadlineHealth.status === 'risk' ? 'bg-red-950/20 border-red-900/50' : 
                              deadlineHealth.status === 'excellent' ? 'bg-purple-950/20 border-purple-900/50' : 
                              'bg-green-950/20 border-green-900/50'
                          } animate-in fade-in slide-in-from-bottom-4`}>
                              <div className="w-10 h-10 rounded-full bg-slate-900/50 flex items-center justify-center">
                                  {deadlineHealth.status === 'risk' ? (
                                      <AlertTriangle className="w-5 h-5 text-red-400" />
                                  ) : deadlineHealth.status === 'excellent' ? (
                                      <Flame className="w-5 h-5 text-purple-400" />
                                  ) : (
                                      <TrendingUp className="w-5 h-5 text-green-400" />
                                  )}
                              </div>
                              <div>
                                  <p className={`text-sm font-bold ${
                                      deadlineHealth.status === 'risk' ? 'text-red-400' : 
                                      deadlineHealth.status === 'excellent' ? 'text-purple-400' : 
                                      'text-green-400'
                                  }`}>
                                      {deadlineHealth.status === 'risk' ? 'Projected Delay' : 'Deadline Impact'}
                                  </p>
                                  <p className="text-xs text-slate-300/80 mt-0.5">
                                      {deadlineHealth.impactDays > 0 ? '+' : ''}{deadlineHealth.impactDays} Days 
                                      {deadlineHealth.status === 'risk' ? ' (Slipping)' : ' (Banking Time)'}
                                  </p>
                              </div>
                          </div>
                      )}
                    </div>
                  )}

                  {/* MODE: REVISION CHECKLIST */}
                  {mode === 'revision' && (
                      <div className="space-y-4">
                          <p className="text-center text-xs text-slate-500 uppercase font-bold tracking-widest mb-2">
                              Select what you revised today:
                          </p>
                          <div className="max-h-64 overflow-y-auto space-y-2 pr-2">
                              {todaySessions.length === 0 ? (
                                  <div className="text-center text-slate-600 italic py-4">No focus sessions recorded today.</div>
                              ) : (
                                  todaySessions.map(session => {
                                      const sub = subjects.find(s => s.id === session.subjectId);
                                      const task = sub?.tasks.find(t => t.id === session.taskId);
                                      const isChecked = revisedSessionIds.includes(session.id);

                                      return (
                                          <button
                                              key={session.id}
                                              onClick={() => {
                                                  if (isChecked) setRevisedSessionIds(prev => prev.filter(id => id !== session.id));
                                                  else setRevisedSessionIds(prev => [...prev, session.id]);
                                              }}
                                              className={`w-full flex items-center gap-3 p-3 rounded-xl border transition-all text-left ${
                                                  isChecked ? 'bg-indigo-500/20 border-indigo-500/50' : 'bg-slate-950 border-slate-800 hover:bg-slate-800'
                                              }`}
                                          >
                                              <div className={`w-5 h-5 rounded flex items-center justify-center border ${isChecked ? 'bg-indigo-500 border-indigo-500' : 'border-slate-600'}`}>
                                                  {isChecked && <CheckSquare className="w-3.5 h-3.5 text-white" />}
                                              </div>
                                              <div className="min-w-0">
                                                  <div className={`text-sm font-medium truncate ${isChecked ? 'text-indigo-200' : 'text-slate-300'}`}>
                                                      {task?.name || 'Unknown Task'}
                                                  </div>
                                                  <div className="text-xs text-slate-500">
                                                      {sub?.name} • {session.durationMinutes}m
                                                  </div>
                                              </div>
                                          </button>
                                      );
                                  })
                              )}
                          </div>
                      </div>
                  )}

                  <button 
                    onClick={submitSession}
                    className="w-full mt-8 py-4 bg-white text-black font-bold rounded-2xl hover:bg-slate-200 transition-all shadow-lg shadow-white/5 active:scale-98 text-base"
                  >
                      {mode === 'focus' ? 'Save Session' : 'Complete Revision'}
                  </button>
              </div>
          </div>
      )}

      {/* Subject Picker Sheet - Only in Focus Mode */}
      {showSubjectPicker && !showSummary && !isAlarmRinging && mode === 'focus' && (
        <div className="fixed inset-0 z-[60] flex items-end justify-center bg-black/60 backdrop-blur-sm animate-in fade-in">
           <div 
             className="bg-slate-900 w-full max-w-md rounded-[32px] mx-4 mb-24 p-6 border border-slate-800 animate-in slide-in-from-bottom duration-300 shadow-2xl shadow-black ring-1 ring-white/10"
             onClick={(e) => e.stopPropagation()}
           >
              <div className="flex justify-between items-center mb-6 px-2">
                  <h3 className="text-xl font-normal text-white">Select Focus</h3>
                  <button onClick={() => setShowSubjectPicker(false)} className="p-2 -mr-2 text-slate-500 hover:text-white rounded-full hover:bg-slate-800 transition-colors">
                      <X className="w-5 h-5" />
                  </button>
              </div>
              
              <div className="space-y-1 max-h-[60vh] overflow-y-auto overscroll-contain pb-4 px-2">
                 {subjects.map(sub => {
                    // Filter out completed tasks
                    const incompleteTasks = sub.tasks.filter(t => t.completedUnits < t.totalUnits);

                    // If subject has no actionable tasks, skip rendering it
                    if (incompleteTasks.length === 0) return null;

                    return (
                        <div key={sub.id} className="mb-4">
                            <div className="flex items-center gap-2 mb-2 ml-2">
                                <div className="w-2 h-2 rounded-full" style={{ backgroundColor: sub.color }} />
                                <div className="text-xs font-bold text-slate-400 uppercase tracking-widest">
                                    {sub.name}
                                </div>
                            </div>
                            <div className="space-y-1">
                                {incompleteTasks.map(task => (
                                    <button
                                        key={task.id}
                                        onClick={() => {
                                            setSelectedSubjectId(sub.id);
                                            setSelectedTaskId(task.id);
                                            setShowSubjectPicker(false);
                                        }}
                                        className={`w-full flex items-center gap-4 p-4 rounded-[20px] text-left transition-all ${
                                            selectedTaskId === task.id 
                                            ? 'bg-slate-800 text-white shadow-lg ring-1 ring-white/10' 
                                            : 'hover:bg-slate-800/40 text-slate-400'
                                        }`}
                                    >
                                        <div className={`w-5 h-5 rounded-full flex items-center justify-center border ${selectedTaskId === task.id ? 'border-green-500 bg-green-500/20' : 'border-slate-700'}`}>
                                            {selectedTaskId === task.id && <div className="w-2.5 h-2.5 rounded-full bg-green-500" />}
                                        </div>
                                        <div className="flex-1 min-w-0">
                                            <div className="font-medium truncate">{task.name}</div>
                                            {task.deadline && (
                                                <div className="text-[10px] text-slate-500 font-medium mt-0.5">
                                                    Due {new Date(task.deadline).toLocaleDateString()}
                                                </div>
                                            )}
                                        </div>
                                    </button>
                                ))}
                            </div>
                        </div>
                    );
                 })}
                 
                 {/* Show empty state if no subjects have incomplete tasks */}
                 {subjects.every(s => s.tasks.every(t => t.completedUnits >= t.totalUnits)) && (
                     <div className="text-center text-slate-500 py-8">
                         No active tasks found. Great job!
                     </div>
                 )}
              </div>
           </div>
        </div>
      )}

      {/* Settings / Time Picker Modal */}
      {showTimePicker && !showSummary && !isAlarmRinging && (
          <div className="fixed inset-0 z-[60] flex items-end md:items-center justify-center bg-black/80 backdrop-blur-sm animate-in fade-in">
             <div className="bg-slate-900 w-full max-w-sm rounded-[32px] mx-4 mb-24 md:mb-0 p-8 border border-slate-800 animate-in zoom-in-95 duration-200 shadow-2xl ring-1 ring-white/10">
                <h3 className="text-xl font-normal text-white mb-8 text-center">Timer Settings</h3>
                
                {/* Duration Section */}
                <div className="mb-8">
                    {isActive ? (
                        <div className="animate-in fade-in slide-in-from-bottom-2">
                             <label className="text-[10px] font-bold text-slate-500 uppercase tracking-widest mb-4 block text-center">Adjust Current Session</label>
                             <div className="grid grid-cols-2 gap-3 mb-4">
                                 <button onClick={() => adjustActiveSessionTime(5)} className="py-4 bg-indigo-600 text-white rounded-2xl font-medium hover:bg-indigo-500 active:scale-95 transition-all shadow-lg shadow-indigo-900/20">
                                     +5m
                                 </button>
                                 <button onClick={() => adjustActiveSessionTime(-5)} className="py-4 bg-slate-800 text-slate-300 rounded-2xl font-medium hover:bg-slate-700 active:scale-95 transition-all">
                                     -5m
                                 </button>
                                 <button onClick={() => adjustActiveSessionTime(10)} className="py-4 bg-indigo-600/80 text-white rounded-2xl font-medium hover:bg-indigo-500 active:scale-95 transition-all">
                                     +10m
                                 </button>
                                 <button onClick={() => adjustActiveSessionTime(-10)} className="py-4 bg-slate-800 text-slate-300 rounded-2xl font-medium hover:bg-slate-700 active:scale-95 transition-all">
                                     -10m
                                 </button>
                             </div>
                             <p className="text-center text-xs text-slate-500">Current: {Math.ceil(timeLeft/60)}m remaining</p>
                        </div>
                    ) : (
                        <>
                            <label className="text-[10px] font-bold text-slate-500 uppercase tracking-widest mb-4 block text-center">Session Length</label>
                            <div className="grid grid-cols-2 gap-3 mb-4">
                                {PRESET_TIMES.map(min => (
                                    <button
                                        key={min}
                                        onClick={() => handleTimeChange(min)}
                                        className={`py-4 rounded-2xl text-lg font-medium transition-all ${
                                            targetMinutes === min 
                                            ? 'bg-indigo-600 text-white shadow-lg shadow-indigo-900/50 scale-105' 
                                            : 'bg-slate-800 text-slate-300 hover:bg-slate-700'
                                        }`}
                                    >
                                        {min}m
                                    </button>
                                ))}
                            </div>
                            
                            <form 
                                onSubmit={(e) => {
                                    e.preventDefault();
                                    const val = (e.currentTarget.elements.namedItem('customMin') as HTMLInputElement).value;
                                    if(val) handleTimeChange(parseInt(val));
                                }}
                                className="flex gap-2"
                            >
                                <input 
                                    name="customMin"
                                    type="number" 
                                    placeholder="Custom" 
                                    max="240"
                                    className="flex-1 bg-slate-950 border border-slate-800 rounded-xl px-4 text-center text-white outline-none focus:ring-2 focus:ring-slate-700 transition-all placeholder:text-slate-700"
                                />
                                <button type="submit" className="bg-slate-800 text-white px-6 rounded-xl font-medium hover:bg-slate-700 active:scale-95 transition-all">
                                    Set
                                </button>
                            </form>
                        </>
                    )}
                </div>

                {/* Features Section */}
                <div className="mb-4">
                    <label className="text-[10px] font-bold text-slate-500 uppercase tracking-widest mb-4 block text-center">Preferences</label>
                    <button 
                        onClick={() => setKeepScreenOn(!keepScreenOn)}
                        className="w-full flex items-center justify-between p-4 bg-slate-800/50 border border-slate-800 rounded-2xl hover:bg-slate-800 transition-all active:scale-98"
                    >
                        <div className="flex items-center gap-3">
                            <div className={`p-2 rounded-full ${keepScreenOn ? 'bg-yellow-500/10 text-yellow-500' : 'bg-slate-700/50 text-slate-500'}`}>
                                {keepScreenOn ? <Zap className="w-5 h-5" /> : <ZapOff className="w-5 h-5" />}
                            </div>
                            <span className="text-slate-200 font-medium text-sm">Keep Screen On</span>
                        </div>
                        <div className={`w-12 h-7 rounded-full p-1 transition-colors ${keepScreenOn ? 'bg-indigo-600' : 'bg-slate-700'}`}>
                            <div className={`w-5 h-5 bg-white rounded-full shadow-sm transition-transform ${keepScreenOn ? 'translate-x-5' : 'translate-x-0'}`} />
                        </div>
                    </button>
                </div>

                <button 
                    onClick={() => setShowTimePicker(false)}
                    className="w-full mt-6 py-4 text-slate-400 font-medium hover:text-white hover:bg-slate-800/50 rounded-2xl transition-all"
                >
                    Close
                </button>
             </div>
          </div>
      )}

    </div>
  );
};

export default FocusMode;
