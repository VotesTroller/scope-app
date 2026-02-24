
import React, { useState, useEffect, useRef, useMemo } from 'react';
import { Subject, Task, GeminiTaskSuggestion, UnitType, FocusSession } from './types';
import SubjectCard from './components/SubjectCard';
import TaskItem from './components/TaskItem';
import ColorPicker from './components/ColorPicker';
import FocusMode from './components/FocusMode';
import Statistics from './components/Statistics';
import Profile from './components/Profile';
import Sidebar from './components/Sidebar';
import BrandLogo from './components/BrandLogo';
import TermsOfService from './components/TermsOfService';
import { Plus, ArrowLeft, LayoutGrid, Layers, Trash2, X, Target, Home, BarChart2, Calendar, User } from 'lucide-react';
import { v4 as uuidv4 } from 'uuid';
import { LocalNotifications } from '@capacitor/local-notifications';
import { App as CapacitorApp } from '@capacitor/app';
import { initAutoSync } from './services/firebase';

type ViewState = 'dashboard' | 'focus' | 'statistics' | 'profile';

const App: React.FC = () => {
  const [subjects, setSubjects] = useState<Subject[]>([]);
  const [focusHistory, setFocusHistory] = useState<FocusSession[]>([]);
  const [activeSubjectId, setActiveSubjectId] = useState<string | null>(null);
  const [currentView, setCurrentView] = useState<ViewState>('dashboard');
  
  const [showAddSubject, setShowAddSubject] = useState(false);
  const [newSubjectName, setNewSubjectName] = useState('');
  const [newSubjectColor, setNewSubjectColor] = useState('#3b82f6'); // Default blue
  const [showTerms, setShowTerms] = useState(false);

  // Track if a session is active to handle Android Back Button
  // We use a Ref to ensure the Event Listener always has the fresh value (avoiding stale closures)
  const [isFocusSessionActive, setIsFocusSessionActive] = useState(false);
  const isFocusSessionActiveRef = useRef(false);
  const [isNavHidden, setIsNavHidden] = useState(false);

  // Sync State and Ref
  const handleFocusStatusChange = React.useCallback((isActive: boolean) => {
      setIsFocusSessionActive(isActive);
      isFocusSessionActiveRef.current = isActive;
      setIsNavHidden(isActive);
  }, []);

  // Init Auto Sync
  useEffect(() => {
      initAutoSync();
  }, []);

  // Request Notification Permissions & Create Channel on Mount
  useEffect(() => {
    const setupNotifications = async () => {
      try {
        await LocalNotifications.requestPermissions();
        
        // Create specific channel for Session Alerts (Android Only)
        // Wrapped in try-catch to prevent errors on Web/iOS
        try {
            await LocalNotifications.createChannel({
                id: 'scope_focus_channel',
                name: 'Focus Timer',
                importance: 5, // High Importance
                visibility: 1,
                vibration: true,
                sound: 'beep.wav' 
            });
        } catch (e) {
            // Ignore channel creation errors (likely not Android)
        }
      } catch (error) {
        console.debug("LocalNotifications setup skipped:", error);
      }
    };
    setupNotifications();
  }, []);

  // Android Back Button Handling
  useEffect(() => {
    const handleBackButton = async () => {
      // Check the REF, not the state, to ensure we get the true current value inside the listener
      if (isFocusSessionActiveRef.current) {
        // If session is running, MINIMIZE app instead of exiting or navigating
        // This ensures the timer keeps running in the background/PiP
        await CapacitorApp.minimizeApp();
      } else {
        // Standard Navigation Logic
        if (showTerms) {
            setShowTerms(false);
            return;
        }
        if (showAddSubject) {
            setShowAddSubject(false);
            return;
        }
        if (activeSubjectId) {
            setActiveSubjectId(null);
            return;
        }
        if (currentView !== 'dashboard') {
            setCurrentView('dashboard');
            return;
        }
        
        // If on root dashboard, exit app
        await CapacitorApp.exitApp();
      }
    };

    const listener = CapacitorApp.addListener('backButton', handleBackButton);
    // Cleanup listener on unmount or when dependencies change
    return () => {
        listener.then(handle => handle.remove());
    };
  }, [showAddSubject, activeSubjectId, currentView, showTerms]); 

  // Load from local storage
  useEffect(() => {
    const savedSubjects = localStorage.getItem('scope_data');
    if (savedSubjects) {
      try {
        setSubjects(JSON.parse(savedSubjects));
      } catch (e) {
        console.error("Failed to load subjects", e);
      }
    } else {
        // Seed initial data
        setSubjects([
            {
                id: '1',
                name: 'App Development',
                color: '#3b82f6',
                tasks: [
                    { id: 't1', name: 'Learn React Hooks', completedUnits: 2, totalUnits: 10, unitType: 'Videos', timeSpentMinutes: 45 },
                    { id: 't2', name: 'Build UI Components', completedUnits: 5, totalUnits: 12, unitType: 'Modules', timeSpentMinutes: 120 }
                ]
            }
        ]);
    }

    const savedHistory = localStorage.getItem('scope_history');
    if (savedHistory) {
        try {
            setFocusHistory(JSON.parse(savedHistory));
        } catch (e) {
            console.error("Failed to load history", e);
        }
    }
  }, []);

  // Save to local storage
  useEffect(() => {
    localStorage.setItem('scope_data', JSON.stringify(subjects));
  }, [subjects]);

  useEffect(() => {
    localStorage.setItem('scope_history', JSON.stringify(focusHistory));
  }, [focusHistory]);

  const activeSubject = subjects.find(s => s.id === activeSubjectId);

  // Calculate Average Pace for Active Subject (Units per Hour)
  // This is used for "Predicted Time" in TaskItem
  const activeSubjectPace = useMemo(() => {
      if (!activeSubjectId) return 0;
      // Filter sessions for this subject, excluding revisions
      const subjectSessions = focusHistory.filter(s => s.subjectId === activeSubjectId && !s.isRevisionSession);
      
      const totalUnits = subjectSessions.reduce((acc, s) => acc + (s.unitsCompleted || 0), 0);
      const totalMinutes = subjectSessions.reduce((acc, s) => acc + s.durationMinutes, 0);

      if (totalMinutes === 0) return 0;
      return (totalUnits / totalMinutes) * 60; // Units per Hour
  }, [activeSubjectId, focusHistory]);

  const addSubject = () => {
    if (!newSubjectName.trim()) return;
    const newSub: Subject = {
      id: uuidv4(),
      name: newSubjectName,
      color: newSubjectColor,
      tasks: []
    };
    setSubjects([...subjects, newSub]);
    setNewSubjectName('');
    setNewSubjectColor('#3b82f6');
    setShowAddSubject(false);
  };

  const deleteSubject = (id: string) => {
    if(window.confirm("Are you sure? This will delete all tracked data for this subject.")) {
        setSubjects(subjects.filter(s => s.id !== id));
        setActiveSubjectId(null);
    }
  }

  const addTask = (subjectId: string, name: string, total: number, type: UnitType, deadline?: number) => {
    const newTask: Task = {
      id: uuidv4(),
      name,
      completedUnits: 0,
      totalUnits: total,
      unitType: type,
      timeSpentMinutes: 0,
      deadline
    };
    const updatedSubjects = subjects.map(s => {
      if (s.id === subjectId) {
        return { ...s, tasks: [...s.tasks, newTask] };
      }
      return s;
    });
    setSubjects(updatedSubjects);
  };

  const updateTask = (subjectId: string, updatedTask: Task) => {
    const updatedSubjects = subjects.map(s => {
      if (s.id === subjectId) {
        return {
          ...s,
          tasks: s.tasks.map(t => t.id === updatedTask.id ? updatedTask : t)
        };
      }
      return s;
    });
    setSubjects(updatedSubjects);
  };

  const deleteTask = (subjectId: string, taskId: string) => {
      const updatedSubjects = subjects.map(s => {
          if (s.id === subjectId) {
              return {
                  ...s,
                  tasks: s.tasks.filter(t => t.id !== taskId)
              }
          }
          return s;
      });
      setSubjects(updatedSubjects);
  }

  const handleSessionComplete = (subjectId: string, taskId: string, minutes: number, unitsCompleted: number, difficulty: number) => {
      // 1. Update total time on task and units completed
      const sub = subjects.find(s => s.id === subjectId);
      const task = sub?.tasks.find(t => t.id === taskId);
      
      if (sub && task) {
          const updatedTask = {
              ...task,
              timeSpentMinutes: (task.timeSpentMinutes || 0) + minutes,
              completedUnits: Math.min(task.totalUnits, (task.completedUnits || 0) + unitsCompleted)
          };
          updateTask(subjectId, updatedTask);
      }

      // 2. Add to history
      const now = Date.now();
      const startTime = now - (minutes * 60 * 1000);
      
      const newSession: FocusSession = {
          id: uuidv4(),
          subjectId,
          taskId,
          durationMinutes: minutes,
          timestamp: startTime, // Start Time
          endTime: now,         // End Time
          unitsCompleted,
          difficulty
      };
      setFocusHistory(prev => [...prev, newSession]);
  };

  const handleRevisionComplete = (durationMinutes: number, revisedSessionIds: string[]) => {
      const now = Date.now();
      const startTime = now - (durationMinutes * 60 * 1000);

      // 1. Log the revision session itself (counts towards time, but has no specific task)
      const revisionSession: FocusSession = {
          id: uuidv4(),
          subjectId: 'revision', // Placeholder
          taskId: 'revision',    // Placeholder
          durationMinutes,
          timestamp: startTime,
          endTime: now,
          unitsCompleted: 0,
          difficulty: 3,
          isRevisionSession: true
      };

      // 2. Update the revised sessions to mark them as revised
      setFocusHistory(prev => {
          const updatedHistory = prev.map(session => {
              if (revisedSessionIds.includes(session.id)) {
                  return { ...session, hasBeenRevised: true };
              }
              return session;
          });
          return [...updatedHistory, revisionSession];
      });
  };

  const handleManualSession = (subjectId: string, taskId: string, minutes: number, date: Date, unitsCompleted: number, difficulty: number) => {
      // 1. Update total time on task
      const sub = subjects.find(s => s.id === subjectId);
      const task = sub?.tasks.find(t => t.id === taskId);
      
      if (sub && task) {
          // For manual logs, we also update the task progress if units are provided
          const updatedTask = {
              ...task,
              timeSpentMinutes: (task.timeSpentMinutes || 0) + minutes,
              completedUnits: Math.min(task.totalUnits, (task.completedUnits || 0) + unitsCompleted)
          };
          updateTask(subjectId, updatedTask);
      }

      // 2. Add to history
      // 'date' argument is passed as the End Time of the session from the manual log form
      const endTime = date.getTime();
      const startTime = endTime - (minutes * 60 * 1000);

      const newSession: FocusSession = {
          id: uuidv4(),
          subjectId,
          taskId,
          durationMinutes: minutes,
          timestamp: startTime,
          endTime: endTime,
          unitsCompleted,
          difficulty
      };
      setFocusHistory(prev => [...prev, newSession].sort((a,b) => b.timestamp - a.timestamp));
  };

  const handleManualRevision = (date: Date, minutes: number, revisedSessionIds: string[]) => {
      const endTime = date.getTime();
      const startTime = endTime - (minutes * 60 * 1000);

      const revisionSession: FocusSession = {
          id: uuidv4(),
          subjectId: 'revision',
          taskId: 'revision',
          durationMinutes: minutes,
          timestamp: startTime,
          endTime: endTime,
          unitsCompleted: 0,
          difficulty: 3,
          isRevisionSession: true
      };

      setFocusHistory(prev => {
          const updatedHistory = prev.map(session => {
              if (revisedSessionIds.includes(session.id)) {
                  return { ...session, hasBeenRevised: true };
              }
              return session;
          });
          return [...updatedHistory, revisionSession].sort((a,b) => b.timestamp - a.timestamp);
      });
  };

  const handleDeleteSession = (sessionId: string) => {
      if(!window.confirm("Are you sure you want to delete this session? This will revert the progress on the task.")) return;

      const sessionToDelete = focusHistory.find(s => s.id === sessionId);
      if (sessionToDelete) {
          // Revert progress on task
          const sub = subjects.find(s => s.id === sessionToDelete.subjectId);
          const task = sub?.tasks.find(t => t.id === sessionToDelete.taskId);
          
          if (sub && task) {
             const updatedTask = {
                 ...task,
                 timeSpentMinutes: Math.max(0, (task.timeSpentMinutes || 0) - sessionToDelete.durationMinutes),
                 completedUnits: Math.max(0, (task.completedUnits || 0) - (sessionToDelete.unitsCompleted || 0))
             };
             updateTask(sub.id, updatedTask);
          }
      }

      setFocusHistory(prev => prev.filter(s => s.id !== sessionId));
  };

  const handleUpdateSession = (updatedSession: FocusSession) => {
      const oldSession = focusHistory.find(s => s.id === updatedSession.id);
      if (!oldSession) return;

      // Calculate diff to adjust task stats
      const timeDiff = updatedSession.durationMinutes - oldSession.durationMinutes;
      const unitsDiff = (updatedSession.unitsCompleted || 0) - (oldSession.unitsCompleted || 0);

      // Update Task
      const sub = subjects.find(s => s.id === updatedSession.subjectId);
      const task = sub?.tasks.find(t => t.id === updatedSession.taskId);

      if (sub && task) {
          const updatedTask = {
               ...task,
               timeSpentMinutes: Math.max(0, (task.timeSpentMinutes || 0) + timeDiff),
               completedUnits: Math.max(0, (task.completedUnits || 0) + unitsDiff)
          };
          updateTask(sub.id, updatedTask);
      }

      // Update History
      setFocusHistory(prev => prev.map(s => s.id === updatedSession.id ? updatedSession : s).sort((a,b) => b.timestamp - a.timestamp));
  };

  const handleResetSubjectProgress = (subjectId: string) => {
      setSubjects(prevSubjects => prevSubjects.map(sub => {
          if (sub.id === subjectId) {
              return {
                  ...sub,
                  tasks: sub.tasks.map(task => ({
                      ...task,
                      completedUnits: 0
                  }))
              };
          }
          return sub;
      }));
  };

  const handleImportData = (data: any) => {
      try {
          // Basic validation
          if (!data || !Array.isArray(data.subjects) || !Array.isArray(data.sessions)) {
              alert("Invalid backup file format. File must contain 'subjects' and 'sessions' arrays.");
              return;
          }

          if (window.confirm(`Found ${data.subjects.length} subjects and ${data.sessions.length} sessions in backup.\n\nThis will REPLACE your current data. Are you sure?`)) {
              setSubjects(data.subjects);
              setFocusHistory(data.sessions);
              alert("Data imported successfully.");
          }
      } catch (error) {
          console.error("Import failed:", error);
          alert("Failed to import data. Check console for details.");
      }
  };

  // Manual Add Task Form State
  const [newTaskName, setNewTaskName] = useState('');
  const [newTaskTotal, setNewTaskTotal] = useState(10);
  const [newTaskType, setNewTaskType] = useState<UnitType>('Pages');
  const [newTaskDeadline, setNewTaskDeadline] = useState('');
  const [isAddingTask, setIsAddingTask] = useState(false);

  const handleManualAddTask = () => {
    if(!activeSubjectId || !newTaskName) return;
    
    let deadlineTimestamp: number | undefined = undefined;
    if (newTaskDeadline) {
        deadlineTimestamp = new Date(newTaskDeadline).getTime();
    }

    addTask(activeSubjectId, newTaskName, newTaskTotal, newTaskType, deadlineTimestamp);
    setNewTaskName('');
    setNewTaskDeadline('');
    setIsAddingTask(false);
  }

  return (
    // Updated container: Using lg: (1024px) breakpoint for Flexbox layout instead of md:
    // This keeps tablets in the vertical (stack) layout.
    <div className="min-h-screen bg-slate-950 text-slate-50 font-sans pb-24 lg:pb-0 relative overflow-x-hidden lg:flex lg:flex-row">
      
      {/* Ambient Background Effects */}
      <div className="fixed inset-0 pointer-events-none z-0">
         <div 
            className="absolute top-[-10%] left-[-10%] w-[50%] h-[50%] bg-indigo-900/10 rounded-full blur-[120px] animate-blob mix-blend-screen"
            style={{ animationPlayState: currentView === 'dashboard' ? 'running' : 'paused' }} 
         />
         <div 
            className="absolute bottom-[-10%] right-[-10%] w-[50%] h-[50%] bg-purple-900/10 rounded-full blur-[120px] animate-blob animation-delay-2000 mix-blend-screen" 
            style={{ animationPlayState: currentView === 'dashboard' ? 'running' : 'paused' }} 
         />
         <div 
            className="absolute top-[20%] right-[10%] w-[30%] h-[30%] bg-blue-900/10 rounded-full blur-[100px] animate-blob animation-delay-4000 mix-blend-screen" 
            style={{ animationPlayState: currentView === 'dashboard' ? 'running' : 'paused' }} 
         />
      </div>

      {/* SIDEBAR COMPONENT - Visibility handled inside Sidebar (lg:flex) */}
      <Sidebar 
          currentView={currentView} 
          setCurrentView={setCurrentView} 
          setActiveSubjectId={setActiveSubjectId} 
      />

      {/* Main Content Wrapper */}
      <div className="flex-1 transition-all duration-300 relative z-10 min-w-0">

        {/* Navbar - Only show basic header on Focus/Stats to reduce clutter */}
        {currentView === 'dashboard' && (
            <nav className="bg-slate-950/80 backdrop-blur-md sticky top-0 z-30 border-b border-slate-800/50">
                <div className="max-w-5xl mx-auto px-6 h-20 flex items-center justify-between">
                <div className="flex items-center gap-3">
                    {activeSubjectId && (
                    <button 
                        onClick={() => setActiveSubjectId(null)}
                        // Changed md:hidden to lg:hidden
                        className="p-2 -ml-2 hover:bg-slate-800 rounded-full transition-colors lg:hidden"
                    >
                        <ArrowLeft className="w-6 h-6 text-slate-400" />
                    </button>
                    )}
                    
                    {/* Hide Branding on Desktop (Sidebar has it) - Changed md:hidden to lg:hidden */}
                    <BrandLogo className="lg:hidden" textSize="text-2xl" />
                </div>
                
                {activeSubjectId && activeSubject && (
                    // Changed hidden md:flex to hidden lg:flex
                    <div className="hidden lg:flex items-center gap-2 px-4 py-2 bg-slate-900 rounded-full border border-slate-800 shadow-sm">
                        <div className="w-2 h-2 rounded-full" style={{backgroundColor: activeSubject.color}}></div>
                        <span className="text-sm font-medium text-slate-300">{activeSubject.name}</span>
                    </div>
                )}
                </div>
            </nav>
        )}

        <main className={`mx-auto ${currentView === 'dashboard' ? 'max-w-5xl px-6 py-8' : ''}`}>
            
            {/* VIEW: FOCUS MODE */}
            <div className={currentView === 'focus' ? 'block' : 'hidden'}>
                <FocusMode 
                    subjects={subjects} 
                    sessions={focusHistory} 
                    onSessionComplete={handleSessionComplete}
                    onRevisionComplete={handleRevisionComplete} 
                    onStatusChange={handleFocusStatusChange} 
                    isNavHidden={isNavHidden}
                />
            </div>

            {/* VIEW: STATISTICS */}
            {currentView === 'statistics' && (
                <Statistics 
                    sessions={focusHistory}
                    subjects={subjects}
                    onManualAdd={handleManualSession}
                    onManualRevision={handleManualRevision}
                    onImportData={handleImportData}
                    onDeleteSession={handleDeleteSession}
                    onUpdateSession={handleUpdateSession}
                    onResetSubject={handleResetSubjectProgress}
                />
            )}

            {/* VIEW: PROFILE (NEW) */}
            {currentView === 'profile' && (
                <Profile 
                    sessions={focusHistory} 
                    subjects={subjects} 
                    onOpenTerms={() => setShowTerms(true)}
                />
            )}

            {/* VIEW: DASHBOARD */}
            <div className={currentView === 'dashboard' ? 'block' : 'hidden'}>
                {/* SUBJECT LIST */}
                {!activeSubjectId && (
                <div className="space-y-8 animate-in fade-in duration-500">
                    <div className="flex flex-col md:flex-row md:items-end justify-between gap-4">
                    <div>
                        <h2 className="text-4xl font-normal text-white tracking-tight">Dashboard</h2>
                        <p className="text-lg text-slate-400 mt-2 font-normal">Your progress at a glance.</p>
                    </div>
                    </div>

                    {/* New Subject Modal/Overlay */}
                    {showAddSubject && (
                        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/60 backdrop-blur-sm animate-in fade-in duration-200">
                            <div className="bg-slate-900 p-6 md:p-8 rounded-[32px] w-full max-w-md shadow-2xl shadow-black/50 border border-slate-800 scale-100 animate-in zoom-in-95 duration-200">
                                <div className="flex justify-between items-center mb-6">
                                    <h3 className="text-2xl font-normal text-white">Create Subject</h3>
                                    <button onClick={() => setShowAddSubject(false)} className="text-slate-500 hover:text-slate-300">
                                        <X className="w-6 h-6" />
                                    </button>
                                </div>
                                
                                <div className="space-y-6">
                                    <div>
                                        <label className="block text-xs font-medium text-slate-500 uppercase mb-2 tracking-wider">Subject Name</label>
                                        <input 
                                            value={newSubjectName}
                                            onChange={(e) => setNewSubjectName(e.target.value)}
                                            placeholder="e.g. Quantum Physics"
                                            className="w-full bg-slate-950 border border-slate-800 rounded-2xl px-4 py-3 text-base text-white outline-none focus:ring-2 focus:ring-indigo-500 focus:border-transparent transition-all placeholder:text-slate-600"
                                            autoFocus
                                        />
                                    </div>
                                    
                                    <ColorPicker 
                                        selectedColor={newSubjectColor} 
                                        onSelect={setNewSubjectColor} 
                                        subjectName={newSubjectName}
                                    />

                                    <button 
                                        onClick={addSubject}
                                        disabled={!newSubjectName.trim()}
                                        className="w-full bg-indigo-600 text-white py-4 rounded-2xl font-medium text-base hover:bg-indigo-500 disabled:opacity-50 disabled:cursor-not-allowed transition-all shadow-lg shadow-indigo-500/20"
                                    >
                                        Create Subject
                                    </button>
                                </div>
                            </div>
                        </div>
                    )}

                    <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-2 gap-6">
                    {subjects.map(subject => (
                        <SubjectCard 
                        key={subject.id} 
                        subject={subject} 
                        onClick={() => setActiveSubjectId(subject.id)} 
                        sessions={focusHistory.filter(s => s.subjectId === subject.id)}
                        isAnimated={currentView === 'dashboard'} // Only animate on dashboard
                        />
                    ))}
                    
                    {subjects.length === 0 && !showAddSubject && (
                        <div className="col-span-full py-20 flex flex-col items-center justify-center text-slate-500 border-2 border-dashed border-slate-800 rounded-[32px] bg-slate-900/50">
                            <div className="bg-slate-800 p-4 rounded-full shadow-inner mb-4">
                                <LayoutGrid className="w-8 h-8 text-slate-600" />
                            </div>
                            <p className="font-medium text-lg text-slate-400">No subjects yet</p>
                            <p className="text-sm text-slate-600">Create a subject to start tracking your progress</p>
                        </div>
                    )}
                    </div>

                    {/* Floating Action Button for New Subject */}
                    <button
                        onClick={() => setShowAddSubject(true)}
                        // Updated placement for lg screens instead of md
                        className="fixed bottom-24 right-8 lg:bottom-12 lg:right-12 z-40 flex items-center gap-3 bg-indigo-600 text-white pl-5 pr-7 py-4 rounded-[20px] shadow-2xl shadow-indigo-900/50 hover:bg-indigo-500 hover:scale-[1.05] active:scale-95 transition-all duration-300 group"
                    >
                        <Plus className="w-6 h-6 group-hover:rotate-90 transition-transform duration-500" />
                        <span className="font-medium text-base tracking-wide">New Subject</span>
                    </button>
                </div>
                )}

                {/* SUBJECT DETAILS */}
                {activeSubjectId && activeSubject && (
                <div className="space-y-8 animate-in slide-in-from-right-8 duration-300">
                    <div className="flex flex-col md:flex-row md:items-center justify-between gap-4">
                        <div className="flex flex-col gap-2">
                            <button 
                                onClick={() => setActiveSubjectId(null)}
                                // Changed md:inline-flex to lg:inline-flex
                                className="hidden lg:inline-flex items-center text-sm font-medium text-slate-400 hover:text-white transition-colors self-start"
                            >
                                <ArrowLeft className="w-4 h-4 mr-1" /> Back to Dashboard
                            </button>
                            <h2 className="text-4xl md:text-5xl font-normal text-white tracking-tight">{activeSubject.name}</h2>
                        </div>
                        <div className="flex gap-2">
                            <button 
                                onClick={() => deleteSubject(activeSubject.id)}
                                className="p-3 text-slate-500 hover:text-red-400 hover:bg-red-400/10 rounded-full transition-colors"
                                title="Delete Subject"
                            >
                                <Trash2 className="w-6 h-6" />
                            </button>
                        </div>
                    </div>

                    {/* Action Bar */}
                    <div className="flex flex-col sm:flex-row gap-3">
                        <button 
                            onClick={() => setIsAddingTask(!isAddingTask)}
                            className="flex-1 sm:flex-none flex items-center justify-center gap-2 bg-indigo-600 text-white px-6 py-3 rounded-2xl hover:bg-indigo-500 transition-all shadow-lg hover:shadow-indigo-500/20 font-medium active:scale-95"
                        >
                            <Plus className="w-5 h-5" /> Add Task
                        </button>
                    </div>

                    {isAddingTask && (
                        <div className="bg-slate-900 p-6 rounded-[24px] border border-slate-800 shadow-xl shadow-black/20 animate-in fade-in slide-in-from-top-4">
                            <div className="flex justify-between items-center mb-4">
                                <h3 className="font-normal text-lg text-white">New Task</h3>
                                <button onClick={() => setIsAddingTask(false)} className="text-slate-500 hover:text-slate-300"><X className="w-5 h-5"/></button>
                            </div>
                            <div className="grid grid-cols-1 md:grid-cols-2 gap-5 mb-6">
                                <div className="space-y-4">
                                    <div>
                                        <label className="block text-xs font-medium text-slate-500 uppercase mb-2 tracking-wider">Task Name</label>
                                        <input 
                                            value={newTaskName}
                                            onChange={(e) => setNewTaskName(e.target.value)}
                                            placeholder="e.g. Chapter 4 Reading"
                                            className="w-full bg-slate-950 border border-slate-800 rounded-xl px-4 py-3 text-sm text-white outline-none focus:ring-2 focus:ring-indigo-500 transition-all placeholder:text-slate-600"
                                            autoFocus
                                        />
                                    </div>
                                    <div>
                                        <label className="block text-xs font-medium text-slate-500 uppercase mb-2 tracking-wider">Target Date (Optional)</label>
                                        <div className="relative">
                                            <input 
                                                type="date"
                                                value={newTaskDeadline}
                                                onChange={(e) => setNewTaskDeadline(e.target.value)}
                                                className="w-full bg-slate-950 border border-slate-800 rounded-xl px-4 py-3 text-sm text-white outline-none focus:ring-2 focus:ring-indigo-500 transition-all"
                                            />
                                            <div className="absolute right-4 top-3.5 pointer-events-none text-slate-500">
                                                <Calendar className="w-4 h-4" />
                                            </div>
                                        </div>
                                    </div>
                                </div>
                                <div className="flex gap-4">
                                    <div className="flex-1">
                                        <label className="block text-xs font-medium text-slate-500 uppercase mb-2 tracking-wider">Total Units</label>
                                        <input 
                                            type="number"
                                            value={newTaskTotal}
                                            onChange={(e) => setNewTaskTotal(Number(e.target.value))}
                                            className="w-full bg-slate-950 border border-slate-800 rounded-xl px-4 py-3 text-sm text-white outline-none focus:ring-2 focus:ring-indigo-500 transition-all"
                                        />
                                    </div>
                                    <div className="flex-1">
                                        <label className="block text-xs font-medium text-slate-500 uppercase mb-2 tracking-wider">Type</label>
                                        <div className="relative">
                                            <select 
                                                value={newTaskType}
                                                onChange={(e) => setNewTaskType(e.target.value as UnitType)}
                                                className="w-full bg-slate-950 border border-slate-800 rounded-xl px-4 py-3 text-sm text-white outline-none focus:ring-2 focus:ring-indigo-500 appearance-none transition-all"
                                            >
                                                <option>Pages</option>
                                                <option>Modules</option>
                                                <option>Videos</option>
                                                <option>Lines</option>
                                                <option>Problems</option>
                                                <option>Percent</option>
                                            </select>
                                            <div className="absolute right-4 top-3.5 pointer-events-none text-slate-500">
                                                <Layers className="w-4 h-4" />
                                            </div>
                                        </div>
                                    </div>
                                </div>
                            </div>
                            <div className="flex justify-end gap-3">
                                <button onClick={() => setIsAddingTask(false)} className="px-5 py-3 text-sm text-slate-400 font-medium hover:bg-slate-800 rounded-xl transition-colors">Cancel</button>
                                <button onClick={handleManualAddTask} className="px-6 py-3 text-sm bg-indigo-600 text-white font-medium rounded-xl hover:bg-indigo-500 shadow-md transition-all">Add Task</button>
                            </div>
                        </div>
                    )}

                    <div className="space-y-4">
                        {activeSubject.tasks.length === 0 ? (
                            <div className="text-center py-16 text-slate-500 bg-slate-900 rounded-[32px] border border-dashed border-slate-800">
                                <Layers className="w-12 h-12 mx-auto mb-3 text-slate-700" />
                                <p className="font-medium text-slate-400">No tasks yet</p>
                                <p className="text-sm">Add one manually.</p>
                            </div>
                        ) : (
                            activeSubject.tasks.map(task => (
                                <TaskItem 
                                    key={task.id} 
                                    task={task} 
                                    onUpdate={(t) => updateTask(activeSubject.id, t)}
                                    onDelete={(id) => deleteTask(activeSubject.id, id)}
                                    averagePace={activeSubjectPace}
                                />
                            ))
                        )}
                    </div>
                </div>
                )}
            </div>
        </main>
      </div>

      {/* Invisible touch area to reveal navigation when hidden */}
      {isNavHidden && (
          <div 
              className="fixed bottom-0 w-full h-16 z-[60] lg:hidden"
              onTouchStart={() => setIsNavHidden(false)}
              onClick={() => setIsNavHidden(false)}
          />
      )}

      {/* Bottom Navigation - Liquid Glass Interactive */}
      <div className={`fixed bottom-0 w-full bg-slate-950/80 border-t border-slate-800/50 backdrop-blur-xl z-[55] lg:hidden pb-[env(safe-area-inset-bottom)] transition-transform duration-500 ease-in-out ${isNavHidden ? 'translate-y-full' : 'translate-y-0'}`}>
          <div className="max-w-md mx-auto flex justify-between items-center h-20 px-4">
              <button 
                onClick={() => {
                    setCurrentView('dashboard');
                    setActiveSubjectId(null);
                }}
                className={`flex items-center justify-center transition-all duration-500 ease-out outline-none ${
                    currentView === 'dashboard' 
                    ? 'px-4 py-2.5 rounded-2xl bg-gradient-to-b from-white/10 to-white/5 backdrop-blur-xl border border-white/10 shadow-[inset_0_2px_1px_rgba(255,255,255,0.4),inset_0_-2px_4px_rgba(255,255,255,0.05),0_8px_16px_rgba(0,0,0,0.4)] text-white' 
                    : 'p-2.5 rounded-2xl text-slate-500 hover:text-slate-300 hover:bg-slate-800/50'
                }`}
              >
                  <Home className={`w-6 h-6 shrink-0 transition-transform duration-300 ${currentView === 'dashboard' ? 'fill-current scale-110' : 'scale-100'}`} />
                  <div className={`overflow-hidden transition-all duration-500 ease-out flex items-center ${currentView === 'dashboard' ? 'max-w-[100px] ml-2 opacity-100' : 'max-w-0 ml-0 opacity-0'}`}>
                      <span className="text-[13px] font-semibold tracking-wide whitespace-nowrap">Dashboard</span>
                  </div>
              </button>
              
              <button 
                onClick={() => setCurrentView('focus')}
                className={`flex items-center justify-center transition-all duration-500 ease-out outline-none ${
                    currentView === 'focus' 
                    ? 'px-4 py-2.5 rounded-2xl bg-gradient-to-b from-white/10 to-white/5 backdrop-blur-xl border border-white/10 shadow-[inset_0_2px_1px_rgba(255,255,255,0.4),inset_0_-2px_4px_rgba(255,255,255,0.05),0_8px_16px_rgba(0,0,0,0.4)] text-white' 
                    : 'p-2.5 rounded-2xl text-slate-500 hover:text-slate-300 hover:bg-slate-800/50'
                }`}
              >
                  <Target className={`w-6 h-6 shrink-0 transition-transform duration-300 ${currentView === 'focus' ? 'fill-current scale-110' : 'scale-100'}`} />
                  <div className={`overflow-hidden transition-all duration-500 ease-out flex items-center ${currentView === 'focus' ? 'max-w-[100px] ml-2 opacity-100' : 'max-w-0 ml-0 opacity-0'}`}>
                      <span className="text-[13px] font-semibold tracking-wide whitespace-nowrap">Focus</span>
                  </div>
              </button>

              <button 
                onClick={() => setCurrentView('statistics')}
                className={`flex items-center justify-center transition-all duration-500 ease-out outline-none ${
                    currentView === 'statistics' 
                    ? 'px-4 py-2.5 rounded-2xl bg-gradient-to-b from-white/10 to-white/5 backdrop-blur-xl border border-white/10 shadow-[inset_0_2px_1px_rgba(255,255,255,0.4),inset_0_-2px_4px_rgba(255,255,255,0.05),0_8px_16px_rgba(0,0,0,0.4)] text-white' 
                    : 'p-2.5 rounded-2xl text-slate-500 hover:text-slate-300 hover:bg-slate-800/50'
                }`}
              >
                  <BarChart2 className={`w-6 h-6 shrink-0 transition-transform duration-300 ${currentView === 'statistics' ? 'fill-current scale-110' : 'scale-100'}`} />
                  <div className={`overflow-hidden transition-all duration-500 ease-out flex items-center ${currentView === 'statistics' ? 'max-w-[100px] ml-2 opacity-100' : 'max-w-0 ml-0 opacity-0'}`}>
                      <span className="text-[13px] font-semibold tracking-wide whitespace-nowrap">Statistics</span>
                  </div>
              </button>

              <button 
                onClick={() => setCurrentView('profile')}
                className={`flex items-center justify-center transition-all duration-500 ease-out outline-none ${
                    currentView === 'profile' 
                    ? 'px-4 py-2.5 rounded-2xl bg-gradient-to-b from-white/10 to-white/5 backdrop-blur-xl border border-white/10 shadow-[inset_0_2px_1px_rgba(255,255,255,0.4),inset_0_-2px_4px_rgba(255,255,255,0.05),0_8px_16px_rgba(0,0,0,0.4)] text-white' 
                    : 'p-2.5 rounded-2xl text-slate-500 hover:text-slate-300 hover:bg-slate-800/50'
                }`}
              >
                  <User className={`w-6 h-6 shrink-0 transition-transform duration-300 ${currentView === 'profile' ? 'fill-current scale-110' : 'scale-100'}`} />
                  <div className={`overflow-hidden transition-all duration-500 ease-out flex items-center ${currentView === 'profile' ? 'max-w-[100px] ml-2 opacity-100' : 'max-w-0 ml-0 opacity-0'}`}>
                      <span className="text-[13px] font-semibold tracking-wide whitespace-nowrap">Profile</span>
                  </div>
              </button>
          </div>
      </div>

      {/* Global Terms Modal */}
      <TermsOfService isOpen={showTerms} onClose={() => setShowTerms(false)} />
    </div>
  );
};

export default App;
