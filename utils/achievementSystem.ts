
import { FocusSession, Subject } from '../types';
import { Flame, Zap, Sunrise, Moon, Calendar, Crown, Medal, Trophy, Target, Shield, Sword, Sparkles } from 'lucide-react';

export interface Achievement {
  id: string;
  title: string;
  description: string;
  icon: any;
  isUnlocked: boolean;
  progress: number;
  maxProgress: number;
  tier: 'bronze' | 'silver' | 'gold' | 'platinum' | 'common';
  type: 'fixed' | 'dynamic';
}

/**
 * Calculates Total XP based on Session Duration and Difficulty.
 * Formula: Sum(Minutes * Difficulty)
 * Difficulty is 1-5.
 */
export const calculateTotalXP = (sessions: FocusSession[]) => {
    return sessions.reduce((acc, s) => {
        const minutes = s.durationMinutes || 0;
        const difficulty = s.difficulty || 3;
        return acc + (minutes * difficulty);
    }, 0);
};

/**
 * Calculates the maximum number of hours studied in a single day.
 */
export const calculatePeakDailyHours = (sessions: FocusSession[]) => {
    if (sessions.length === 0) return 0;
    const dailyMap: Record<string, number> = {};
    
    sessions.forEach(s => {
        const d = new Date(s.timestamp);
        // Key: YYYY-MM-DD
        const key = `${d.getFullYear()}-${d.getMonth()}-${d.getDate()}`;
        dailyMap[key] = (dailyMap[key] || 0) + (s.durationMinutes || 0);
    });

    const maxMinutes = Math.max(0, ...Object.values(dailyMap));
    return Math.round((maxMinutes / 60) * 10) / 10;
};

