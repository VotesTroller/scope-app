
import React, { useState, useMemo, useRef, useEffect } from 'react';
import { FocusSession, Subject } from '../types';
import { 
    AreaChart, Area, XAxis, YAxis, CartesianGrid, Tooltip, ResponsiveContainer, 
    BarChart, Bar, Cell, PieChart, Pie, ReferenceLine 
} from 'recharts';
import { Plus, Clock, Download, TrendingUp, TrendingDown, Zap, Star, Upload, Settings, Pencil, Trash2, Gauge, Share2, Copy, Activity, X, CheckSquare, Maximize, Cloud, Loader2, LogOut, BrainCircuit, Layers, RotateCcw, ChevronDown } from 'lucide-react';
import { backupData, restoreData, handleLogin, handleSignUp, handleLogout, auth, SyncManager, onAuthStateChanged, updateSeasonData, getUserProfile } from '../services/firebase';

interface StatisticsProps {
  sessions: FocusSession[];
  subjects: Subject[];
  onManualAdd: (subjectId: string, taskId: string, minutes: number, date: Date, units: number, difficulty: number) => void;
  onManualRevision: (date: Date, minutes: number, revisedSessionIds: string[]) => void;
  onImportData: (data: any) => void;
  onDeleteSession: (sessionId: string) => void;
  onUpdateSession: (session: FocusSession) => void;
  onResetSubject: (subjectId: string) => void;
}

