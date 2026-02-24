import { initializeApp } from "https://www.gstatic.com/firebasejs/11.1.0/firebase-app.js";
import { getAuth, createUserWithEmailAndPassword, signInWithEmailAndPassword, signOut, onAuthStateChanged, updateProfile } from "https://www.gstatic.com/firebasejs/11.1.0/firebase-auth.js";
import { getFirestore, doc, setDoc, getDoc } from "https://www.gstatic.com/firebasejs/11.1.0/firebase-firestore.js";

const firebaseConfig = {
  apiKey: "AIzaSyCv_6VN83U1KcbP92gPAMgtkN_PU-_9jbI",
  authDomain: "scope-app-2e815.firebaseapp.com",
  projectId: "scope-app-2e815",
  storageBucket: "scope-app-2e815.firebasestorage.app",
  messagingSenderId: "982482365606",
  appId: "1:982482365606:web:e2b0f37a25b6e792c15867",
  measurementId: "G-RBB52BPCZV"
};

const app = initializeApp(firebaseConfig);
export const auth = getAuth(app);
export const db = getFirestore(app);

// Export auth listener for components
export { onAuthStateChanged };

// --- Authentication Logic ---

export const handleSignUp = async (email: string, password: string, name: string = 'Scholar') => {
  const userCredential = await createUserWithEmailAndPassword(auth, email, password);
  const user = userCredential.user;
  
  // 1. Update Auth Profile
  await updateProfile(user, { displayName: name });

  // 2. Update Firestore Profile
  const profileRef = doc(db, 'users', user.uid, 'profile', 'info');
  await setDoc(profileRef, { displayName: name }, { merge: true });
  
  // 3. Update Local Storage Cache immediately
  const cached = JSON.parse(localStorage.getItem('scope_user_profile') || '{}');
  localStorage.setItem('scope_user_profile', JSON.stringify({ ...cached, displayName: name }));

  return userCredential;
};

export const handleLogin = (email: string, password: string) => {
  return signInWithEmailAndPassword(auth, email, password);
};

export const handleLogout = () => {
  // Clear local profile cache on logout
  localStorage.removeItem('scope_user_profile');
  return signOut(auth);
};

// --- Milestone Calculator ---

const calculateMilestones = (sessions: any[]) => {
    if (!sessions || sessions.length === 0) {
        return { highestStreak: 0, maxHoursOneDay: 0, totalHoursLifetime: 0 };
    }

    // 1. Total Hours
    const totalMinutes = sessions.reduce((acc, s) => acc + (s.durationMinutes || 0), 0);
    const totalHoursLifetime = Math.round((totalMinutes / 60) * 10) / 10;

    // 2. Max Hours in One Day & Streak Prep
    const sessionsByDate: Record<string, number> = {};
    sessions.forEach(s => {
        const dateKey = new Date(s.timestamp).toDateString();
        sessionsByDate[dateKey] = (sessionsByDate[dateKey] || 0) + (s.durationMinutes || 0);
    });

    let maxMinutesOneDay = 0;
    Object.values(sessionsByDate).forEach(mins => {
        if (mins > maxMinutesOneDay) maxMinutesOneDay = mins;
    });
    const maxHoursOneDay = Math.round((maxMinutesOneDay / 60) * 10) / 10;

    // 3. Longest Streak
    // Convert keys to timestamps for sorting
    const uniqueDates = Object.keys(sessionsByDate)
        .map(d => new Date(d).setHours(0,0,0,0))
        .sort((a, b) => a - b);

    let currentStreak = 0;
    let highestStreak = 0;
    let prevDate = 0;

    uniqueDates.forEach((dateTs, index) => {
        if (index === 0) {
            currentStreak = 1;
        } else {
            const dayDiff = (dateTs - prevDate) / (1000 * 60 * 60 * 24);
            if (dayDiff === 1) {
                currentStreak++;
            } else {
                currentStreak = 1;
            }
        }
        if (currentStreak > highestStreak) highestStreak = currentStreak;
        prevDate = dateTs;
    });

    return {
        highestStreak,
        maxHoursOneDay,
        totalHoursLifetime
    };
};

// --- Profile Management ---

export const updateUserName = async (newName: string) => {
    const user = auth.currentUser;
    if (!user) return;

    // 1. Update Auth Profile
    await updateProfile(user, { displayName: newName });

    // 2. Update Firestore Profile
    const profileRef = doc(db, 'users', user.uid, 'profile', 'info');
    await setDoc(profileRef, { displayName: newName }, { merge: true });

    // 3. Update Local Storage
    const cached = JSON.parse(localStorage.getItem('scope_user_profile') || '{}');
    localStorage.setItem('scope_user_profile', JSON.stringify({ ...cached, displayName: newName }));
};

export const updateSeasonData = async (penalty: number, month: string, uid?: string) => {
    const userId = uid || auth.currentUser?.uid;
    
    // Update Local Storage immediately
    const cached = JSON.parse(localStorage.getItem('scope_user_profile') || '{}');
    const newData = { ...cached, seasonPenalty: penalty, lastActiveMonth: month };
    localStorage.setItem('scope_user_profile', JSON.stringify(newData));

    if (!userId) return;

    // Update Firestore
    const profileRef = doc(db, 'users', userId, 'profile', 'info');
    await setDoc(profileRef, { seasonPenalty: penalty, lastActiveMonth: month }, { merge: true });
};