export const calculateAchievements = (sessions: FocusSession[], subjects: Subject[]): Achievement[] => {
    const achievements: Achievement[] = [];
    const now = new Date();
    const totalXP = calculateTotalXP(sessions);

    // --- Helpers ---
    const sortedSessions = [...sessions].sort((a,b) => b.timestamp - a.timestamp); // Newest first

    // Calculate Current Streak
    let currentStreak = 0;
    if (sortedSessions.length > 0) {
        const today = new Date().setHours(0,0,0,0);
        const lastSessionDate = new Date(sortedSessions[0].timestamp).setHours(0,0,0,0);
        
        // If last session was today or yesterday, streak is alive
        if (lastSessionDate === today || lastSessionDate === today - 86400000) {
            currentStreak = 1;
            let checkDate = lastSessionDate;
            
            const daysWithSessions = new Set(sessions.map(s => new Date(s.timestamp).setHours(0,0,0,0)));
            
            while (true) {
                const prevDate = checkDate - 86400000;
                if (daysWithSessions.has(prevDate)) {
                    currentStreak++;
                    checkDate = prevDate;
                } else {
                    break;
                }
            }
        }
    }

    // Weekend Warrior Logic (Sat & Sun in last 7 days)
    const oneWeekAgo = now.getTime() - (7 * 24 * 60 * 60 * 1000);
    const recentSessions = sessions.filter(s => s.timestamp >= oneWeekAgo);
    const hasSaturday = recentSessions.some(s => new Date(s.timestamp).getDay() === 6);
    const hasSunday = recentSessions.some(s => new Date(s.timestamp).getDay() === 0);

    // --- PART A: Rank Achievements (XP Based) ---

    // 1. Novice
    achievements.push({
        id: 'rank_novice',
        title: 'Novice',
        description: 'Reach 1,000 Total XP.',
        icon: Shield,
        isUnlocked: totalXP >= 1000,
        progress: totalXP,
        maxProgress: 1000,
        tier: 'common',
        type: 'fixed'
    });

    // 2. Apprentice
    achievements.push({
        id: 'rank_apprentice',
        title: 'Apprentice',
        description: 'Reach 5,000 Total XP.',
        icon: Sword,
        isUnlocked: totalXP >= 5000,
        progress: totalXP,
        maxProgress: 5000,
        tier: 'bronze',
        type: 'fixed'
    });

    // 3. Adept
    achievements.push({
        id: 'rank_adept',
        title: 'Adept',
        description: 'Reach 10,000 Total XP.',
        icon: Sparkles,
        isUnlocked: totalXP >= 10000,
        progress: totalXP,
        maxProgress: 10000,
        tier: 'silver',
        type: 'fixed'
    });

    // 4. Master
    achievements.push({
        id: 'rank_master',
        title: 'Master',
        description: 'Reach 50,000 Total XP.',
        icon: Crown,
        isUnlocked: totalXP >= 50000,
        progress: totalXP,
        maxProgress: 50000,
        tier: 'gold',
        type: 'fixed'
    });

    // --- PART B: Endurance & Time ---

    // 5. First Step
    achievements.push({
        id: 'first_step',
        title: 'First Step',
        description: 'Complete at least 1 session.',
        icon: Target,
        isUnlocked: sessions.length >= 1,
        progress: sessions.length,
        maxProgress: 1,
        tier: 'common',
        type: 'fixed'
    });

    // 6. Ignition (Streak >= 3)
    achievements.push({
        id: 'ignition',
        title: 'Ignition',
        description: 'Maintain a 3-day streak.',
        icon: Flame,
        isUnlocked: currentStreak >= 3,
        progress: currentStreak,
        maxProgress: 3,
        tier: 'bronze',
        type: 'fixed'
    });

    // 7. Iron Will (Streak >= 14)
    achievements.push({
        id: 'iron_will',
        title: 'Iron Will',
        description: 'Maintain a 14-day streak.',
        icon: Zap, 
        isUnlocked: currentStreak >= 14,
        progress: currentStreak,
        maxProgress: 14,
        tier: 'gold',
        type: 'fixed'
    });

    // 8. Early Bird (5am - 8am)
    const earlyBirdCount = sessions.filter(s => {
        const h = new Date(s.timestamp).getHours();
        return h >= 5 && h < 8;
    }).length;
    achievements.push({
        id: 'early_bird',
        title: 'Early Bird',
        description: 'Complete a session between 5 AM and 8 AM.',
        icon: Sunrise,
        isUnlocked: earlyBirdCount > 0,
        progress: earlyBirdCount,
        maxProgress: 1,
        tier: 'bronze',
        type: 'fixed'
    });

    // 9. Night Watch (1am - 4am)
    const nightWatchCount = sessions.filter(s => {
        const h = new Date(s.timestamp).getHours();
        return h >= 1 && h < 4;
    }).length;
    achievements.push({
        id: 'night_watch',
        title: 'Night Watch',
        description: 'Complete a session between 1 AM and 4 AM.',
        icon: Moon,
        isUnlocked: nightWatchCount > 0,
        progress: nightWatchCount,
        maxProgress: 1,
        tier: 'bronze',
        type: 'fixed'
    });

    // 10. Hyperfocus (Session >= 4h)
    const longSessionCount = sessions.filter(s => s.durationMinutes >= 240).length;
    achievements.push({
        id: 'hyperfocus',
        title: 'Hyperfocus',
        description: 'Complete a single session of at least 4 hours.',
        icon: Target,
        isUnlocked: longSessionCount > 0,
        progress: longSessionCount,
        maxProgress: 1,
        tier: 'gold',
        type: 'fixed'
    });

    // 11. Weekend Warrior
    achievements.push({
        id: 'weekend_warrior',
        title: 'Weekend Warrior',
        description: 'Log sessions on both Saturday and Sunday this week.',
        icon: Calendar,
        isUnlocked: hasSaturday && hasSunday,
        progress: (hasSaturday ? 1 : 0) + (hasSunday ? 1 : 0),
        maxProgress: 2,
        tier: 'silver',
        type: 'fixed'
    });

    // --- PART C: Subject Mastery (Dynamic) ---
    subjects.forEach(subject => {
        const subSessions = sessions.filter(s => s.subjectId === subject.id);
        const subMinutes = subSessions.reduce((acc, s) => acc + s.durationMinutes, 0);
        const subHours = subMinutes / 60;

        // Bronze (10h)
        achievements.push({
            id: `sub_${subject.id}_bronze`,
            title: `${subject.name} Bronze`,
            description: `Reach 10 hours in ${subject.name}.`,
            icon: Medal,
            isUnlocked: subHours >= 10,
            progress: Math.floor(subHours),
            maxProgress: 10,
            tier: 'bronze',
            type: 'dynamic'
        });

        // Silver (50h)
        achievements.push({
            id: `sub_${subject.id}_silver`,
            title: `${subject.name} Silver`,
            description: `Reach 50 hours in ${subject.name}.`,
            icon: Trophy,
            isUnlocked: subHours >= 50,
            progress: Math.floor(subHours),
            maxProgress: 50,
            tier: 'silver',
            type: 'dynamic'
        });

        // Gold (100h)
        achievements.push({
            id: `sub_${subject.id}_gold`,
            title: `${subject.name} Gold`,
            description: `Reach 100 hours in ${subject.name}.`,
            icon: Crown,
            isUnlocked: subHours >= 100,
            progress: Math.floor(subHours),
            maxProgress: 100,
            tier: 'gold',
            type: 'dynamic'
        });
    });

    return achievements;
};
