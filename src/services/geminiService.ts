import { GoogleGenAI } from "@google/genai";

const apiKey = process.env.GEMINI_API_KEY;
if (!apiKey) {
  console.warn("GEMINI_API_KEY is not defined in the environment. AI features will fail.");
}

const ai = new GoogleGenAI({ apiKey: apiKey || "" });

export async function getSowingRecommendation(
  crop: string,
  soilData: any,
  weatherData: any,
  language: string = "en"
) {
  if (!apiKey) {
    return {
      sowingIndex: 0,
      riskLevel: "High",
      recommendation: "AI Configuration Missing. Please check API Key.",
      insights: ["API Key not found. Please configure GEMINI_API_KEY in Secrets."],
      calendar: []
    };
  }

  const prompt = `
    You are an expert Indian Agricultural AI. 
    Analyze the following data for a farmer in India:
    Crop: ${crop}
    Soil: ${JSON.stringify(soilData)}
    Weather: ${JSON.stringify(weatherData)}
    Language Requested: ${language === 'kn' ? 'Kannada' : 'English'}
    
    IMPORTANT: All string values (recommendation, insights, activity, riskLevel) MUST be written in ${language === 'kn' ? 'Kannada' : 'English'}.

    Provide a response in JSON format only (no markdown):
    {
      "sowingIndex": number (0-100),
      "riskLevel": "Low" | "Moderate" | "High",
      "recommendation": "main actionable advice string",
      "insights": ["insight 1", "insight 2"],
      "calendar": [
        {"day": "Monday", "activity": "..."}
      ]
    }
  `;

  try {
    const response = await ai.models.generateContent({
      model: "gemini-2.0-flash",
      contents: prompt,
      config: {
        responseMimeType: "application/json"
      }
    });
    
    return JSON.parse(response.text || "{}");
  } catch (error: any) {
    console.error("Gemini Error:", error);
    // Return a graceful fallback
    return {
      sowingIndex: 50,
      riskLevel: "Moderate",
      recommendation: "Unable to reach AI assistant. Using offline heuristics.",
      insights: ["Check your internet connection or API settings.", "Error: " + (error?.message || "Unknown error")],
      calendar: [
        { day: "Today", activity: "Follow standard seasonal patterns" }
      ]
    };
  }
}

