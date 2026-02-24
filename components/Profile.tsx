import React, { useState, useEffect, useMemo } from 'react';
import { FocusSession, Subject } from '../types';
import { User, Crown, Sword, Gauge, GraduationCap, Hammer, Sprout, Pencil, Check, X, Shield, LogOut, Loader2, Cloud, Flame, ArrowUp, Info, Mountain, Sparkles, Download, AlertTriangle } from 'lucide-react';
import { auth, onAuthStateChanged, updateUserName, getUserProfile, handleLogin, handleSignUp, handleLogout, db, restoreData } from '../services/firebase';
import { doc, getDoc } from "https://www.gstatic.com/firebasejs/11.1.0/firebase-firestore.js";
import { calculateAchievements, calculateTotalXP, calculatePeakDailyHours } from '../utils/achievementSystem';
import AchievementsGrid from './AchievementsGrid';

interface ProfileProps {
  sessions: FocusSession[];
  subjects?: Subject[]; 
  onOpenTerms: () => void;
}

const Profile: React.FC<ProfileProps> = ({ sessions, subjects = [], onOpenTerms }) => {
  const [user, setUser] = useState<any>(null);
  const [userProfile, setUserProfile] = useState<any>({
      displayName: 'Scholar',
      highestStreak: 0,
      maxHoursOneDay: 0,
      totalHoursLifetime: 0,
      seasonPenalty: 0,
      lastActiveMonth: new Date().toISOString().slice(0, 7)
  });
  
  const [isEditingName, setIsEditingName] = useState(false);
  const [tempName, setTempName] = useState('');
  
  // Auth Form State
  const [authMode, setAuthMode] = useState<'login' | 'signup'>('login');
  const [authName, setAuthName] = useState('');
  const [authEmail, setAuthEmail] = useState('');
  const [authPass, setAuthPass] = useState('');
  const [statusMessage, setStatusMessage] = useState('');
  const [isLoading, setIsLoading] = useState(false);

  // Restore Modal State
  const [showRestoreModal, setShowRestoreModal] = useState(false);
  const [backupDate, setBackupDate] = useState<string | null>(null);
  const [isRestoring, setIsRestoring] = useState(false);

  useEffect(() => {
      const unsubscribe = onAuthStateChanged(auth, (currentUser) => {
          setUser(currentUser);
          if (currentUser) {
              loadProfile();
          } else {
              getUserProfile().then(p => setUserProfile(p));
          }
      });
      return () => unsubscribe();
  }, []);

  const loadProfile = async () => {
      const profile = await getUserProfile();
      if(profile) {
          setUserProfile(prev => ({ ...prev, ...profile }));
      }
  };

  const checkBackupExists = async (uid: string) => {
      try {
          const docRef = doc(db, 'users', uid, 'backup', 'data');
          const docSnap = await getDoc(docRef);
          if (docSnap.exists()) {
              const data = docSnap.data();
              return data.timestamp || 'Unknown Date';
          }
          return null;
      } catch (e) {
          console.error("Error checking backup:", e);
          return null;
      }
  };

  const handleRestore = async () => {
      setIsRestoring(true);
      try {
          await restoreData();
          setShowRestoreModal(false);
          // restoreData reloads the page, so we might not reach here
      } catch (e: any) {
          alert("Restore failed: " + e.message);
          setIsRestoring(false);
      }
  };

  // --- Mastery Level Calculations ---
  // Updated to use weighted XP (Minutes * Difficulty)
  const masteryStats = useMemo(() => {
      const totalHours = sessions.reduce((acc, s) => acc + s.durationMinutes, 0) / 60;
      const rawXP = calculateTotalXP(sessions); // Use shared helper
      
      const penalty = userProfile.seasonPenalty || 0;
      const effectiveXP = Math.max(0, rawXP - penalty);
      
      // Level Formula: 0.1 * sqrt(XP) + 1
      const currentLevel = Math.floor(0.1 * Math.sqrt(effectiveXP)) + 1;
      
      // Inverse: XP = ((Level - 1) / 0.1)^2
      const xpForNextLevel = Math.pow((currentLevel) / 0.1, 2);
      const xpForCurrentLevel = Math.pow((currentLevel - 1) / 0.1, 2);
      
      const progressXP = effectiveXP - xpForCurrentLevel;
      const requiredXP = xpForNextLevel - xpForCurrentLevel;
      
      let progressPercent = 0;
      if (requiredXP > 0) {
          progressPercent = Math.min(100, Math.max(0, (progressXP / requiredXP) * 100));
      }

      let rank = { title: "The Novice", icon: Sprout, color: "#4CAF50", bg: "bg-green-500/10", border: "border-green-500/20", text: "text-green-400" };
      let nextRankTitle = "The Apprentice";

      if (currentLevel >= 100) {
          rank = { title: "The Grandmaster", icon: Crown, color: "#FFD700", bg: "bg-yellow-500/10", border: "border-yellow-500/20", text: "text-yellow-400" };
          nextRankTitle = "Max Rank";
      } else if (currentLevel >= 50) {
          rank = { title: "The Master", icon: User, color: "#7B1FA2", bg: "bg-purple-500/10", border: "border-purple-500/20", text: "text-purple-400" };
          nextRankTitle = "The Grandmaster (Lvl 100)";
      } else if (currentLevel >= 30) {
          rank = { title: "The Heroic", icon: Sword, color: "#D32F2F", bg: "bg-red-500/10", border: "border-red-500/20", text: "text-red-400" };
          nextRankTitle = "The Master (Lvl 50)";
      } else if (currentLevel >= 20) {
          rank = { title: "The Specialist", icon: Gauge, color: "#00BCD4", bg: "bg-cyan-500/10", border: "border-cyan-500/20", text: "text-cyan-400" };
          nextRankTitle = "The Heroic (Lvl 30)";
      } else if (currentLevel >= 10) {
          rank = { title: "The Scholar", icon: GraduationCap, color: "#3F51B5", bg: "bg-indigo-500/10", border: "border-indigo-500/20", text: "text-indigo-400" };
          nextRankTitle = "The Specialist (Lvl 20)";
      } else if (currentLevel >= 5) {
          rank = { title: "The Apprentice", icon: Hammer, color: "#607D8B", bg: "bg-slate-500/10", border: "border-slate-500/20", text: "text-slate-400" };
          nextRankTitle = "The Scholar (Lvl 10)";
      } else {
          // Novice
          nextRankTitle = "The Apprentice (Lvl 5)";
      }

      return {
          totalHours: Math.round(totalHours * 10) / 10,
          totalXP: Math.round(rawXP),
          level: currentLevel,
          rank,
          nextRankTitle,
          progressPercent: Math.round(progressPercent),
          xpToNext: Math.round(requiredXP - progressXP)
      };
  }, [sessions, userProfile.seasonPenalty]);

  // --- Calculate Stats for Grid ---
  const peakDailyHours = useMemo(() => calculatePeakDailyHours(sessions), [sessions]);

  // --- Calculate Achievements ---
  const achievements = useMemo(() => {
      return calculateAchievements(sessions, subjects);
  }, [sessions, subjects]);

  const handleSaveName = async () => {
      if (tempName.trim()) {
          await updateUserName(tempName);
          setUserProfile(prev => ({ ...prev, displayName: tempName }));
      }
      setIsEditingName(false);
  };

  const onLogin = async (e: React.FormEvent) => {
      e.preventDefault();
      setIsLoading(true);
      setStatusMessage('');
      try {
          const userCredential = await handleLogin(authEmail, authPass);
          setStatusMessage('');

          // Check for backup
          const backupTimestamp = await checkBackupExists(userCredential.user.uid);
          if (backupTimestamp) {
              setBackupDate(new Date(backupTimestamp).toLocaleString());
              setShowRestoreModal(true);
          }
      } catch (err: any) {
          setStatusMessage("Error: " + err.message);
      } finally {
          setIsLoading(false);
      }
  };

  const onSignUp = async (e: React.FormEvent) => {
      e.preventDefault();
      if(!authName.trim()) {
          setStatusMessage("Please enter your name.");
          return;
      }
      setIsLoading(true);
      setStatusMessage('');
      try {
          await handleSignUp(authEmail, authPass, authName);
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
          setAuthName('');
      } catch (err: any) {
          setStatusMessage("Error logging out.");
      }
  };

  return (
    <div className="min-h-screen bg-slate-950 pb-24 lg:pb-0 animate-in fade-in duration-300">
        
        {/* Header */}
        <div className="sticky top-0 z-30 bg-slate-950/80 backdrop-blur-xl border-b border-slate-800/50">
            <div className="max-w-2xl mx-auto px-4 h-16 flex items-center justify-between">
                <div className="flex items-center gap-4">
                    <h1 className="text-[22px] font-normal text-slate-100">Profile</h1>
                    {masteryStats.level >= 50 && <Crown className="w-5 h-5 text-yellow-400 animate-pulse" />}
                </div>
                
                {/* T&C Info Button */}
                <button 
                    onClick={onOpenTerms}
                    className="p-2 text-slate-500 hover:text-indigo-400 hover:bg-slate-800 rounded-full transition-colors"
                    title="Terms & Conditions"
                >
                    <Info className="w-5 h-5" />
                </button>
            </div>
        </div>

        <div className="max-w-xl mx-auto px-4 py-8 space-y-8">
            
            {user ? (
                <>
                    {/* User Info Card */}
                    <div className="flex justify-between items-start bg-slate-900/50 p-6 rounded-[24px] border border-slate-800">
                        <div className="flex items-center gap-4">
                            <div className="w-16 h-16 rounded-full bg-gradient-to-br from-indigo-500 to-purple-600 flex items-center justify-center text-white font-bold text-2xl shadow-lg border border-white/10 ring-2 ring-slate-800">
                                {userProfile.displayName?.[0]?.toUpperCase() || 'S'}
                            </div>
                            <div>
                                <div className="flex items-center gap-2">
                                    {isEditingName ? (
                                        <div className="flex items-center gap-2">
                                            <input 
                                                value={tempName}
                                                onChange={(e) => setTempName(e.target.value)}
                                                className="bg-slate-800 text-white text-lg font-bold rounded px-2 py-1 outline-none border border-indigo-500/50 w-32"
                                                autoFocus
                                            />
                                            <button onClick={handleSaveName} className="p-1 bg-green-500/20 text-green-400 rounded-md hover:bg-green-500/30"><Check className="w-4 h-4"/></button>
                                            <button onClick={() => setIsEditingName(false)} className="p-1 bg-red-500/20 text-red-400 rounded-md hover:bg-red-500/30"><X className="w-4 h-4"/></button>
                                        </div>
                                    ) : (
                                        <>
                                            <h2 className="text-xl font-bold text-white">{userProfile.displayName}</h2>
                                            <button onClick={() => { setTempName(userProfile.displayName); setIsEditingName(true); }} className="text-slate-500 hover:text-white transition-colors">
                                                <Pencil className="w-3.5 h-3.5" />
                                            </button>
                                        </>
                                    )}
                                </div>
                                <p className="text-xs text-slate-400 mt-0.5">{user.email}</p>
                            </div>
                        </div>
                        <button onClick={onLogout} className="p-2 text-slate-500 hover:text-red-400 hover:bg-slate-800 rounded-xl transition-all" title="Logout">
                            <LogOut className="w-5 h-5" />
                        </button>
                    </div>

                    {/* MASTERY RANK CARD */}
                    <div className={`relative rounded-[28px] p-6 border ${masteryStats.rank.bg} ${masteryStats.rank.border} overflow-hidden group shadow-lg`}>
                        <div className="absolute inset-0 bg-gradient-to-br from-white/5 to-transparent pointer-events-none" />
                        {masteryStats.level >= 100 && (
                            <div className="absolute inset-0 bg-gradient-to-r from-transparent via-white/20 to-transparent -translate-x-full animate-shimmer pointer-events-none" />
                        )}
                        
                        <div className="flex justify-between items-start relative z-10">
                            <div>
                                <div className="text-[10px] font-bold uppercase tracking-widest opacity-70 mb-1" style={{color: masteryStats.rank.color}}>Current Rank</div>
                                <div className="flex items-center gap-2">
                                    <masteryStats.rank.icon className="w-6 h-6" style={{color: masteryStats.rank.color}} />
                                    <h2 className="text-3xl font-bold text-white tracking-tight" style={{textShadow: `0 0 15px ${masteryStats.rank.color}40`}}>
                                        {masteryStats.rank.title}
                                    </h2>
                                </div>
                            </div>
                            <div className="flex flex-col items-end">
                                <span className="text-4xl font-black text-white leading-none">
                                    {masteryStats.level}
                                </span>
                                <span className="text-[10px] font-bold text-slate-400 uppercase">Level</span>
                            </div>
                        </div>

                        {/* XP Progress Bar */}
                        <div className="mt-8 relative z-10">
                            <div className="flex justify-between text-xs font-medium text-slate-400 mb-1.5">
                                <span>Progress to Lvl {masteryStats.level + 1}</span>
                                <span className="text-white">{masteryStats.xpToNext} XP left</span>
                            </div>
                            <div className="h-3 w-full bg-slate-900/50 rounded-full overflow-hidden border border-white/5">
                                <div 
                                    className="h-full transition-all duration-1000 ease-out rounded-full"
                                    style={{ width: `${masteryStats.progressPercent}%`, backgroundColor: masteryStats.rank.color }}
                                />
                            </div>
                            
                            {/* Next Rank Indicator */}
                            {masteryStats.level < 100 && (
                                <div className="flex justify-end mt-2 items-center gap-1.5 opacity-70">
                                    <span className="text-[10px] uppercase font-bold text-slate-500 tracking-wide">Next Level:</span>
                                    <span className="text-xs font-medium text-slate-300 flex items-center gap-1">
                                        {masteryStats.nextRankTitle} <ArrowUp className="w-3 h-3 text-slate-400" />
                                    </span>
                                </div>
                            )}
                        </div>
                        
                        {/* Season Warning */}
                        <div className="mt-6 pt-4 border-t border-white/10 flex items-start gap-3">
                            <Shield className="w-4 h-4 text-slate-400 mt-0.5 shrink-0" />
                            <p className="text-xs leading-relaxed text-slate-400">
                                <strong className="text-slate-300">Season Reset:</strong> Your rank decays by 20 levels at the start of every month. Consistency is key to maintaining your status.
                            </p>
                        </div>
                    </div>

                    {/* Stats Grid - REDESIGNED */}
                    <div className="grid grid-cols-3 gap-3">
                        {/* Streak */}
                        <div className="bg-slate-900 rounded-[24px] p-5 border border-slate-800 flex flex-col justify-center items-center text-center shadow-md">
                            <div className="text-[10px] text-slate-500 font-bold uppercase tracking-wider mb-2">Streak</div>
                            <div className="text-2xl font-bold text-amber-400 flex items-center gap-1">
                                <Flame className="w-5 h-5 fill-amber-400" />
                                {userProfile.highestStreak}d
                            </div>
                        </div>
                        
                        {/* Peak Day */}
                        <div className="bg-slate-900 rounded-[24px] p-5 border border-slate-800 flex flex-col justify-center items-center text-center shadow-md">
                            <div className="text-[10px] text-slate-500 font-bold uppercase tracking-wider mb-2">Peak Day</div>
                            <div className="text-2xl font-bold text-indigo-400 flex items-center gap-1">
                                <Mountain className="w-5 h-5 stroke-[2.5]" />
                                {peakDailyHours}h
                            </div>
                        </div>

                        {/* Total XP */}
                        <div className="bg-slate-900 rounded-[24px] p-5 border border-slate-800 flex flex-col justify-center items-center text-center shadow-md">
                            <div className="text-[10px] text-slate-500 font-bold uppercase tracking-wider mb-2">Total XP</div>
                            <div className="text-2xl font-bold text-purple-400 flex items-center gap-1">
                                <Sparkles className="w-5 h-5 stroke-[2.5]" />
                                {masteryStats.totalXP >= 10000 
                                    ? `${(masteryStats.totalXP / 1000).toFixed(1)}k` 
                                    : masteryStats.totalXP}
                            </div>
                        </div>
                    </div>

                    {/* ACHIEVEMENTS GRID */}
                    <AchievementsGrid achievements={achievements} />
                </>
            ) : (
                <div className="flex flex-col items-center justify-center min-h-[60vh] text-center space-y-6">
                    <div className="w-20 h-20 bg-slate-900 rounded-[24px] flex items-center justify-center border border-slate-800 shadow-xl">
                         <Cloud className="w-10 h-10 text-indigo-400" />
                    </div>
                    
                    <div className="max-w-xs mx-auto">
                        <h2 className="text-2xl font-medium text-white mb-2">Sync Profile</h2>
                        <p className="text-slate-400 text-sm">
                            Sign in to track your mastery rank, seasonal decay, and sync your data across devices.
                        </p>
                    </div>

                    <div className="w-full max-w-sm bg-slate-900/50 p-6 rounded-[28px] border border-slate-800">
                        <div className="flex p-1 bg-slate-950 rounded-xl mb-6">
                            <button 
                                onClick={() => setAuthMode('login')}
                                className={`flex-1 py-2 text-sm font-medium rounded-lg transition-all ${authMode === 'login' ? 'bg-slate-800 text-white shadow' : 'text-slate-500 hover:text-slate-300'}`}
                            >
                                Sign In
                            </button>
                            <button 
                                onClick={() => setAuthMode('signup')}
                                className={`flex-1 py-2 text-sm font-medium rounded-lg transition-all ${authMode === 'signup' ? 'bg-slate-800 text-white shadow' : 'text-slate-500 hover:text-slate-300'}`}
                            >
                                Sign Up
                            </button>
                        </div>

                        <form className="space-y-4" onSubmit={authMode === 'login' ? onLogin : onSignUp}>
                            
                            {authMode === 'signup' && (
                                <div className="group relative bg-slate-950 rounded-xl border border-slate-700 focus-within:border-indigo-500 transition-colors animate-in fade-in slide-in-from-top-2">
                                    <input 
                                        type="text" 
                                        required={authMode === 'signup'}
                                        value={authName}
                                        onChange={(e) => setAuthName(e.target.value)}
                                        className="w-full bg-transparent px-4 py-3 text-slate-100 outline-none text-sm placeholder:text-slate-600"
                                        placeholder="Full Name"
                                    />
                                </div>
                            )}

                            <div className="group relative bg-slate-950 rounded-xl border border-slate-700 focus-within:border-indigo-500 transition-colors">
                                <input 
                                    type="email" 
                                    required
                                    value={authEmail}
                                    onChange={(e) => setAuthEmail(e.target.value)}
                                    className="w-full bg-transparent px-4 py-3 text-slate-100 outline-none text-sm placeholder:text-slate-600"
                                    placeholder="Email Address"
                                />
                            </div>

                            <div className="group relative bg-slate-950 rounded-xl border border-slate-700 focus-within:border-indigo-500 transition-colors">
                                <input 
                                    type="password" 
                                    required
                                    value={authPass}
                                    onChange={(e) => setAuthPass(e.target.value)}
                                    className="w-full bg-transparent px-4 py-3 text-slate-100 outline-none text-sm placeholder:text-slate-600"
                                    placeholder="Password"
                                    minLength={6}
                                />
                            </div>

                            {statusMessage && (
                                <div className="p-3 rounded-lg bg-slate-950 border border-white/5">
                                    <p className={`text-xs text-center ${statusMessage.includes('Error') || statusMessage.includes('fail') ? 'text-red-400' : 'text-emerald-400'}`}>
                                        {statusMessage}
                                    </p>
                                </div>
                            )}

                            <div className="flex flex-col gap-3 pt-2">
                                <button 
                                    type="submit"
                                    disabled={isLoading}
                                    className="w-full py-3.5 bg-indigo-600 hover:bg-indigo-500 text-white font-medium rounded-xl shadow-lg shadow-indigo-900/20 transition-all active:scale-[0.98] disabled:opacity-70 flex justify-center items-center gap-2"
                                >
                                    {isLoading ? <Loader2 className="w-5 h-5 animate-spin"/> : (authMode === 'login' ? 'Sign In' : 'Create Account')}
                                </button>
                                
                                {/* T&C Footer */}
                                <p className="text-center text-[10px] text-slate-500 mt-2">
                                    By continuing, you agree to our{' '}
                                    <button 
                                        type="button"
                                        onClick={onOpenTerms}
                                        className="text-indigo-400 hover:text-indigo-300 underline transition-colors"
                                    >
                                        Terms & Conditions
                                    </button>.
                                </p>
                            </div>
                        </form>
                    </div>
                </div>
            )}
        </div>

        {/* Restore Backup Modal */}
        {showRestoreModal && (
            <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/80 backdrop-blur-sm animate-in fade-in duration-200">
                <div className="bg-slate-900 p-6 rounded-[32px] w-full max-w-sm shadow-2xl shadow-black/50 border border-slate-800 scale-100 animate-in zoom-in-95 duration-200">
                    <div className="flex flex-col items-center text-center space-y-4">
                        <div className="w-16 h-16 bg-indigo-500/10 rounded-full flex items-center justify-center mb-2">
                            <Cloud className="w-8 h-8 text-indigo-400" />
                        </div>
                        
                        <div>
                            <h3 className="text-xl font-medium text-white">Backup Found</h3>
                            <p className="text-slate-400 text-sm mt-2">
                                We found a backup from <span className="text-slate-300 font-medium">{backupDate}</span>.
                                Would you like to restore your data?
                            </p>
                        </div>

                        <div className="flex flex-col w-full gap-3 pt-2">
                            <button 
                                onClick={handleRestore}
                                disabled={isRestoring}
                                className="w-full py-3 bg-indigo-600 hover:bg-indigo-500 text-white font-medium rounded-xl shadow-lg shadow-indigo-900/20 transition-all active:scale-[0.98] flex justify-center items-center gap-2"
                            >
                                {isRestoring ? <Loader2 className="w-5 h-5 animate-spin"/> : <><Download className="w-4 h-4" /> Restore Now</>}
                            </button>
                            <button 
                                onClick={() => setShowRestoreModal(false)}
                                disabled={isRestoring}
                                className="w-full py-3 text-slate-400 font-medium hover:text-white hover:bg-slate-800 rounded-xl transition-colors"
                            >
                                Cancel
                            </button>
                        </div>
                    </div>
                </div>
            </div>
        )}
    </div>
  );
};

export default Profile;