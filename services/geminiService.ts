import { GoogleGenAI, Type } from "@google/genai";
import { GeminiTaskSuggestion } from "../types";

const parseSyllabus = async (syllabusText: string): Promise<GeminiTaskSuggestion[]> => {
  if (!process.env.API_KEY) {
    throw new Error("API Key is missing");
  }

  const ai = new GoogleGenAI({ apiKey: process.env.API_KEY });

  const prompt = `
    You are an expert productivity planner. 
    Analyze the following syllabus or course description. 
    Break it down into actionable tracking units (tasks).
    
    For each task:
    1. Give it a concise name.
    2. Estimate the 'totalUnits' required (e.g., number of pages to read, videos to watch). If unknown, make a reasonable estimate based on the context.
    3. Assign a 'unitType' from this list: 'Pages', 'Modules', 'Videos', 'Lines', 'Problems'.
    
    Syllabus Text:
    "${syllabusText}"
  `;

  try {
    const response = await ai.models.generateContent({
      model: 'gemini-2.5-flash',
      contents: prompt,
      config: {
        responseMimeType: "application/json",
        responseSchema: {
          type: Type.ARRAY,
          items: {
            type: Type.OBJECT,
            properties: {
              name: { type: Type.STRING },
              totalUnits: { type: Type.NUMBER },
              unitType: { type: Type.STRING, enum: ['Pages', 'Modules', 'Videos', 'Lines', 'Problems'] }
            },
            required: ['name', 'totalUnits', 'unitType']
          }
        }
      }
    });

    if (response.text) {
      return JSON.parse(response.text) as GeminiTaskSuggestion[];
    }
    return [];
  } catch (error) {
    console.error("Gemini Parsing Error:", error);
    throw error;
  }
};

export const geminiService = {
  parseSyllabus
};