export const getUserProfile = async () => {
    // Return local cached version immediately if available
    const cachedStr = localStorage.getItem('scope_user_profile');
    const cached = cachedStr ? JSON.parse(cachedStr) : null;

    const user = auth.currentUser;
    if (user) {
        // Fetch fresh data in background
        getDoc(doc(db, 'users', user.uid, 'profile', 'info')).then(snap => {
            if (snap.exists()) {
                const data = snap.data();
                localStorage.setItem('scope_user_profile', JSON.stringify(data));
            }
        }).catch(err => console.warn("Background profile fetch failed", err));
    }

    // Default structure includes new season fields
    return cached || { 
        displayName: user?.displayName || 'Scholar', 
        highestStreak: 0, 
        maxHoursOneDay: 0, 
        totalHoursLifetime: 0,
        seasonPenalty: 0,
        lastActiveMonth: new Date().toISOString().slice(0, 7) // YYYY-MM
    };
};

// --- Backup & Sync Logic ---

export const backupData = async () => {
  const user = auth.currentUser;
  if (!user) throw new Error("User not authenticated");

  // Read raw strings to preserve exact state
  const subjectsStr = localStorage.getItem('scope_data') || '[]';
  const sessionsStr = localStorage.getItem('scope_history') || '[]';
  
  // Calculate Milestones
  let sessions = [];
  try {
      sessions = JSON.parse(sessionsStr);
  } catch(e) {}
  
  const milestones = calculateMilestones(sessions);
  
  // Get existing season data to preserve it during milestone recalc
  const currentProfile = JSON.parse(localStorage.getItem('scope_user_profile') || '{}');
  const seasonData = {
      seasonPenalty: currentProfile.seasonPenalty || 0,
      lastActiveMonth: currentProfile.lastActiveMonth || new Date().toISOString().slice(0, 7)
  };

  // Backup Settings
  const settings = {
      topperBase: localStorage.getItem('scope_topper_base'),
      timerSound: localStorage.getItem('scope_timer_sound'),
      autoSync: localStorage.getItem('scope_auto_sync')
  };

  const data = {
    subjects: subjectsStr,
    sessions: sessionsStr,
    settings: JSON.stringify(settings),
    timestamp: new Date().toISOString()
  };

  // 1. Save Data Backup
  await setDoc(doc(db, 'users', user.uid, 'backup', 'data'), data);
  
  // 2. Save/Update Profile Stats
  await setDoc(doc(db, 'users', user.uid, 'profile', 'info'), {
      ...milestones,
      ...seasonData,
      lastSynced: new Date().toISOString()
  }, { merge: true });
  
  // Update local sync tracker and profile cache
  localStorage.setItem('scope_last_synced', new Date().toLocaleString());
  
  // Update local profile cache with new stats
  localStorage.setItem('scope_user_profile', JSON.stringify({
      ...currentProfile,
      ...milestones,
      ...seasonData
  }));
};

export const checkBackupExists = async (uid?: string) => {
    const userId = uid || auth.currentUser?.uid;
    if (!userId) return null;
    
    try {
        const docRef = doc(db, 'users', userId, 'backup', 'data');
        const docSnap = await getDoc(docRef);
        return docSnap.exists() ? docSnap.data() : null;
    } catch (e) {
        console.error("Error checking backup:", e);
        return null;
    }
};

export const restoreData = async () => {
  const user = auth.currentUser;
  if (!user) throw new Error("User not authenticated");

  // 1. Restore Backup Data
  const docRef = doc(db, 'users', user.uid, 'backup', 'data');
  const docSnap = await getDoc(docRef);

  if (docSnap.exists()) {
    const data = docSnap.data();
    
    if (data.subjects) localStorage.setItem('scope_data', data.subjects);
    if (data.sessions) localStorage.setItem('scope_history', data.sessions);
    
    if (data.settings) {
        try {
            const settings = JSON.parse(data.settings);
            if(settings.topperBase) localStorage.setItem('scope_topper_base', settings.topperBase);
            if(settings.timerSound) localStorage.setItem('scope_timer_sound', settings.timerSound);
            if(settings.autoSync) localStorage.setItem('scope_auto_sync', settings.autoSync);
        } catch (e) {
            console.warn("Failed to parse settings during restore", e);
        }
    }
  } else {
    throw new Error("No backup found in cloud.");
  }

  // 2. Restore Profile Stats
  const profileSnap = await getDoc(doc(db, 'users', user.uid, 'profile', 'info'));
  if (profileSnap.exists()) {
      localStorage.setItem('scope_user_profile', JSON.stringify(profileSnap.data()));
  }

  // Reload the page to apply changes
  window.location.reload();
};

// Helper for Auto-Sync on App Start
export const initAutoSync = () => {
    onAuthStateChanged(auth, (user) => {
        if (user) {
            const autoSync = localStorage.getItem('scope_auto_sync') === 'true';
            if (autoSync) {
                console.log("Auto-syncing...");
                backupData().catch(err => console.error("Auto-sync failed:", err));
            }
        }
    });
};

// Legacy Export compatibility if needed by other components
export const SyncManager = {
    getLastSynced: () => localStorage.getItem('scope_last_synced') || 'Never'
};