const Statistics: React.FC<StatisticsProps> = ({ sessions, subjects, onManualAdd, onManualRevision, onImportData, onDeleteSession, onUpdateSession, onResetSubject }) => {
  const [activeTab, setActiveTab] = useState<'overview' | 'timeline'>('overview');
  const [showLogModal, setShowLogModal] = useState(false);
  const [showSettings, setShowSettings] = useState(false);
  const [showBackupModal, setShowBackupModal] = useState(false);
  const [showFullHistory, setShowFullHistory] = useState(false);
  const [showCloudModal, setShowCloudModal] = useState(false);
  const fileInputRef = useRef<HTMLInputElement>(null);

  // Calendar Navigation State
  const [viewingDate, setViewingDate] = useState(() => {
      const now = new Date();
      return new Date(now.getFullYear(), now.getMonth(), 1);
  });
  const [showMonthNav, setShowMonthNav] = useState(false);
  const longPressTimer = useRef<NodeJS.Timeout | null>(null);

  const handleCalendarPressStart = () => {
      longPressTimer.current = setTimeout(() => {
          setShowMonthNav(true);
      }, 500);
  };

  const handleCalendarPressEnd = () => {
      if (longPressTimer.current) {
          clearTimeout(longPressTimer.current);
          longPressTimer.current = null;
      }
  };

  const handlePrevMonth = () => {
      setViewingDate(prev => {
          const d = new Date(prev);
          d.setMonth(d.getMonth() - 1);
          return d;
      });
  };

  const handleNextMonth = () => {
      setViewingDate(prev => {
          const d = new Date(prev);
          d.setMonth(d.getMonth() + 1);
          return d;
      });
  };

  const firstSessionDate = useMemo(() => {
      if (sessions.length === 0) return new Date();
      return new Date(Math.min(...sessions.map(s => s.timestamp)));
  }, [sessions]);

  const canGoPrev = viewingDate.getFullYear() > firstSessionDate.getFullYear() || 
                   (viewingDate.getFullYear() === firstSessionDate.getFullYear() && viewingDate.getMonth() > firstSessionDate.getMonth());
  
  const canGoNext = viewingDate.getFullYear() < new Date().getFullYear() || 
                   (viewingDate.getFullYear() === new Date().getFullYear() && viewingDate.getMonth() < new Date().getMonth());

  // Settings State
  const [topperBase, setTopperBase] = useState(() => {
      try {
          return Number(localStorage.getItem('scope_topper_base')) || 7;
      } catch { return 7; }
  });

  const [timerSound, setTimerSound] = useState(() => {
      try {
          return localStorage.getItem('scope_timer_sound') || 'Bell';
      } catch { return 'Bell'; }
  });

  const [resetSelectedSubjectId, setResetSelectedSubjectId] = useState<string>('');

  useEffect(() => {
      localStorage.setItem('scope_topper_base', topperBase.toString());
  }, [topperBase]);

  useEffect(() => {
      localStorage.setItem('scope_timer_sound', timerSound);
  }, [timerSound]);

  // Cloud Sync State
  const [user, setUser] = useState<any>(null);
  
  const [authEmail, setAuthEmail] = useState('');
  const [authPass, setAuthPass] = useState('');
  const [statusMessage, setStatusMessage] = useState('');
  const [isLoading, setIsLoading] = useState(false);
  const [autoSync, setAutoSync] = useState(() => localStorage.getItem('scope_auto_sync') === 'true');
  const [lastSynced, setLastSynced] = useState(SyncManager.getLastSynced());

  useEffect(() => {
      const unsubscribe = onAuthStateChanged(auth, (currentUser) => {
          setUser(currentUser);
      });
      return () => unsubscribe();
  }, []);

  // --- Seasonal Decay Logic (Kept here for calculation trigger on session updates) ---
  useEffect(() => {
      const checkSeasonalReset = async () => {
          const profile = await getUserProfile();
          
          const currentMonth = new Date().toISOString().slice(0, 7); // "2024-02"
          const lastMonth = profile.lastActiveMonth || currentMonth;

          if (currentMonth !== lastMonth) {
              // --- SEASON RESET TRIGGERED ---
              // 1. Calculate stats BEFORE reset
              const totalHours = sessions.reduce((acc, s) => acc + s.durationMinutes, 0) / 60;
              const currentPenalty = profile.seasonPenalty || 0;
              const effectiveXP = Math.max(0, (totalHours * 100) - currentPenalty);
              const currentLevel = Math.floor(0.1 * Math.sqrt(effectiveXP)) + 1;

              // 2. Determine Penalty
              const targetLevel = Math.max(1, currentLevel - 20);
              
              // XP needed for Target Level: 100 * (TargetLevel - 1)^2
              const targetXP = 100 * Math.pow(targetLevel - 1, 2);
              
              // Penalty Delta = (Current XP) - (Target XP)
              const penaltyDelta = Math.max(0, effectiveXP - targetXP);
              const newTotalPenalty = currentPenalty + penaltyDelta;

              // 3. Apply Update
              await updateSeasonData(newTotalPenalty, currentMonth, user?.uid || auth.currentUser?.uid);
              
              alert(`🍂 New Season Started!\n\nRank Reset Applied: -20 Levels.\nStudy hard to reclaim your glory!`);
          }
      };

      if (sessions.length > 0) {
          checkSeasonalReset();
      }
  }, [sessions, user]); 

  // Update last synced on mount/modal open
  useEffect(() => {
      if (showCloudModal) {
          setLastSynced(SyncManager.getLastSynced());
      }
  }, [showCloudModal]);

  const onLogin = async (e: React.FormEvent) => {
      e.preventDefault();
      setIsLoading(true);
      setStatusMessage('');
      try {
          await handleLogin(authEmail, authPass);
          setStatusMessage('');
      } catch (err: any) {
          setStatusMessage("Error: " + err.message);
      } finally {
          setIsLoading(false);
      }
  };

  const onSignUp = async (e: React.FormEvent) => {
      e.preventDefault();
      setIsLoading(true);
      setStatusMessage('');
      try {
          await handleSignUp(authEmail, authPass, 'Scholar');
          setStatusMessage("Account created!");
      } catch (err: any) {
          setStatusMessage("Error: " + err.message);
      } finally {
          setIsLoading(false);
      }
  };

  const onLogout = async () => {
      try {
          await handleLogout();
          setStatusMessage("Logged out.");
          setAuthEmail('');
          setAuthPass('');
      } catch (err: any) {
          setStatusMessage("Error logging out.");
      }
  };

  const onBackup = async () => {
      setIsLoading(true);
      setStatusMessage("Backing up...");
      try {
          await backupData();
          setStatusMessage("Success!");
          setLastSynced(SyncManager.getLastSynced());
      } catch (err: any) {
          setStatusMessage("Backup failed: " + err.message);
      } finally {
          setIsLoading(false);
      }
  };

  const onRestore = async () => {
      if(!confirm("Warning: This will overwrite your current local data with the cloud backup. Continue?")) return;
      
      setIsLoading(true);
      setStatusMessage("Restoring...");
      try {
          await restoreData();
          setStatusMessage("Restore complete. Reloading...");
      } catch (err: any) {
          setStatusMessage("Restore failed: " + err.message);
          setIsLoading(false);
      }
  };

  const handleAutoSyncToggle = () => {
      const newVal = !autoSync;
      setAutoSync(newVal);
      localStorage.setItem('scope_auto_sync', String(newVal));
  };

  const handleResetClick = () => {
      if (!resetSelectedSubjectId) return;
      
      const s = subjects.find(sub => sub.id === resetSelectedSubjectId);
      if (!s) return;

      if(confirm(`Are you sure you want to reset all progress for "${s.name}"?\n\nThis will set completed units to 0 for all tasks in this subject.\n\nYour timeline and statistics will NOT be deleted.`)) {
          onResetSubject(resetSelectedSubjectId);
          setResetSelectedSubjectId(''); // Reset selection
          alert(`Progress for ${s.name} has been reset.`);
      }
  };

  // Log/Edit Session State
  const [editingSession, setEditingSession] = useState<FocusSession | null>(null);
  const [logMode, setLogMode] = useState<'focus' | 'revision'>('focus');
  
  const [logSubjectId, setLogSubjectId] = useState('');
  const [logTaskId, setLogTaskId] = useState('');
  const [logMinutes, setLogMinutes] = useState(30);
  const [logDate, setLogDate] = useState(new Date().toISOString().split('T')[0]);
  const [logTime, setLogTime] = useState(() => {
      const now = new Date();
      return `${now.getHours().toString().padStart(2, '0')}:${now.getMinutes().toString().padStart(2, '0')}`;
  });
  const [logUnits, setLogUnits] = useState(0);
  const [logDifficulty, setLogDifficulty] = useState(3);
  const [manualRevisedIds, setManualRevisedIds] = useState<string[]>([]);

  // Open modal for Creating
  const handleOpenCreateModal = () => {
      setEditingSession(null);
      setLogMode('focus');
      setLogSubjectId('');
      setLogTaskId('');
      setLogMinutes(30);
      setLogDate(new Date().toISOString().split('T')[0]);
      const now = new Date();
      setLogTime(`${now.getHours().toString().padStart(2, '0')}:${now.getMinutes().toString().padStart(2, '0')}`);
      setLogUnits(0);
      setLogDifficulty(3);
      setManualRevisedIds([]);
      setShowLogModal(true);
  };

  // Open modal for Editing
  const handleOpenEditModal = (session: FocusSession) => {
      setEditingSession(session);
      setLogMode(session.isRevisionSession ? 'revision' : 'focus');
      setLogSubjectId(session.subjectId);
      setLogTaskId(session.taskId);
      setLogMinutes(session.durationMinutes);
      
      const endTime = session.endTime ? new Date(session.endTime) : new Date(session.timestamp + session.durationMinutes * 60000);
      setLogDate(endTime.toISOString().split('T')[0]);
      setLogTime(`${endTime.getHours().toString().padStart(2, '0')}:${endTime.getMinutes().toString().padStart(2, '0')}`);
      
      setLogUnits(session.unitsCompleted || 0);
      setLogDifficulty(session.difficulty || 3);
      setManualRevisedIds([]); // Editing checklist not supported yet for revision edits
      setShowLogModal(true);
  };

  // Derived for form
  const selectedSubject = subjects.find(s => s.id === logSubjectId);
  const selectedTask = selectedSubject?.tasks.find(t => t.id === logTaskId);

  // Filter sessions for checklist based on selected date
  const sessionsForChecklist = useMemo(() => {
      if (logMode !== 'revision') return [];
      const d = new Date(logDate);
      const startOfDay = new Date(d.getFullYear(), d.getMonth(), d.getDate()).getTime();
      const endOfDay = startOfDay + 86400000;
      
      return sessions.filter(s => 
          s.timestamp >= startOfDay && 
          s.timestamp < endOfDay && 
          !s.isRevisionSession
      );
  }, [sessions, logDate, logMode]);

  const handleLogSubmit = () => {
    const dateTimeStr = `${logDate}T${logTime}`;
    const endDateTime = new Date(dateTimeStr);
    
    if (logMode === 'focus') {
        if(logSubjectId && logTaskId) {
            if (editingSession) {
                // Update Existing Focus Session
                const updatedSession: FocusSession = {
                    ...editingSession,
                    subjectId: logSubjectId,
                    taskId: logTaskId,
                    durationMinutes: logMinutes,
                    unitsCompleted: logUnits,
                    difficulty: logDifficulty,
                    endTime: endDateTime.getTime(),
                    timestamp: endDateTime.getTime() - (logMinutes * 60000) 
                };
                onUpdateSession(updatedSession);
            } else {
                // Create New Focus Session
                onManualAdd(logSubjectId, logTaskId, logMinutes, endDateTime, logUnits, logDifficulty);
            }
            setShowLogModal(false);
        }
    } else {
        // Revision Mode
        if (editingSession) {
            // Update Existing Revision Session (Only time/duration, checklist edits skipped for simplicity)
            const updatedSession: FocusSession = {
                ...editingSession,
                durationMinutes: logMinutes,
                endTime: endDateTime.getTime(),
                timestamp: endDateTime.getTime() - (logMinutes * 60000)
            };
            onUpdateSession(updatedSession);
        } else {
             // Create New Revision Session
             onManualRevision(endDateTime, logMinutes, manualRevisedIds);
        }
        setShowLogModal(false);
    }
  }

  // --- Export Logic ---
  const generateBackupData = () => {
      const data = {
          version: 1,
          exportDate: new Date().toISOString(),
          subjects: subjects,
          sessions: sessions
      };
      return JSON.stringify(data, null, 2);
  };

  const handleShareFile = async () => {
      const jsonString = generateBackupData();
      const fileName = `scope-backup-${new Date().toISOString().split('T')[0]}.json`;
      
      try {
          const file = new File([jsonString], fileName, { type: 'text/plain' });
          if (navigator.canShare && navigator.canShare({ files: [file] })) {
              await navigator.share({
                  files: [file],
                  title: 'Scope Backup',
                  text: 'Scope App Data Backup',
              });
          } else {
              alert("Sharing not supported on this device. Try 'Copy to Clipboard'.");
          }
      } catch (e) {
          console.error("Share failed", e);
          alert("Share failed. Try 'Copy to Clipboard'.");
      }
  };

  const handleCopyClipboard = async () => {
      const jsonString = generateBackupData();
      try {
          await navigator.clipboard.writeText(jsonString);
          alert("Backup data copied to clipboard! Paste it into a secure note.");
          setShowBackupModal(false);
      } catch (e) {
          alert("Failed to copy to clipboard.");
      }
  };

  const handleStandardDownload = () => {
      const jsonString = generateBackupData();
      const fileName = `scope-backup-${new Date().toISOString().split('T')[0]}.json`;
      const blob = new Blob([jsonString], { type: 'application/json' });
      const url = URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = fileName;
      document.body.appendChild(a);
      a.click();
      document.body.removeChild(a);
      URL.revokeObjectURL(url);
      setShowBackupModal(false);
  };

  const handleFileChange = (e: React.ChangeEvent<HTMLInputElement>) => {
      const file = e.target.files?.[0];
      if (!file) return;

      const reader = new FileReader();
      reader.onload = (event) => {
          try {
              const json = JSON.parse(event.target?.result as string);
              onImportData(json);
          } catch (err) {
              alert("Failed to parse JSON file.");
          }
      };
      reader.readAsText(file);
      e.target.value = ''; // Reset input
  };

  // --- Helper for Monday Start ---
  // Ensure we get the Monday of the week for the given date
  const getStartOfWeek = (d: Date) => {
      const date = new Date(d);
      const day = date.getDay(); // 0 (Sun) to 6 (Sat)
      const diff = date.getDate() - day + (day === 0 ? -6 : 1); // Adjust to Monday
      date.setDate(diff);
      date.setHours(0,0,0,0);
      return date;
  };

  // --- Derived Stats ---
  const now = new Date();
  const startOfDay = new Date(now.getFullYear(), now.getMonth(), now.getDate()).getTime();
  
  const startOfWeekDate = getStartOfWeek(new Date(now));
  const startOfWeek = startOfWeekDate.getTime();
  
  const calculateHours = (filterTime: number) => {
      const minutes = sessions
        .filter(s => s.timestamp >= filterTime)
        .reduce((acc, curr) => acc + curr.durationMinutes, 0);
      return Math.round((minutes / 60) * 10) / 10;
  };

  const todayHours = calculateHours(startOfDay);
  const weekHours = calculateHours(startOfWeek);
  const totalHours = Math.round((sessions.reduce((acc, curr) => acc + curr.durationMinutes, 0) / 60) * 10) / 10;

  // --- Retention Stats (Current Week: Mon-Sun) ---
  const retentionData = useMemo(() => {
      const today = new Date();
      today.setHours(0,0,0,0);
      
      const startOfCurrentWeek = getStartOfWeek(new Date(today));
      
      const endOfCurrentWeek = new Date(startOfCurrentWeek);
      endOfCurrentWeek.setDate(endOfCurrentWeek.getDate() + 7);

      const eligibleSessions = sessions.filter(s => 
          s.timestamp >= startOfCurrentWeek.getTime() && 
          s.timestamp < endOfCurrentWeek.getTime() && 
          !s.isRevisionSession
      );

      const totalEligible = eligibleSessions.length;
      const revisedCount = eligibleSessions.filter(s => s.hasBeenRevised).length;

      const rate = totalEligible > 0 ? (revisedCount / totalEligible) * 100 : 0;
      
      let level = 'Low';
      if (rate >= 75) level = 'High';
      else if (rate >= 50) level = 'Med';

      return { rate: Math.round(rate), level };
  }, [sessions]);

  // --- Activity Index (Weighted Efficiency Calculation) ---
  const activityIndexData = useMemo(() => {
      // 1. Define Helper to calculate Efficiency
      const calculateWeightedEfficiency = (targetSessions: FocusSession[]) => {
          let totalAllowedTime = 0;
          let totalActualTime = 0;

          targetSessions.forEach(s => {
              // Exclude revision sessions from efficiency (they have no units usually)
              if (s.isRevisionSession) return;

              const sub = subjects.find(sub => sub.id === s.subjectId);
              const task = sub?.tasks.find(t => t.id === s.taskId);
              if (!task) return;

              const duration = Math.max(1, s.durationMinutes);
              const units = s.unitsCompleted || 0;
              const d = s.difficulty || 3;

              let allowed = 0;
              // Matches SubjectCard.tsx Logic
              if (task.unitType === 'Problems') {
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

          return totalActualTime > 0 ? (totalAllowedTime / totalActualTime) : 1.0;
      };

      const TOPPER_DAILY_HOURS = topperBase;
      const TOPPER_EFFICIENCY = 1.5; // Fixed Topper Efficiency

      const today = new Date();
      today.setHours(0,0,0,0);
      
      const startOfCurrentWeek = getStartOfWeek(new Date(today));

      // --- CURRENT WEEK CALCULATION (Mon -> Today) ---
      // Get all sessions for this week
      const weekSessions = sessions.filter(s => s.timestamp >= startOfCurrentWeek.getTime());
      
      const totalMinutesThisWeek = weekSessions.reduce((acc, curr) => acc + curr.durationMinutes, 0);
      const totalHoursThisWeek = totalMinutesThisWeek / 60;

      const userEfficiency = calculateWeightedEfficiency(weekSessions);

      const msDiff = today.getTime() - startOfCurrentWeek.getTime();
      const daysPassed = Math.floor(msDiff / (1000 * 60 * 60 * 24)) + 1;

      const userDailyAvgHours = totalHoursThisWeek / daysPassed;

      const userWeightedScore = userDailyAvgHours * userEfficiency;
      const topperWeightedScore = TOPPER_DAILY_HOURS * TOPPER_EFFICIENCY;

      const pct = Math.min(200, (userWeightedScore / topperWeightedScore) * 100);

      // --- YESTERDAY CALCULATION (For Diff) ---
      const yesterday = new Date(today);
      yesterday.setDate(yesterday.getDate() - 1);
      
      const startOfYesterdayWeek = getStartOfWeek(new Date(yesterday));

      const yesterdaySessions = sessions.filter(s => 
          s.timestamp >= startOfYesterdayWeek.getTime() && 
          s.timestamp < today.getTime() // Strictly before today starts
      );

      const totalMinsYesterday = yesterdaySessions.reduce((acc, c) => acc + c.durationMinutes, 0);
      const avgHoursYesterday = (totalMinsYesterday / 60) / daysPassed; // Approximate comparison using same days passed as denominator for trend? Or recalculate based on yesterday? 
      // Simplified: Just use raw diff to keep it visual
      // Re-calculate yesterday's specific stats
      const efficiencyYesterday = calculateWeightedEfficiency(yesterdaySessions);
      const userScoreYesterday = avgHoursYesterday * efficiencyYesterday;
      const pctYesterday = Math.min(200, (userScoreYesterday / topperWeightedScore) * 100);

      const percentageDiff = Math.round(pct - pctYesterday);

      const gaugeData = [
          { name: 'Progress', value: Math.min(100, pct) }, 
          { name: 'Remaining', value: Math.max(0, 100 - pct) }
      ];
      
      let color = '#ef4444'; 
      if (pct >= 40) color = '#eab308'; 
      if (pct >= 80) color = '#22c55e'; 
      if (pct >= 100) color = '#eab308'; 
      
      return { 
          data: gaugeData, 
          color, 
          pct: Math.round(pct),
          avgHours: Math.round(userDailyAvgHours * 10) / 10,
          efficiency: Math.round(userEfficiency * 100) / 100,
          isTopper: pct >= 100,
          percentageDiff
      };
  }, [sessions, subjects, topperBase]);

  // --- History Chart Data (Last 7 Days) ---
  const historyData = useMemo(() => {
    const daysToShow = 7;
    const data = [];
    for (let i = daysToShow - 1; i >= 0; i--) {
        const d = new Date();
        d.setDate(d.getDate() - i);
        d.setHours(0,0,0,0);
        
        const dayName = d.toLocaleDateString('en-US', { weekday: 'short' });
        const nextDay = new Date(d);
        nextDay.setDate(d.getDate() + 1);

        const mins = sessions
            .filter(s => s.timestamp >= d.getTime() && s.timestamp < nextDay.getTime())
            .reduce((acc, c) => acc + c.durationMinutes, 0);
        
        data.push({
            name: dayName,
            fullDate: d.toLocaleDateString(),
            hours: Math.round((mins / 60) * 10) / 10
        });
    }
    return data;
  }, [sessions]);

  // --- Full History Data ---
  const fullHistoryData = useMemo(() => {
      if (sessions.length === 0) return [];
      
      const sorted = [...sessions].sort((a,b) => a.timestamp - b.timestamp);
      const startTs = sorted[0].timestamp;
      const startDate = new Date(startTs);
      startDate.setHours(0,0,0,0);
      
      const endDate = new Date();
      endDate.setHours(0,0,0,0);
      
      const data = [];
      const current = new Date(startDate);
      
      while (current <= endDate) {
          const nextDay = new Date(current);
          nextDay.setDate(current.getDate() + 1);
          
          const mins = sessions
              .filter(s => s.timestamp >= current.getTime() && s.timestamp < nextDay.getTime())
              .reduce((acc, c) => acc + c.durationMinutes, 0);
              
          data.push({
              name: current.toLocaleDateString('en-US', { month: 'short', day: 'numeric' }),
              fullDate: current.toLocaleDateString(),
              hours: Math.round((mins / 60) * 10) / 10
          });
          current.setDate(current.getDate() + 1);
      }
      return data;
  }, [sessions]);

  const maxHistoryPoints = useMemo(() => {
    if (fullHistoryData.length === 0) return [];
    const maxVal = Math.max(...fullHistoryData.map(d => d.hours));
    if (maxVal === 0) return [];
    return fullHistoryData.filter(d => d.hours === maxVal);
  }, [fullHistoryData]);

  // --- Productive Hours Data ---
  const productiveHoursData = useMemo(() => {
      const hours = Array(24).fill(0);
      
      sessions.forEach(s => {
          let startTime = s.timestamp;
          let duration = s.durationMinutes;
          const endTime = s.endTime || (startTime + duration * 60 * 1000);
          
          let currentTime = startTime;
          while (currentTime < endTime) {
              const currentDate = new Date(currentTime);
              const currentHour = currentDate.getHours();
              
              const nextHourDate = new Date(currentDate);
              nextHourDate.setHours(currentHour + 1, 0, 0, 0);
              const nextHourTime = nextHourDate.getTime();
              
              const segmentEnd = Math.min(endTime, nextHourTime);
              const segmentDurationMins = (segmentEnd - currentTime) / (1000 * 60);
              
              hours[currentHour] += segmentDurationMins;
              currentTime = segmentEnd;
          }
      });
      
      return hours.map((mins, h) => ({
          hour: h,
          label: h === 0 ? '12a' : h === 12 ? '12p' : h > 12 ? `${h-12}p` : `${h}a`,
          hours: Math.round((mins/60)*10)/10
      }));
  }, [sessions]);

  const peakHourInsight = useMemo(() => {
    const max = Math.max(...productiveHoursData.map(d => d.hours));
    if (max === 0) return null;
    return productiveHoursData.find(d => d.hours === max);
  }, [productiveHoursData]);

  // --- Calendar Data (Current Month) ---
  const { calendarData, streak, easterEgg } = useMemo(() => {
      const currentMonth = viewingDate.getMonth();
      const currentYear = viewingDate.getFullYear();

      const firstDayOfMonth = new Date(currentYear, currentMonth, 1);
      
      // Start from the Monday of the first week
      const startDate = new Date(firstDayOfMonth);
      const dayOfWeek = startDate.getDay(); // 0=Sun, 1=Mon...
      const diff = dayOfWeek === 0 ? 6 : dayOfWeek - 1; // Adjust to Monday start
      startDate.setDate(startDate.getDate() - diff);
      startDate.setHours(0,0,0,0);

      // Generate 6 weeks (42 days) to cover any month
      const days = [];
      for (let i = 0; i < 42; i++) {
          const d = new Date(startDate);
          d.setDate(d.getDate() + i);
          d.setHours(0,0,0,0);
          
          const isCurrentMonth = d.getMonth() === currentMonth;
          const isToday = d.getTime() === new Date().setHours(0,0,0,0);
          
          const daySessions = sessions.filter(s => {
              const sDate = new Date(s.timestamp);
              sDate.setHours(0,0,0,0);
              return sDate.getTime() === d.getTime();
          });

          const totalMinutes = daySessions.reduce((acc, s) => acc + s.durationMinutes, 0);
          
          days.push({
              date: d,
              dayOfMonth: d.getDate(),
              isCurrentMonth,
              isToday,
              minutes: totalMinutes,
              hasActivity: totalMinutes > 0
          });
      }

      // Streak Calculation
      // 1. Get all unique dates with activity, sorted descending
      const uniqueActiveDates = Array.from(new Set(sessions.map(s => {
          const d = new Date(s.timestamp);
          d.setHours(0,0,0,0);
          return d.getTime();
      }))).sort((a,b) => b - a);

      let currentStreak = 0;
      if (uniqueActiveDates.length > 0) {
          const todayTime = new Date().setHours(0,0,0,0);
          const yesterdayTime = todayTime - 86400000;
          
          let lastActive = uniqueActiveDates[0];
          
          // If most recent activity is today or yesterday, streak is alive
          if (lastActive === todayTime || lastActive === yesterdayTime) {
              currentStreak = 1;
              let expectedPrev = lastActive - 86400000;
              
              for (let i = 1; i < uniqueActiveDates.length; i++) {
                  if (uniqueActiveDates[i] === expectedPrev) {
                      currentStreak++;
                      expectedPrev -= 86400000;
                  } else {
                      break;
                  }
              }
          }
      }

      // Easter Egg Logic
      let egg = null;
      if (currentStreak >= 3) egg = { icon: '🔥', message: "Heating up!" };
      if (currentStreak >= 7) egg = { icon: '🚀', message: "Unstoppable!" };
      if (currentStreak >= 14) egg = { icon: '💎', message: "Diamond Focus!" };
      if (currentStreak >= 30) egg = { icon: '👑', message: "Godlike!" };
      if (currentStreak >= 100) egg = { icon: '👽', message: "Universal!" };

      return { calendarData: days, streak: currentStreak, easterEgg: egg };
  }, [sessions, viewingDate]);
  
  // --- Focus Distribution Data ---
  const distributionData = useMemo(() => {
      const map: Record<string, number> = {};
      sessions.forEach(s => {
          if(!map[s.subjectId]) map[s.subjectId] = 0;
          map[s.subjectId] += s.durationMinutes;
      });

      const total = Object.values(map).reduce((a, b) => a + b, 0);

      return Object.keys(map).map(subId => {
          const sub = subjects.find(s => s.id === subId);
          const val = map[subId];
          return {
              name: sub?.name || (subId === 'revision' ? 'Revision' : 'Unknown'),
              value: val,
              percentage: total > 0 ? Math.round((val / total) * 100) : 0,
              color: sub?.color || (subId === 'revision' ? '#f59e0b' : '#64748b')
          };
      }).sort((a,b) => b.value - a.value);
  }, [sessions, subjects]);

  // --- Subject Speeds Data ---
  const subjectSpeeds = useMemo(() => {
      return subjects.map(sub => {
          const subSessions = sessions.filter(s => s.subjectId === sub.id && !s.isRevisionSession);
          const totalUnits = subSessions.reduce((acc, s) => acc + (s.unitsCompleted || 0), 0);
          const totalMinutes = subSessions.reduce((acc, s) => acc + s.durationMinutes, 0);
          
          const speed = totalMinutes > 0 ? (totalUnits / totalMinutes) * 60 : 0;
          
          return {
              id: sub.id,
              name: sub.name,
              color: sub.color,
              speed: Math.round(speed * 10) / 10,
              totalUnits
          };
      }).filter(s => s.speed > 0).sort((a,b) => b.speed - a.speed);
  }, [sessions, subjects]);

  // --- Timeline Data Grouping ---
  const groupedSessions = useMemo(() => {
      const groups: Record<string, FocusSession[]> = {};
      const sorted = [...sessions].sort((a,b) => b.timestamp - a.timestamp);
      
      const today = new Date().toDateString();
      const yesterday = new Date();
      yesterday.setDate(yesterday.getDate() - 1);
      const yesterdayStr = yesterday.toDateString();

      sorted.forEach(s => {
          const d = new Date(s.timestamp).toDateString();
          let label = d;
          if (d === today) label = 'Today';
          else if (d === yesterdayStr) label = 'Yesterday';
          
          if (!groups[label]) groups[label] = [];
          groups[label].push(s);
      });
      return groups;
  }, [sessions]);

  const formatTimeRange = (startTime: number, duration: number, endTime?: number) => {
      const start = new Date(startTime);
      const end = endTime ? new Date(endTime) : new Date(startTime + duration * 60000);
      const format = (d: Date) => d.toLocaleTimeString([], { hour: 'numeric', minute: '2-digit' });
      return `${format(start)} - ${format(end)}`;
  }

  return (
    <div className="min-h-screen bg-slate-950 pb-24 animate-in fade-in duration-300">
        
        {/* Header - M3 Small Top App Bar */}
        <div className="sticky top-0 z-30 bg-slate-950/80 backdrop-blur-xl border-b border-slate-800/50">
            <div className="max-w-2xl mx-auto px-4 h-16 flex items-center justify-between">
                <div className="flex items-center gap-4">
                    <h1 className="text-[22px] font-normal text-slate-100">Statistics</h1>
                </div>
                <div className="flex gap-1">
                    <input 
                        type="file" 
                        ref={fileInputRef} 
                        onChange={handleFileChange} 
                        className="hidden" 
                        accept=".json"
                    />
                    <button onClick={() => setShowBackupModal(true)} className="p-3 text-slate-400 hover:text-indigo-300 hover:bg-slate-800 rounded-full transition-colors" title="Backup & Restore"><Download className="w-6 h-6 stroke-[1.5]"/></button>
                    <button onClick={() => setShowCloudModal(true)} className="p-3 text-slate-400 hover:text-indigo-300 hover:bg-slate-800 rounded-full transition-colors"><Cloud className="w-6 h-6 stroke-[1.5]"/></button>
                    <button onClick={handleOpenCreateModal} className="p-3 text-slate-400 hover:text-indigo-300 hover:bg-slate-800 rounded-full transition-colors"><Plus className="w-6 h-6 stroke-[1.5]"/></button>
                    {/* Removed Profile Button */}
                    <button onClick={() => setShowSettings(true)} className="p-3 text-slate-400 hover:text-indigo-300 hover:bg-slate-800 rounded-full transition-colors"><Settings className="w-6 h-6 stroke-[1.5]"/></button>
                </div>
            </div>
            {/* M3 Tabs */}
            <div className="max-w-2xl mx-auto flex w-full">
                <button onClick={() => setActiveTab('overview')} className="flex-1 relative py-3 group">
                    <div className={`flex flex-col items-center gap-1 ${activeTab === 'overview' ? 'text-indigo-300' : 'text-slate-400 group-hover:text-slate-200'}`}>
                        <span className="text-sm font-medium tracking-wide">Overview</span>
                        {activeTab === 'overview' && <div className="absolute bottom-0 w-12 h-[3px] bg-indigo-300 rounded-t-full" />}
                    </div>
                </button>
                <button onClick={() => setActiveTab('timeline')} className="flex-1 relative py-3 group">
                     <div className={`flex flex-col items-center gap-1 ${activeTab === 'timeline' ? 'text-indigo-300' : 'text-slate-400 group-hover:text-slate-200'}`}>
                        <span className="text-sm font-medium tracking-wide">Timeline</span>
                        {activeTab === 'timeline' && <div className="absolute bottom-0 w-12 h-[3px] bg-indigo-300 rounded-t-full" />}
                    </div>
                </button>
            </div>
        </div>

        <div className="max-w-2xl mx-auto px-4 py-6 space-y-6">
            
            {activeTab === 'overview' && (
                <div className="space-y-6 animate-in slide-in-from-left-4 duration-300">

                    {/* Activity Index Card */}
                    <div className={`rounded-[28px] p-6 relative overflow-hidden transition-all duration-500 ${
                        activityIndexData.isTopper 
                        ? 'bg-slate-900 border border-yellow-500/50 shadow-[0_0_40px_-10px_rgba(234,179,8,0.3)]' 
                        : 'bg-slate-900 border border-white/5'
                    }`}>
                        <div className="flex justify-between items-start mb-4 relative z-10">
                            <h2 className="text-lg font-normal text-slate-200 flex items-center gap-2">
                                Activity Index 
                                {activityIndexData.isTopper ? (
                                    <span className="text-[10px] font-bold bg-gradient-to-r from-yellow-400 to-orange-500 text-black px-2 py-0.5 rounded-full uppercase tracking-wider shadow-lg shadow-yellow-500/20 animate-pulse">Topper Mode</span>
                                ) : (
                                    <span className="text-xs font-bold bg-slate-800 text-slate-400 px-2 py-0.5 rounded-full uppercase">Beta</span>
                                )}
                            </h2>
                            <button onClick={() => setShowSettings(true)} className="text-xs text-indigo-400 hover:text-indigo-300 font-medium">Goal: {topperBase}h</button>
                        </div>
                        
                        <div className="flex flex-col items-center justify-center relative h-40 z-10">
                             <ResponsiveContainer width="100%" height="100%">
                                <PieChart>
                                    <Pie data={activityIndexData.data} cx="50%" cy="100%" startAngle={180} endAngle={0} innerRadius={80} outerRadius={110} paddingAngle={0} dataKey="value" stroke="none">
                                        <Cell fill={activityIndexData.color} />
                                        <Cell fill="#1e293b" />
                                    </Pie>
                                </PieChart>
                             </ResponsiveContainer>
                             <div className="absolute bottom-0 flex flex-col items-center">
                                 {activityIndexData.isTopper ? (
                                     <div className="relative">
                                         <div className="absolute inset-0 bg-yellow-500 blur-xl opacity-40 animate-pulse" />
                                         <Zap className="w-8 h-8 mb-2 relative z-10 text-yellow-400 drop-shadow-[0_0_8px_rgba(234,179,8,1)]" fill="currentColor" />
                                     </div>
                                 ) : (
                                     <Zap className="w-8 h-8 mb-2" style={{fill: activityIndexData.color, color: activityIndexData.color}} />
                                 )}
                                 <span className={`text-3xl font-medium ${activityIndexData.isTopper ? 'text-transparent bg-clip-text bg-gradient-to-b from-yellow-200 to-yellow-500 drop-shadow-sm' : 'text-white'}`}>
                                    {activityIndexData.pct}%
                                 </span>
                                 <span className="text-xs text-slate-500 uppercase tracking-widest font-medium">Weekly Weighted</span>
                                 {activityIndexData.percentageDiff !== 0 && (
                                     <div className="flex items-center gap-1 mt-1 bg-slate-800/50 px-2 py-0.5 rounded-full backdrop-blur-sm border border-white/5">
                                         {activityIndexData.percentageDiff > 0 ? <TrendingUp className="w-3 h-3 text-emerald-400" /> : <TrendingDown className="w-3 h-3 text-red-400" />}
                                         <span className={`text-[10px] font-bold ${activityIndexData.percentageDiff > 0 ? 'text-emerald-400' : 'text-red-400'}`}>
                                             {Math.abs(activityIndexData.percentageDiff)}%
                                         </span>
                                     </div>
                                 )}
                             </div>
                        </div>
                        <p className="text-center text-sm text-slate-400 mt-4 relative z-10 h-5">
                            {activityIndexData.avgHours} hrs/day avg (x{activityIndexData.efficiency} eff).
                            {activityIndexData.pct < 40 ? " Let's pick up the pace!" : activityIndexData.pct < 80 ? " Steady progress." : " Excellent consistency!"}
                        </p>
                    </div>

                    {/* --- Summary Grid --- */}
                    {/* ... (rest of summary grid) ... */}
                    <div className="grid grid-cols-2 gap-4">
                        {/* Today Card */}
                        <div className="bg-slate-900 p-5 rounded-[24px] border border-slate-800 relative group overflow-hidden">
                             <div className="flex justify-between items-start mb-4 relative z-10">
                                 <span className="text-slate-400 font-medium text-sm">Today</span>
                                 <div className="w-8 h-8 rounded-full bg-blue-500/10 flex items-center justify-center border border-blue-500/20 text-blue-400">
                                     <Clock className="w-4 h-4" />
                                 </div>
                             </div>
                             <div className="flex items-baseline gap-1 relative z-10">
                                <span className="text-3xl font-semibold text-slate-50">{todayHours}</span>
                                <span className="text-sm font-medium text-slate-500">hrs</span>
                             </div>
                        </div>

                        {/* This Week Card */}
                        <div className="bg-slate-900 p-5 rounded-[24px] border border-slate-800 relative group overflow-hidden">
                             <div className="flex justify-between items-start mb-4 relative z-10">
                                 <span className="text-slate-400 font-medium text-sm">This Week</span>
                                 <div className="w-8 h-8 rounded-full bg-emerald-500/10 flex items-center justify-center border border-emerald-500/20 text-emerald-400">
                                     <TrendingUp className="w-4 h-4" />
                                 </div>
                             </div>
                             <div className="flex items-baseline gap-1 relative z-10">
                                <span className="text-3xl font-semibold text-slate-50">{weekHours}</span>
                                <span className="text-sm font-medium text-slate-500">hrs</span>
                             </div>
                        </div>

                        {/* Total Focus Card */}
                        <div className="bg-slate-900 p-5 rounded-[24px] border border-slate-800 relative group overflow-hidden">
                             <div className="flex justify-between items-start mb-4 relative z-10">
                                 <span className="text-slate-400 font-medium text-sm">Total Time</span>
                                 <div className="w-8 h-8 rounded-full bg-indigo-500/10 flex items-center justify-center border border-indigo-500/20 text-indigo-400">
                                     <Layers className="w-4 h-4" />
                                 </div>
                             </div>
                             <div className="flex items-baseline gap-1 relative z-10">
                                <span className="text-3xl font-semibold text-slate-50">{totalHours}</span>
                                <span className="text-sm font-medium text-slate-500">hrs</span>
                             </div>
                        </div>

                         {/* Retention Card */}
                        <div className="bg-slate-900 p-5 rounded-[24px] border border-slate-800 relative group overflow-hidden">
                             <div className="flex justify-between items-start mb-4 relative z-10">
                                 <span className="text-slate-400 font-medium text-sm">Retention</span>
                                 <div className="w-8 h-8 rounded-full bg-orange-500/10 flex items-center justify-center border border-orange-500/20 text-orange-400">
                                     <BrainCircuit className="w-4 h-4" />
                                 </div>
                             </div>
                             <div className="flex items-baseline gap-2 relative z-10">
                                <span className={`text-3xl font-semibold text-white`}>{retentionData.level}</span>
                                <span className={`text-sm font-medium text-slate-500`}>{retentionData.rate}%</span>
                             </div>
                        </div>
                    </div>

                    {/* Activity History Card (Moved Below Summary) */}
                    <div className="bg-slate-900 rounded-[24px] p-6 border border-white/5">
                        <div className="flex justify-between items-center mb-6">
                            <h2 className="text-lg font-normal text-slate-200">Activity History</h2>
                            <button onClick={() => setShowFullHistory(true)} className="p-2 text-slate-500 hover:text-white hover:bg-slate-800 rounded-lg transition-colors">
                                <Maximize className="w-5 h-5" />
                            </button>
                        </div>
                        <div className="h-48 w-full">
                            <ResponsiveContainer width="100%" height="100%">
                                <AreaChart data={historyData}>
                                    <defs>
                                        <linearGradient id="colorHistory" x1="0" y1="0" x2="0" y2="1">
                                            <stop offset="5%" stopColor="#818cf8" stopOpacity={0.2}/>
                                            <stop offset="95%" stopColor="#818cf8" stopOpacity={0}/>
                                        </linearGradient>
                                    </defs>
                                    <CartesianGrid vertical={false} stroke="#1e293b" strokeDasharray="3 3" />
                                    <XAxis dataKey="name" axisLine={false} tickLine={false} tick={{fill: '#64748b', fontSize: 12}} dy={10} />
                                    <YAxis hide />
                                    <Tooltip 
                                        contentStyle={{backgroundColor: '#0f172a', borderColor: '#1e293b', borderRadius: '12px', padding: '8px 12px'}}
                                        itemStyle={{color: '#818cf8'}}
                                        labelStyle={{color: '#94a3b8', marginBottom: '4px'}}
                                        cursor={{stroke: '#334155', strokeWidth: 1}}
                                    />
                                    <Area type="monotone" dataKey="hours" stroke="#818cf8" strokeWidth={3} fillOpacity={1} fill="url(#colorHistory)" />
                                </AreaChart>
                            </ResponsiveContainer>
                        </div>
                    </div>

                    {/* Consistency (Calendar) */}
                    <div 
                        className="bg-slate-900 rounded-[24px] p-6 border border-white/5 relative select-none"
                        onTouchStart={handleCalendarPressStart}
                        onTouchEnd={handleCalendarPressEnd}
                        onMouseDown={handleCalendarPressStart}
                        onMouseUp={handleCalendarPressEnd}
                        onMouseLeave={handleCalendarPressEnd}
                    >
                        <div className="flex justify-between items-start mb-6">
                             <div className="flex flex-col gap-2">
                                 <h2 className="text-lg font-normal text-slate-200">Focus history calendar</h2>
                                 {showMonthNav && (
                                     <div className="flex items-center gap-3 animate-in fade-in slide-in-from-left-2">
                                         <button 
                                             onClick={handlePrevMonth} 
                                             disabled={!canGoPrev}
                                             className="p-1.5 rounded-lg bg-slate-800 text-slate-400 hover:text-white hover:bg-slate-700 disabled:opacity-30 disabled:cursor-not-allowed transition-colors"
                                         >
                                             <ChevronDown className="w-4 h-4 rotate-90" />
                                         </button>
                                         <span className="text-sm font-medium text-slate-300 min-w-[100px] text-center">
                                             {viewingDate.toLocaleString('default', { month: 'long', year: 'numeric' })}
                                         </span>
                                         <button 
                                             onClick={handleNextMonth} 
                                             disabled={!canGoNext}
                                             className="p-1.5 rounded-lg bg-slate-800 text-slate-400 hover:text-white hover:bg-slate-700 disabled:opacity-30 disabled:cursor-not-allowed transition-colors"
                                         >
                                             <ChevronDown className="w-4 h-4 -rotate-90" />
                                         </button>
                                     </div>
                                 )}
                             </div>
                             {/* Streak Badge */}
                             <div className="flex flex-col items-end">
                                 <div className="flex items-center gap-2 bg-slate-800/50 px-3 py-1.5 rounded-full border border-white/5">
                                     <span className="text-xl">{easterEgg ? easterEgg.icon : '🔥'}</span>
                                     <span className="text-sm font-bold text-slate-200">{streak} Day Streak</span>
                                 </div>
                                 {easterEgg && <span className="text-[10px] font-bold text-indigo-400 mt-1 uppercase tracking-wider animate-pulse">{easterEgg.message}</span>}
                             </div>
                        </div>

                        {/* Calendar Grid */}
                        <div className="w-full">
                            {/* Weekday Headers */}
                            <div className="grid grid-cols-7 mb-2">
                                {['Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat', 'Sun'].map(day => (
                                    <div key={day} className="text-center text-[10px] font-bold text-slate-600 uppercase tracking-wider">
                                        {day}
                                    </div>
                                ))}
                            </div>
                            
                            {/* Days */}
                            <div className="grid grid-cols-7 gap-2">
                                {calendarData.map((day, index) => {
                                    let activityClass = '';
                                    if (day.hasActivity) {
                                        if (day.minutes >= 420) {
                                            activityClass = 'bg-emerald-400 text-emerald-950 border border-emerald-300 shadow-[0_0_16px_-2px_rgba(52,211,153,0.6)] font-bold';
                                        } else if (day.minutes >= 300) {
                                            activityClass = 'bg-emerald-500/80 text-emerald-100 border border-emerald-400/80 shadow-[0_0_14px_-2px_rgba(16,185,129,0.5)]';
                                        } else if (day.minutes >= 180) {
                                            activityClass = 'bg-emerald-500/60 text-emerald-100 border border-emerald-400/60 shadow-[0_0_12px_-2px_rgba(16,185,129,0.4)]';
                                        } else if (day.minutes >= 120) {
                                            activityClass = 'bg-emerald-500/40 text-emerald-200 border border-emerald-400/50 shadow-[0_0_10px_-2px_rgba(16,185,129,0.3)]';
                                        } else if (day.minutes >= 60) {
                                            activityClass = 'bg-emerald-600/40 text-emerald-300 border border-emerald-500/40 shadow-[0_0_8px_-2px_rgba(16,185,129,0.2)]';
                                        } else if (day.minutes >= 30) {
                                            activityClass = 'bg-emerald-800/50 text-emerald-400 border border-emerald-700/50';
                                        } else {
                                            activityClass = 'bg-emerald-950/60 text-emerald-500 border border-emerald-900/50';
                                        }
                                    } else {
                                        activityClass = day.isCurrentMonth 
                                            ? 'bg-slate-800/30 text-slate-400 hover:bg-slate-800' 
                                            : 'bg-transparent text-slate-700';
                                    }

                                    return (
                                        <div 
                                            key={index}
                                            className={`aspect-square rounded-xl flex items-center justify-center text-sm font-medium transition-all duration-300 relative group
                                                ${activityClass}
                                                ${day.isToday ? 'ring-1 ring-indigo-500 ring-offset-2 ring-offset-slate-900' : ''}
                                            `}
                                        >
                                            {day.dayOfMonth}
                                            
                                            {/* Tooltip */}
                                            {day.hasActivity && (
                                                 <div className="absolute bottom-full mb-2 px-2 py-1 bg-slate-800 text-white text-xs rounded-lg opacity-0 group-hover:opacity-100 transition-opacity pointer-events-none whitespace-nowrap z-10 border border-slate-700 shadow-xl">
                                                     {Math.round(day.minutes)} mins
                                                 </div>
                                            )}
                                        </div>
                                    );
                                })}
                            </div>
                        </div>
                    </div>

                    {/* Productive Hours */}
                    <div className="bg-slate-900 rounded-[24px] p-6 border border-white/5 relative overflow-hidden">
                        <div className="flex justify-between items-end mb-6">
                            <div>
                                <h2 className="text-lg font-normal text-slate-200">Productive Hours</h2>
                                 {peakHourInsight ? (
                                    <p className="text-xs text-emerald-400 font-medium mt-1 flex items-center gap-1.5">
                                        <Zap className="w-3 h-3 fill-current" /> Peak activity at {peakHourInsight.label} ({peakHourInsight.hours}h)
                                    </p>
                                ) : (
                                    <p className="text-xs text-slate-500 mt-1">No data yet</p>
                                )}
                            </div>
                        </div>
                        <div className="h-48 w-full">
                            <ResponsiveContainer width="100%" height="100%">
                                <BarChart data={productiveHoursData} barGap={2} barCategoryGap="15%">
                                    <defs>
                                        <linearGradient id="barGradient" x1="0" y1="0" x2="0" y2="1">
                                            <stop offset="0%" stopColor="#34d399" stopOpacity={1} />
                                            <stop offset="100%" stopColor="#059669" stopOpacity={0.8} />
                                        </linearGradient>
                                         <linearGradient id="barGradientInactive" x1="0" y1="0" x2="0" y2="1">
                                            <stop offset="0%" stopColor="#334155" stopOpacity={0.5} />
                                            <stop offset="100%" stopColor="#1e293b" stopOpacity={0.3} />
                                        </linearGradient>
                                    </defs>
                                    <Tooltip 
                                        cursor={{fill: 'rgba(255,255,255,0.02)', radius: 4}}
                                        contentStyle={{backgroundColor: '#0f172a', borderColor: '#334155', borderRadius: '16px', padding: '8px 16px', boxShadow: '0 10px 15px -3px rgba(0, 0, 0, 0.5)'}}
                                        labelStyle={{color: '#94a3b8', fontSize: '11px', fontWeight: 600, textTransform: 'uppercase'}}
                                        itemStyle={{color: '#34d399', fontSize: '13px', fontWeight: 500}}
                                        formatter={(val: number) => [`${val} hrs`, 'Focused']}
                                    />
                                    <Bar dataKey="hours" radius={[6, 6, 6, 6]}>
                                        {productiveHoursData.map((entry, index) => (
                                            <Cell 
                                                key={`cell-${index}`} 
                                                fill={entry.hours > 0 ? 'url(#barGradient)' : 'url(#barGradientInactive)'} 
                                                className="transition-all duration-300 hover:opacity-100"
                                                stroke={entry.hours > 0 ? "rgba(52, 211, 153, 0.2)" : "transparent"}
                                                strokeWidth={1}
                                            />
                                        ))}
                                    </Bar>
                                    <XAxis dataKey="label" axisLine={false} tickLine={false} tick={{fill: '#64748b', fontSize: 10, fontWeight: 500}} interval={3} dy={12} />
                                </BarChart>
                            </ResponsiveContainer>
                        </div>
                    </div>

                    {/* Focus Distribution */}
                    <div className="bg-slate-900 rounded-[24px] p-6 border border-white/5">
                        <div className="flex justify-between items-center mb-6">
                             <h2 className="text-lg font-normal text-slate-200">Focus Distribution</h2>
                             <span className="text-xs font-medium text-slate-500 uppercase tracking-wider">{new Date().toLocaleString('default', { month: 'short' })}</span>
                        </div>
                        <div className="flex items-center justify-center h-64">
                            <ResponsiveContainer width="100%" height="100%">
                                <PieChart>
                                    <Pie data={distributionData} cx="50%" cy="50%" innerRadius={60} outerRadius={80} paddingAngle={5} dataKey="value" stroke="none">
                                        {distributionData.map((entry, index) => <Cell key={`cell-${index}`} fill={entry.color} />)}
                                    </Pie>
                                    <Tooltip contentStyle={{backgroundColor: '#0f172a', borderColor: '#334155', borderRadius: '12px'}} itemStyle={{color: '#fff'}} formatter={(val: number) => `${val}m`} />
                                </PieChart>
                            </ResponsiveContainer>
                        </div>
                        <div className="flex flex-wrap gap-4 justify-center mt-4">
                            {distributionData.map((item, index) => (
                                <div key={index} className="flex items-center gap-2">
                                    <div className="w-3 h-3 rounded-full" style={{backgroundColor: item.color}} />
                                    <span className="text-xs text-slate-400">{item.name} ({item.percentage}%)</span>
                                </div>
                            ))}
                        </div>
                    </div>

                    {/* Average Pace - With Explicit Revision Exclusion Note */}
                    <div className="bg-slate-900 rounded-[24px] p-6 border border-white/5 relative overflow-hidden">
                        <div className="flex justify-between items-center mb-6">
                            <h2 className="text-lg font-normal text-slate-200">Average Pace</h2>
                            <Zap className="w-5 h-5 text-indigo-400" />
                        </div>
                        <div className="space-y-3">
                            {subjectSpeeds.map((sub, index) => {
                                const maxSpeed = Math.max(...subjectSpeeds.map(s => s.speed));
                                const percentage = maxSpeed > 0 ? (sub.speed / maxSpeed) * 100 : 0;
                                const isTurbo = sub.speed >= 10;
                                return (
                                    <div 
                                        key={sub.id} 
                                        className={`relative p-4 rounded-2xl border overflow-hidden group transition-all duration-500 animate-in slide-in-from-bottom-2 fade-in ${
                                            isTurbo 
                                            ? 'bg-slate-900 border-cyan-400/50 shadow-[0_0_30px_-5px_rgba(34,211,238,0.4)]' 
                                            : 'bg-slate-950/30 border-slate-800/50 hover:bg-slate-800/50'
                                        }`}
                                        style={{ animationDelay: `${index * 100}ms`, animationFillMode: 'backwards' }}
                                    >
                                        {isTurbo && (
                                            <div className="absolute inset-0 pointer-events-none">
                                                <div className="absolute inset-0 bg-gradient-to-r from-cyan-500/10 to-transparent" />
                                                <div className="absolute top-1/2 right-10 w-1 h-1 bg-cyan-300 rounded-full animate-ping duration-[2s]" />
                                                <div className="absolute bottom-2 left-1/4 w-1 h-1 bg-blue-400 rounded-full animate-ping delay-300 duration-[3s]" />
                                            </div>
                                        )}
                                        <div 
                                            className="absolute bottom-0 left-0 h-1 bg-gradient-to-r from-transparent to-current opacity-30 transition-all duration-1000 ease-out"
                                            style={{ width: `${percentage}%`, color: sub.color }}
                                        />
                                        <div className="flex items-center justify-between relative z-10">
                                            <div className="flex items-center gap-4">
                                                <div 
                                                    className="w-10 h-10 rounded-full flex items-center justify-center text-white font-bold text-sm shadow-lg"
                                                    style={{ backgroundColor: sub.color, boxShadow: `0 0 15px ${sub.color}40` }}
                                                >
                                                    {sub.name.charAt(0)}
                                                </div>
                                                <div>
                                                    <div className="text-sm font-medium text-slate-200 group-hover:text-white transition-colors">{sub.name}</div>
                                                    <div className="text-xs text-slate-500 flex items-center gap-1">
                                                        <span>{sub.totalUnits} units</span>
                                                        <span className="w-1 h-1 rounded-full bg-slate-700"/>
                                                        <span className={`${isTurbo ? 'text-cyan-400 font-bold flex items-center gap-1' : 'text-indigo-400/80'}`}>
                                                            {isTurbo ? (<><Zap className="w-3 h-3 fill-cyan-400 animate-pulse" /> TURBO</>) : (percentage >= 80 ? 'Fast' : percentage >= 40 ? 'Steady' : 'Slow')}
                                                        </span>
                                                    </div>
                                                </div>
                                            </div>
                                            <div className="text-right">
                                                <div className={`text-xl font-light tabular-nums tracking-tight group-hover:scale-105 transition-transform origin-right ${isTurbo ? 'text-cyan-100 drop-shadow-[0_0_8px_rgba(34,211,238,0.5)]' : 'text-slate-100'}`}>{sub.speed}</div>
                                                <div className="text-[10px] font-bold uppercase text-slate-600 tracking-wider">Units/Hr</div>
                                            </div>
                                        </div>
                                    </div>
                                );
                            })}
                        </div>
                    </div>
                </div>
            )}
            
            {/* Timeline Tab */}
            {activeTab === 'timeline' && (
                <div className="space-y-6 animate-in slide-in-from-right-4 duration-300">
                    {Object.keys(groupedSessions).length === 0 ? (
                        <div className="text-center py-20 text-slate-500">
                            <div className="bg-slate-900 w-16 h-16 rounded-full flex items-center justify-center mx-auto mb-4 border border-slate-800">
                                <Clock className="w-8 h-8 opacity-40" />
                            </div>
                            <p className="font-medium">No activity yet.</p>
                        </div>
                    ) : (
                        Object.entries(groupedSessions).map(([dateLabel, groupSessions]) => (
                            <div key={dateLabel} className="space-y-3">
                                <div className="sticky top-20 z-10">
                                     <span className="px-3 py-1 bg-slate-800/80 backdrop-blur-md rounded-full text-xs font-bold text-slate-300 border border-slate-700">{dateLabel}</span>
                                </div>
                                {(groupSessions as FocusSession[]).map(session => {
                                    const sub = subjects.find(s => s.id === session.subjectId);
                                    const task = sub?.tasks.find(t => t.id === session.taskId);
                                    return (
                                        <div key={session.id} className="flex items-center justify-between p-4 bg-slate-900/60 rounded-[20px] border border-slate-800/50 hover:bg-slate-900 hover:border-slate-700 transition-all group">
                                            <div className="flex items-center gap-4">
                                                <div className="w-10 h-10 rounded-full flex items-center justify-center shrink-0 bg-slate-800/50">
                                                    {session.isRevisionSession ? <Activity className="w-5 h-5 text-amber-500" /> : <div className="w-3 h-3 rounded-full" style={{backgroundColor: sub?.color || '#cbd5e1'}} />}
                                                </div>
                                                <div>
                                                    <div className="text-sm font-medium text-slate-200">{session.isRevisionSession ? 'Revision Session' : (sub?.name || 'Unknown Subject')}</div>
                                                    <div className="text-xs text-slate-500">{session.isRevisionSession ? 'Review' : (task?.name || 'Task deleted')}</div>
                                                    <div className="text-[10px] text-slate-500 mt-1 flex items-center gap-1"><Clock className="w-3 h-3" />{formatTimeRange(session.timestamp, session.durationMinutes, session.endTime)}</div>
                                                </div>
                                            </div>
                                            <div className="flex flex-col items-end">
                                                 <span className="text-sm font-bold text-emerald-400">+{session.durationMinutes}m</span>
                                                 {session.unitsCompleted > 0 && <span className="text-[10px] text-slate-400 font-medium">{session.unitsCompleted} units</span>}
                                                 <div className="flex gap-2 mt-2 opacity-0 group-hover:opacity-100 transition-opacity">
                                                     <button onClick={() => handleOpenEditModal(session)} className="p-1.5 text-slate-500 hover:text-indigo-400 hover:bg-slate-800 rounded-lg transition-colors"><Pencil className="w-3.5 h-3.5" /></button>
                                                     <button onClick={() => onDeleteSession(session.id)} className="p-1.5 text-slate-500 hover:text-red-400 hover:bg-slate-800 rounded-lg transition-colors"><Trash2 className="w-3.5 h-3.5" /></button>
                                                 </div>
                                            </div>
                                        </div>
                                    );
                                })}
                            </div>
                        ))
                    )}
                </div>
            )}
        </div>

        {/* --- Log/Edit Modal --- */}
        {showLogModal && (
            <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/60 backdrop-blur-sm animate-in fade-in">
                 <div className="bg-slate-900 p-6 rounded-[28px] w-full max-w-sm border border-slate-800 shadow-2xl max-h-[90vh] overflow-y-auto">
                    <h3 className="text-xl font-normal text-white mb-6 text-center">{editingSession ? 'Edit Session' : 'Log Session'}</h3>
                    
                    {/* Mode Toggle */}
                    <div className="flex bg-slate-950 p-1 rounded-xl mb-6">
                        <button 
                            onClick={() => setLogMode('focus')}
                            disabled={!!editingSession && editingSession.isRevisionSession}
                            className={`flex-1 py-2 rounded-lg text-xs font-bold uppercase tracking-wide transition-all ${logMode === 'focus' ? 'bg-slate-800 text-white shadow-sm' : 'text-slate-500 hover:text-slate-300 disabled:opacity-30'}`}
                        >
                            Focus
                        </button>
                        <button 
                            onClick={() => setLogMode('revision')}
                            disabled={!!editingSession && !editingSession.isRevisionSession}
                            className={`flex-1 py-2 rounded-lg text-xs font-bold uppercase tracking-wide transition-all ${logMode === 'revision' ? 'bg-amber-900/30 text-amber-400 shadow-sm border border-amber-900/50' : 'text-slate-500 hover:text-slate-300 disabled:opacity-30'}`}
                        >
                            Revision
                        </button>
                    </div>

                    <div className="space-y-4">
                        
                        {/* Common: Date & Time */}
                        <div className="flex gap-3">
                           <div className="flex-1 bg-slate-950 rounded-2xl p-1 border border-slate-800">
                               <label className="text-[10px] font-bold uppercase text-slate-500 pl-3 pt-2 block">Date</label>
                               <input type="date" value={logDate} onChange={(e) => setLogDate(e.target.value)} className="w-full bg-transparent px-3 pb-2 pt-1 text-sm text-white outline-none" />
                           </div>
                           <div className="flex-1 bg-slate-950 rounded-2xl p-1 border border-slate-800">
                               <label className="text-[10px] font-bold uppercase text-slate-500 pl-3 pt-2 block">End Time</label>
                               <input type="time" value={logTime} onChange={(e) => setLogTime(e.target.value)} className="w-full bg-transparent px-3 pb-2 pt-1 text-sm text-white outline-none" />
                           </div>
                       </div>
                       
                       <div className="bg-slate-950 rounded-2xl p-1 border border-slate-800">
                            <label className="text-[10px] font-bold uppercase text-slate-500 pl-3 pt-2 block">Duration (min)</label>
                            <input type="number" min="1" value={logMinutes} onChange={(e) => setLogMinutes(Number(e.target.value))} className="w-full bg-transparent px-3 pb-2 pt-1 text-sm text-white outline-none" />
                       </div>

                       {/* FOCUS MODE FIELDS */}
                       {logMode === 'focus' && (
                           <>
                               <div className="bg-slate-950 rounded-2xl p-1 border border-slate-800">
                                   <label className="text-[10px] font-bold uppercase text-slate-500 pl-3 pt-2 block">Subject</label>
                                   <select value={logSubjectId} onChange={(e) => {setLogSubjectId(e.target.value); setLogTaskId('');}} className="w-full bg-transparent px-3 pb-2 pt-1 text-sm text-white outline-none">
                                       <option value="">Select Subject</option>
                                       {subjects.map(s => <option key={s.id} value={s.id}>{s.name}</option>)}
                                   </select>
                               </div>

                               <div className="bg-slate-950 rounded-2xl p-1 border border-slate-800">
                                   <label className="text-[10px] font-bold uppercase text-slate-500 pl-3 pt-2 block">Task</label>
                                   <select value={logTaskId} onChange={(e) => setLogTaskId(e.target.value)} disabled={!logSubjectId} className="w-full bg-transparent px-3 pb-2 pt-1 text-sm text-white outline-none disabled:opacity-50">
                                       <option value="">Select Task</option>
                                       {selectedSubject?.tasks.map(t => <option key={t.id} value={t.id}>{t.name}</option>)}
                                   </select>
                               </div>

                               <div className="bg-slate-950 rounded-2xl p-1 border border-slate-800">
                                    <label className="text-[10px] font-bold uppercase text-slate-500 pl-3 pt-2 block">Units ({selectedTask?.unitType || 'Units'})</label>
                                    <input type="number" min="0" value={logUnits} onChange={(e) => setLogUnits(Number(e.target.value))} className="w-full bg-transparent px-3 pb-2 pt-1 text-sm text-white outline-none" />
                               </div>

                               <div className="bg-slate-950 rounded-2xl p-3 border border-slate-800">
                                   <label className="text-[10px] font-bold uppercase text-slate-500 block mb-2 text-center">Difficulty (1-5)</label>
                                   <div className="flex justify-between px-2">
                                       {[1, 2, 3, 4, 5].map((star) => (
                                           <button 
                                           key={star}
                                           onClick={() => setLogDifficulty(star)}
                                           className="focus:outline-none transition-transform active:scale-90"
                                           >
                                               <Star 
                                               className={`w-6 h-6 ${star <= logDifficulty ? 'fill-yellow-400 text-yellow-400' : 'text-slate-700 fill-slate-800'}`} 
                                               />
                                           </button>
                                       ))}
                                   </div>
                               </div>
                           </>
                       )}

                       {/* REVISION MODE FIELDS */}
                       {logMode === 'revision' && (
                           <div className="mt-4">
                                <label className="text-xs font-bold text-slate-400 uppercase tracking-widest block mb-3 border-b border-slate-800 pb-2">
                                    Revised Sessions ({sessionsForChecklist.length})
                                </label>
                                
                                {editingSession ? (
                                    <div className="p-4 text-center text-sm text-slate-500 italic bg-slate-950 rounded-xl border border-slate-800">
                                        Editing checklist not supported. You can only update time/duration.
                                    </div>
                                ) : (
                                    <div className="space-y-2 max-h-48 overflow-y-auto pr-2">
                                        {sessionsForChecklist.length === 0 ? (
                                            <p className="text-center text-sm text-slate-500 italic py-4">No sessions found on {logDate}</p>
                                        ) : (
                                            sessionsForChecklist.map(s => {
                                                const sub = subjects.find(sub => sub.id === s.subjectId);
                                                const task = sub?.tasks.find(t => t.id === s.taskId);
                                                const isChecked = manualRevisedIds.includes(s.id) || s.hasBeenRevised;
                                                
                                                return (
                                                    <button
                                                        key={s.id}
                                                        onClick={() => {
                                                            if (s.hasBeenRevised) return; // Already revised
                                                            if (manualRevisedIds.includes(s.id)) {
                                                                setManualRevisedIds(prev => prev.filter(id => id !== s.id));
                                                            } else {
                                                                setManualRevisedIds(prev => [...prev, s.id]);
                                                            }
                                                        }}
                                                        disabled={!!s.hasBeenRevised}
                                                        className={`w-full flex items-center gap-3 p-3 rounded-xl border transition-all text-left ${
                                                            manualRevisedIds.includes(s.id) 
                                                            ? 'bg-amber-900/20 border-amber-500/50' 
                                                            : s.hasBeenRevised 
                                                                ? 'bg-slate-900 border-slate-800 opacity-50 cursor-not-allowed' 
                                                                : 'bg-slate-950 border-slate-800 hover:bg-slate-900'
                                                        }`}
                                                    >
                                                        <div className={`w-5 h-5 rounded flex items-center justify-center border ${manualRevisedIds.includes(s.id) ? 'bg-amber-500 border-amber-500' : 'border-slate-600'}`}>
                                                            {(manualRevisedIds.includes(s.id) || s.hasBeenRevised) && <CheckSquare className="w-3.5 h-3.5 text-white" />}
                                                        </div>
                                                        <div className="min-w-0">
                                                            <div className="text-sm font-medium text-slate-300 truncate">
                                                                {task?.name || 'Unknown'}
                                                            </div>
                                                            <div className="text-xs text-slate-500">
                                                                {sub?.name} • {s.durationMinutes}m {s.hasBeenRevised ? '(Revised)' : ''}
                                                            </div>
                                                        </div>
                                                    </button>
                                                )
                                            })
                                        )}
                                    </div>
                                )}
                           </div>
                       )}

                        <div className="flex justify-end gap-3 mt-4 pt-2 border-t border-slate-800">
                             <button onClick={() => setShowLogModal(false)} className="px-5 py-2.5 text-sm text-slate-400 font-medium hover:bg-slate-800 rounded-full">Cancel</button>
                             <button 
                                onClick={handleLogSubmit} 
                                disabled={logMode === 'focus' && (!logSubjectId || !logTaskId)} 
                                className="px-6 py-2.5 text-sm bg-indigo-600 text-white font-medium rounded-full hover:bg-indigo-500 disabled:opacity-50"
                             >
                                 Save
                             </button>
                        </div>
                    </div>
                </div>
            </div>
        )}
        
        {/* Full History Modal */}
        {showFullHistory && (
            <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/80 backdrop-blur-sm animate-in fade-in">
                <div className="bg-slate-900 p-6 rounded-[28px] w-full max-w-4xl border border-slate-800 shadow-2xl flex flex-col">
                    <div className="flex justify-between items-center mb-6">
                        <h3 className="text-xl font-normal text-white">Full Activity History</h3>
                        <button onClick={() => setShowFullHistory(false)} className="text-slate-500 hover:text-white"><X className="w-6 h-6" /></button>
                    </div>
                    
                    <div className="w-full overflow-x-auto pb-4">
                        <div style={{ minWidth: '100%', width: `${Math.max(100, fullHistoryData.length * 60)}px` }} className="h-64">
                            <ResponsiveContainer width="100%" height="100%">
                                <AreaChart data={fullHistoryData} margin={{ top: 20, right: 20, left: 20, bottom: 0 }}>
                                    <defs>
                                        <linearGradient id="colorHistoryFull" x1="0" y1="0" x2="0" y2="1">
                                            <stop offset="5%" stopColor="#818cf8" stopOpacity={0.2}/>
                                            <stop offset="95%" stopColor="#818cf8" stopOpacity={0}/>
                                        </linearGradient>
                                    </defs>
                                    <CartesianGrid vertical={false} stroke="#1e293b" strokeDasharray="3 3" />
                                    <XAxis 
                                        dataKey="name" 
                                        axisLine={false} 
                                        tickLine={false} 
                                        tick={{fill: '#64748b', fontSize: 10}} 
                                        dy={10} 
                                        interval={0}
                                        minTickGap={10}
                                    />
                                    <YAxis hide={false} axisLine={false} tickLine={false} tick={{fill: '#64748b', fontSize: 10}} width={30} />
                                    <Tooltip 
                                        contentStyle={{backgroundColor: '#0f172a', borderColor: '#1e293b', borderRadius: '12px', padding: '8px 12px'}}
                                        itemStyle={{color: '#818cf8'}}
                                        labelStyle={{color: '#94a3b8', marginBottom: '4px'}}
                                        cursor={{stroke: '#334155', strokeWidth: 1}}
                                    />
                                    <Area type="monotone" dataKey="hours" stroke="#818cf8" strokeWidth={3} fillOpacity={1} fill="url(#colorHistoryFull)" />
                                    
                                    {maxHistoryPoints.length > 0 && (
                                        <ReferenceLine 
                                            y={maxHistoryPoints[0].hours} 
                                            stroke="#eab308" 
                                            strokeDasharray="4 4" 
                                            label={{ value: 'Max', fill: '#eab308', fontSize: 10, position: 'insideBottomRight' }}
                                        />
                                    )}
                                </AreaChart>
                            </ResponsiveContainer>
                        </div>
                    </div>
                </div>
            </div>
        )}

        {/* --- Settings Modal --- */}
        {showSettings && (
             <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/60 backdrop-blur-sm animate-in fade-in">
                 <div className="bg-slate-900 p-6 rounded-[28px] w-full max-w-sm border border-slate-800 shadow-2xl overflow-y-auto max-h-[90vh]">
                     <div className="flex justify-between items-center mb-6">
                        <h3 className="text-xl font-normal text-white">Settings</h3>
                        <button onClick={() => setShowSettings(false)} className="text-slate-500 hover:text-white"><X className="w-6 h-6" /></button>
                     </div>

                     <div className="space-y-6">
                         <div>
                             <label className="text-[10px] font-bold text-slate-500 uppercase tracking-widest block mb-2">Activity Index Goal</label>
                             <div className="flex items-center gap-4">
                                 <input 
                                     type="range" 
                                     min="1" 
                                     max="12" 
                                     step="0.5" 
                                     value={topperBase} 
                                     onChange={(e) => setTopperBase(Number(e.target.value))}
                                     className="flex-1 accent-indigo-500"
                                 />
                                 <span className="text-lg font-bold text-white w-12 text-right">{topperBase}h</span>
                             </div>
                             <p className="text-xs text-slate-500 mt-1">Daily goal for 100% activity score.</p>
                         </div>

                         <div>
                             <label className="text-[10px] font-bold text-slate-500 uppercase tracking-widest block mb-2">Timer Sound</label>
                             <div className="grid grid-cols-2 gap-2">
                                 {['Bell', 'Chime', 'Digital', 'Alarm'].map(sound => (
                                     <button
                                         key={sound}
                                         onClick={() => {
                                             setTimerSound(sound);
                                         }}
                                         className={`py-2 rounded-lg text-xs font-bold uppercase tracking-wide transition-all border ${
                                             timerSound === sound 
                                             ? 'bg-indigo-600 border-indigo-500 text-white' 
                                             : 'bg-slate-950 border-slate-800 text-slate-400 hover:bg-slate-800'
                                         }`}
                                     >
                                         {sound}
                                     </button>
                                 ))}
                             </div>
                         </div>
                         
                         <div>
                            <label className="text-[10px] font-bold text-slate-500 uppercase tracking-widest block mb-2">Reset Subject Progress</label>
                            <div className="p-4 bg-slate-950 rounded-2xl border border-slate-800">
                                <p className="text-xs text-slate-400 mb-4 leading-relaxed">
                                    Reset all task counters to 0 (e.g., 16/16 → 0/16). 
                                    <strong className="text-slate-300 block mt-1">Sessions & history are preserved.</strong>
                                </p>
                                <div className="flex gap-3">
                                    <div className="relative flex-1">
                                        <select 
                                            className="w-full bg-slate-900 border border-slate-700 rounded-xl py-3 pl-4 pr-10 text-sm text-white outline-none focus:border-indigo-500 focus:ring-1 focus:ring-indigo-500 appearance-none transition-all"
                                            value={resetSelectedSubjectId}
                                            onChange={(e) => setResetSelectedSubjectId(e.target.value)}
                                        >
                                            <option value="" disabled>Select a subject...</option>
                                            {subjects.map(s => <option key={s.id} value={s.id}>{s.name}</option>)}
                                        </select>
                                        <div className="absolute right-3 top-1/2 -translate-y-1/2 pointer-events-none text-slate-500">
                                            <ChevronDown className="w-4 h-4" />
                                        </div>
                                    </div>
                                    
                                    <button
                                        onClick={handleResetClick}
                                        disabled={!resetSelectedSubjectId}
                                        className="px-4 py-2 bg-red-500/10 border border-red-500/20 text-red-400 rounded-xl font-medium text-sm hover:bg-red-500/20 disabled:opacity-50 disabled:cursor-not-allowed transition-colors flex items-center justify-center min-w-[80px]"
                                    >
                                        Reset
                                    </button>
                                </div>
                            </div>
                        </div>

                         <div>
                             <label className="text-[10px] font-bold text-slate-500 uppercase tracking-widest block mb-2">Cloud Sync</label>
                             <div className="flex items-center justify-between p-3 bg-slate-950 rounded-xl border border-slate-800">
                                 <span className="text-sm text-slate-300">Auto-sync on startup</span>
                                 <button 
                                    onClick={handleAutoSyncToggle}
                                    className={`w-12 h-6 rounded-full p-1 transition-colors ${autoSync ? 'bg-emerald-500' : 'bg-slate-700'}`}
                                 >
                                     <div className={`w-4 h-4 bg-white rounded-full transition-transform ${autoSync ? 'translate-x-6' : 'translate-x-0'}`} />
                                 </button>
                             </div>
                         </div>
                     </div>
                 </div>
             </div>
        )}

        {/* --- Backup/Export Modal --- */}
        {showBackupModal && (
            <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/60 backdrop-blur-sm animate-in fade-in">
                 <div className="bg-slate-900 p-6 rounded-[28px] w-full max-w-sm border border-slate-800 shadow-2xl">
                     <div className="flex justify-between items-center mb-6">
                        <h3 className="text-xl font-normal text-white">Backup & Restore</h3>
                        <button onClick={() => setShowBackupModal(false)} className="text-slate-500 hover:text-white"><X className="w-6 h-6" /></button>
                     </div>
                     
                     <div className="space-y-3">
                         <button onClick={handleShareFile} className="w-full flex items-center gap-3 p-4 bg-slate-950 border border-slate-800 rounded-2xl hover:bg-slate-800 transition-all group text-left">
                             <div className="w-10 h-10 rounded-full bg-slate-900 flex items-center justify-center border border-slate-800 group-hover:border-slate-700">
                                 <Share2 className="w-5 h-5 text-indigo-400" />
                             </div>
                             <div>
                                 <div className="text-sm font-bold text-slate-200">Share Backup File</div>
                                 <div className="text-xs text-slate-500">Send via AirDrop, Email, etc.</div>
                             </div>
                         </button>

                         <button onClick={handleCopyClipboard} className="w-full flex items-center gap-3 p-4 bg-slate-950 border border-slate-800 rounded-2xl hover:bg-slate-800 transition-all group text-left">
                             <div className="w-10 h-10 rounded-full bg-slate-900 flex items-center justify-center border border-slate-800 group-hover:border-slate-700">
                                 <Copy className="w-5 h-5 text-emerald-400" />
                             </div>
                             <div>
                                 <div className="text-sm font-bold text-slate-200">Copy to Clipboard</div>
                                 <div className="text-xs text-slate-500">Paste into Notes or another app.</div>
                             </div>
                         </button>

                         <button onClick={handleStandardDownload} className="w-full flex items-center gap-3 p-4 bg-slate-950 border border-slate-800 rounded-2xl hover:bg-slate-800 transition-all group text-left">
                             <div className="w-10 h-10 rounded-full bg-slate-900 flex items-center justify-center border border-slate-800 group-hover:border-slate-700">
                                 <Download className="w-5 h-5 text-blue-400" />
                             </div>
                             <div>
                                 <div className="text-sm font-bold text-slate-200">Download JSON</div>
                                 <div className="text-xs text-slate-500">Save file to device.</div>
                             </div>
                         </button>
                         
                         <div className="relative my-4">
                             <div className="absolute inset-0 flex items-center"><div className="w-full border-t border-slate-800"></div></div>
                             <div className="relative flex justify-center text-xs uppercase"><span className="bg-slate-900 px-2 text-slate-500">Or Restore</span></div>
                         </div>

                         <button onClick={() => fileInputRef.current?.click()} className="w-full flex items-center gap-3 p-4 bg-slate-950 border border-slate-800 rounded-2xl hover:bg-slate-800 transition-all group text-left">
                             <div className="w-10 h-10 rounded-full bg-slate-900 flex items-center justify-center border border-slate-800 group-hover:border-slate-700">
                                 <Upload className="w-5 h-5 text-orange-400" />
                             </div>
                             <div>
                                 <div className="text-sm font-bold text-slate-200">Import Backup</div>
                                 <div className="text-xs text-slate-500">Select .json file to restore.</div>
                             </div>
                         </button>
                     </div>
                 </div>
            </div>
        )}

        {/* --- Cloud Sync Modal --- */}
        {showCloudModal && (
            <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/60 backdrop-blur-sm animate-in fade-in">
                <div className="bg-[#1e1e2e] p-0 rounded-[28px] w-full max-w-sm shadow-2xl overflow-hidden ring-1 ring-white/10 font-sans">
                    
                    {/* Header Area */}
                    <div className="px-6 pt-6 pb-4 flex justify-between items-center">
                        <h3 className="text-2xl text-slate-100 font-normal">Cloud Sync</h3>
                        <button 
                            onClick={() => setShowCloudModal(false)} 
                            className="p-2 -mr-2 text-slate-400 hover:text-slate-200 hover:bg-white/10 rounded-full transition-colors"
                        >
                            <X className="w-6 h-6" />
                        </button>
                    </div>

                    <div className="px-6 pb-8">
                        {user ? (
                            <div className="space-y-6">
                                {/* User Card - M3 Card Style */}
                                <div className="bg-indigo-500/10 border border-indigo-500/20 rounded-2xl p-4 flex items-center gap-4">
                                    <div className="w-12 h-12 rounded-full bg-indigo-500 text-white flex items-center justify-center text-xl font-medium shadow-lg">
                                        {user.email?.[0].toUpperCase()}
                                    </div>
                                    <div className="overflow-hidden">
                                        <p className="text-sm font-medium text-indigo-200">Currently signed in as</p>
                                        <p className="text-base text-white font-normal truncate">{user.email}</p>
                                    </div>
                                </div>

                                {/* Status & Last Synced */}
                                <div className="flex flex-col items-center justify-center py-2">
                                     <p className="text-xs font-medium text-slate-500 uppercase tracking-widest mb-1">Last Synchronization</p>
                                     <p className="text-slate-300 font-mono text-sm">{lastSynced}</p>
                                </div>

                                {/* Actions Grid */}
                                <div className="grid grid-cols-2 gap-4">
                                    <button 
                                        onClick={onBackup}
                                        disabled={isLoading}
                                        className="relative overflow-hidden group flex flex-col items-center justify-center gap-3 bg-indigo-600 hover:bg-indigo-500 text-white rounded-[20px] p-6 transition-all shadow-lg active:scale-95 disabled:opacity-50 disabled:active:scale-100"
                                    >
                                        <div className="p-3 bg-white/20 rounded-full">
                                            <Cloud className="w-6 h-6 text-white" />
                                        </div>
                                        <span className="font-medium text-sm">Backup</span>
                                        {isLoading && <div className="absolute inset-0 bg-black/20 flex items-center justify-center"><Loader2 className="w-6 h-6 animate-spin"/></div>}
                                    </button>

                                    <button 
                                        onClick={onRestore}
                                        disabled={isLoading}
                                        className="relative overflow-hidden group flex flex-col items-center justify-center gap-3 bg-slate-800 hover:bg-slate-700 text-slate-200 rounded-[20px] p-6 transition-all shadow-lg active:scale-95 disabled:opacity-50 disabled:active:scale-100 border border-slate-700"
                                    >
                                        <div className="p-3 bg-slate-700 group-hover:bg-slate-600 rounded-full transition-colors">
                                            <Download className="w-6 h-6 text-slate-300 group-hover:text-white" />
                                        </div>
                                        <span className="font-medium text-sm">Restore</span>
                                        {isLoading && <div className="absolute inset-0 bg-black/20 flex items-center justify-center"><Loader2 className="w-6 h-6 animate-spin"/></div>}
                                    </button>
                                </div>

                                {/* Feedback Message */}
                                <div className="min-h-[20px] text-center">
                                    {statusMessage && (
                                        <p className={`text-xs font-medium animate-in fade-in slide-in-from-bottom-1 ${statusMessage.includes('Error') || statusMessage.includes('fail') ? 'text-red-400' : 'text-emerald-400'}`}>
                                            {statusMessage}
                                        </p>
                                    )}
                                </div>

                                {/* Logout */}
                                <button 
                                    onClick={onLogout}
                                    className="w-full py-3 flex items-center justify-center gap-2 text-slate-400 hover:text-red-300 hover:bg-red-500/10 rounded-xl transition-all text-sm font-medium"
                                >
                                    <LogOut className="w-4 h-4" />
                                    Sign Out
                                </button>
                            </div>
                        ) : (
                            <div className="space-y-6">
                                <div className="text-center space-y-2 mb-6">
                                    <div className="w-16 h-16 bg-slate-800 rounded-full flex items-center justify-center mx-auto mb-4 border border-slate-700">
                                        <Cloud className="w-8 h-8 text-indigo-400" />
                                    </div>
                                    <p className="text-slate-400 text-sm px-4">
                                        Sign in to sync your progress across devices and keep your data safe.
                                    </p>
                                </div>

                                <form className="space-y-4">
                                    {/* Material 3 Filled Text Field Analogue */}
                                    <div className="group relative bg-slate-800/50 rounded-t-xl border-b border-slate-600 focus-within:border-indigo-500 focus-within:bg-slate-800 transition-colors">
                                        <label className="absolute left-4 top-2 text-[10px] uppercase font-bold text-slate-500 group-focus-within:text-indigo-400">Email</label>
                                        <input 
                                            type="email" 
                                            required
                                            value={authEmail}
                                            onChange={(e) => setAuthEmail(e.target.value)}
                                            className="w-full bg-transparent px-4 pb-2 pt-6 text-slate-100 outline-none placeholder-transparent"
                                            placeholder="email"
                                        />
                                    </div>

                                    <div className="group relative bg-slate-800/50 rounded-t-xl border-b border-slate-600 focus-within:border-indigo-500 focus-within:bg-slate-800 transition-colors">
                                        <label className="absolute left-4 top-2 text-[10px] uppercase font-bold text-slate-500 group-focus-within:text-indigo-400">Password</label>
                                        <input 
                                            type="password" 
                                            required
                                            value={authPass}
                                            onChange={(e) => setAuthPass(e.target.value)}
                                            className="w-full bg-transparent px-4 pb-2 pt-6 text-slate-100 outline-none placeholder-transparent"
                                            placeholder="password"
                                            minLength={6}
                                        />
                                    </div>

                                    {statusMessage && (
                                        <div className="p-3 rounded-lg bg-red-500/10 border border-red-500/20">
                                            <p className="text-xs text-red-300 text-center">{statusMessage}</p>
                                        </div>
                                    )}

                                    <div className="flex flex-col gap-3 pt-2">
                                        <button 
                                            onClick={onLogin}
                                            disabled={isLoading}
                                            className="w-full py-3.5 bg-indigo-600 hover:bg-indigo-500 text-white font-medium rounded-full shadow-lg shadow-indigo-900/20 transition-all active:scale-[0.98] disabled:opacity-70 flex justify-center items-center gap-2"
                                        >
                                            {isLoading ? <Loader2 className="w-5 h-5 animate-spin"/> : 'Sign In'}
                                        </button>
                                        <button 
                                            onClick={onSignUp}
                                            disabled={isLoading}
                                            className="w-full py-3.5 text-indigo-300 hover:text-white hover:bg-white/5 font-medium rounded-full transition-all active:scale-[0.98] disabled:opacity-50"
                                        >
                                            Create Account
                                        </button>
                                    </div>
                                </form>
                            </div>
                        )}
                    </div>
                </div>
            </div>
        )}

    </div>
  );
};

export default Statistics;
