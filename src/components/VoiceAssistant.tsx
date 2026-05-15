import React, { useState } from "react";
import i18n from "i18next";
import { Mic, MicOff, Volume2 } from "lucide-react";

export const speak = (text: string, lang: string = i18n.language) => {
  const synth = window.speechSynthesis;
  if (!synth) return;
  const utterance = new SpeechSynthesisUtterance(text);
  utterance.lang = lang === "kn" ? "kn-IN" : "en-IN";
  synth.speak(utterance);
};

const VoiceAssistant: React.FC<{ onResult?: (text: string) => void }> = ({ onResult }) => {
  const [isListening, setIsListening] = useState(false);

  const startListening = () => {
    const SpeechRecognition = (window as any).SpeechRecognition || (window as any).webkitSpeechRecognition;
    if (!SpeechRecognition) {
      alert("Voice recognition not supported in this browser.");
      return;
    }

    const recognition = new SpeechRecognition();
    recognition.lang = i18n.language === "kn" ? "kn-IN" : "en-IN";
    recognition.continuous = false;
    recognition.interimResults = false;

    recognition.onstart = () => setIsListening(true);
    recognition.onend = () => setIsListening(false);
    recognition.onerror = () => setIsListening(false);
    
    recognition.onresult = (event: any) => {
      const text = event.results[0][0].transcript;
      if (onResult) onResult(text);
    };

    recognition.start();
  };

  return (
    <button
      onClick={startListening}
      className={`p-3 rounded-full shadow-lg transition-all ${
        isListening ? "bg-red-500 animate-pulse" : "bg-green-600 text-white"
      }`}
    >
      {isListening ? <MicOff className="w-6 h-6 " /> : <Mic className="w-6 h-6" />}
    </button>
  );
};

export default VoiceAssistant;
