import React, { useState } from 'react';
import { X, Sparkles, Loader2, Plus } from 'lucide-react';
import { geminiService } from '../services/geminiService';
import { GeminiTaskSuggestion } from '../types';

interface SyllabusParserProps {
  isOpen: boolean;
  onClose: () => void;
  onConfirm: (tasks: GeminiTaskSuggestion[]) => void;
}

const SyllabusParser: React.FC<SyllabusParserProps> = ({ isOpen, onClose, onConfirm }) => {
  const [text, setText] = useState('');
  const [loading, setLoading] = useState(false);
  const [suggestions, setSuggestions] = useState<GeminiTaskSuggestion[]>([]);
  const [error, setError] = useState('');

  if (!isOpen) return null;

  const handleAnalyze = async () => {
    if (!text.trim()) return;
    setLoading(true);
    setError('');
    try {
      const results = await geminiService.parseSyllabus(text);
      setSuggestions(results);
    } catch (err) {
      setError('Failed to analyze syllabus. Please try again.');
    } finally {
      setLoading(false);
    }
  };

  const handleAddAll = () => {
    onConfirm(suggestions);
    onClose();
    setText('');
    setSuggestions([]);
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/60 backdrop-blur-sm">
      <div className="bg-slate-900 rounded-2xl shadow-2xl shadow-black/50 border border-slate-800 w-full max-w-lg max-h-[90vh] overflow-hidden flex flex-col">
        {/* Header */}
        <div className="p-4 border-b border-slate-800 flex justify-between items-center">
          <div className="flex items-center gap-2">
            <Sparkles className="w-5 h-5 text-purple-500" />
            <h2 className="text-lg font-bold text-white">AI Syllabus Parser</h2>
          </div>
          <button onClick={onClose} className="text-slate-500 hover:text-slate-300">
            <X className="w-6 h-6" />
          </button>
        </div>

        {/* Content */}
        <div className="p-6 overflow-y-auto flex-1">
          {suggestions.length === 0 ? (
            <div className="space-y-4">
              <p className="text-sm text-slate-400">
                Paste your course syllabus, project brief, or reading list below. Scope will use AI to break it down into trackable units.
              </p>
              <textarea
                value={text}
                onChange={(e) => setText(e.target.value)}
                placeholder="Example: Read Chapter 1 (30 pages), Watch Lecture 2 (45 mins)..."
                className="w-full h-40 p-3 bg-slate-950 border border-slate-800 rounded-xl focus:outline-none focus:ring-2 focus:ring-purple-500 text-sm resize-none text-white placeholder:text-slate-600"
              />
              {error && <p className="text-xs text-red-400">{error}</p>}
            </div>
          ) : (
            <div className="space-y-3">
              <div className="flex justify-between items-center mb-2">
                <h3 className="font-semibold text-slate-300">Found {suggestions.length} Tasks</h3>
                <button 
                  onClick={() => setSuggestions([])}
                  className="text-xs text-slate-500 hover:text-purple-400"
                >
                  Reset
                </button>
              </div>
              {suggestions.map((t, idx) => (
                <div key={idx} className="flex justify-between items-center p-3 bg-slate-950 rounded-lg border border-slate-800 text-sm">
                  <span className="font-medium text-slate-200 truncate flex-1">{t.name}</span>
                  <span className="text-slate-400 ml-2 whitespace-nowrap bg-slate-900 px-2 py-1 rounded shadow-sm border border-slate-800">
                    {t.totalUnits} {t.unitType}
                  </span>
                </div>
              ))}
            </div>
          )}
        </div>

        {/* Footer */}
        <div className="p-4 border-t border-slate-800 bg-slate-900/50">
          {suggestions.length === 0 ? (
            <button
              onClick={handleAnalyze}
              disabled={loading || !text.trim()}
              className="w-full flex items-center justify-center gap-2 bg-gradient-to-r from-purple-600 to-blue-600 hover:from-purple-500 hover:to-blue-500 text-white font-semibold py-3 px-4 rounded-xl transition-all disabled:opacity-50 disabled:cursor-not-allowed shadow-md"
            >
              {loading ? (
                <>
                  <Loader2 className="w-5 h-5 animate-spin" />
                  Analyzing...
                </>
              ) : (
                <>
                  <Sparkles className="w-5 h-5" />
                  Generate Tasks
                </>
              )}
            </button>
          ) : (
             <button
              onClick={handleAddAll}
              className="w-full flex items-center justify-center gap-2 bg-green-600 hover:bg-green-500 text-white font-semibold py-3 px-4 rounded-xl transition-all shadow-md"
            >
              <Plus className="w-5 h-5" />
              Add {suggestions.length} Tasks
            </button>
          )}
        </div>
      </div>
    </div>
  );
};

export default SyllabusParser;