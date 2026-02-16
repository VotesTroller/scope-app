

export type UnitType = 'Pages' | 'Modules' | 'Videos' | 'Lines' | 'Problems' | 'Percent';

export interface Task {
  id: string;
  name: string;
  completedUnits: number;
  totalUnits: number;
  unitType: UnitType;
  timeSpentMinutes: number; // For time prediction
  deadline?: number; // Unix timestamp for Target Date
}

export interface Subject {
  id: string;
  name: string;
  color: string; // Hex code or tailwind class reference
  description?: string;
  tasks: Task[];
}

export interface GeminiTaskSuggestion {
  name: string;
  totalUnits: number;
  unitType: UnitType;
}

export interface FocusSession {
  id: string;
  subjectId: string;
  taskId: string;
  durationMinutes: number;
  timestamp: number; // Unix timestamp (Start Time)
  endTime?: number; // Unix timestamp (End Time)
  unitsCompleted: number;
  difficulty: number; // 1-5 rating (1=Easy, 5=Hard)
  hasBeenRevised?: boolean; // NEW: Tracks if this session was reviewed later
  isRevisionSession?: boolean; // NEW: Identifies if this block was a revision session itself
}