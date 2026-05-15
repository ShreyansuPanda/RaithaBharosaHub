import React, { useState, useEffect } from "react";
import { AuthProvider, useAuth } from "./context/AuthContext";
import "./i18n/config";
import { useTranslation } from "react-i18next";
import { AnimatePresence, motion } from "framer-motion";
import { 
  Home, 
  Leaf, 
  CloudSun, 
  History, 
  User as UserIcon, 
  PlusCircle, 
  Mic, 
  Settings,
  Languages,
  TestTube2
} from "lucide-react";

// Screens
import Dashboard from "./components/Dashboard";
import Onboarding from "./components/Onboarding";
import SoilInput from "./components/SoilInput";
import FarmingHistory from "./components/FarmingHistory";
import WeatherView from "./components/WeatherView";
import Login from "./components/Login";
import VoiceAssistant from "./components/VoiceAssistant";
import Profile from "./components/Profile";
import { db } from "./lib/firebase";
import { doc, getDoc, updateDoc } from "firebase/firestore";

const AppContent: React.FC = () => {
  const { user, loading } = useAuth();
  const { i18n, t } = useTranslation();
  const [currentTab, setCurrentTab] = useState("dashboard");
  const [onboarded, setOnboarded] = useState(false);

  // Onboarding and Language sync
  useEffect(() => {
    async function loadProfile() {
      if (user) {
        // Check local storage for quick feedback
        const isDone = localStorage.getItem(`onboarded_${user.uid}`);
        setOnboarded(!!isDone);

        // Fetch deep profile including language preference
        try {
          const uDoc = await getDoc(doc(db, "users", user.uid));
          if (uDoc.exists()) {
            const data = uDoc.data();
            if (data.language && data.language !== i18n.language) {
              i18n.changeLanguage(data.language);
            }
            if (!isDone) setOnboarded(true); // Sync local storage if missing
          }
        } catch (err) {
          console.error("Profile sync error:", err);
        }
      }
    }
    loadProfile();
  }, [user, i18n]);

  if (loading) {
    return (
      <div className="h-screen w-screen flex items-center justify-center bg-green-50">
        <motion.div
          animate={{ scale: [1, 1.1, 1] }}
          transition={{ repeat: Infinity, duration: 1.5 }}
        >
          <Leaf className="w-12 h-12 text-green-600" />
        </motion.div>
      </div>
    );
  }

  if (!user) {
    return <Login />;
  }

  if (!onboarded) {
    return <Onboarding onComplete={() => setOnboarded(true)} />;
  }

  const renderContent = () => {
    switch (currentTab) {
      case "dashboard": return <Dashboard />;
      case "input": return <SoilInput />;
      case "weather": return <WeatherView />;
      case "history": return <FarmingHistory />;
      case "profile": return <Profile />;
      default: return <Dashboard />;
    }
  };

  const navItems = [
    { id: "dashboard", icon: Home, label: t("dashboard.sowing_index") },
    { id: "input", icon: TestTube2, label: t("dashboard.soil_health") }, 
    { id: "weather", icon: CloudSun, label: t("dashboard.weather") },
    { id: "history", icon: History, label: t("dashboard.farming_history") },
    { id: "profile", icon: UserIcon, label: t("dashboard.account") }
  ];

  const toggleLanguage = async () => {
    const next = i18n.language === "en" ? "kn" : "en";
    i18n.changeLanguage(next);
    if (user) {
      try {
        await updateDoc(doc(db, "users", user.uid), { language: next });
      } catch (err) {
        console.error("Failed to sync language:", err);
      }
    }
  };

  const handleGlobalVoice = (text: string) => {
    const lower = text.toLowerCase();
    if (lower.includes("weather")) setCurrentTab("weather");
    if (lower.includes("dashboard") || lower.includes("home")) setCurrentTab("dashboard");
    if (lower.includes("soil") || lower.includes("input")) setCurrentTab("input");
    if (lower.includes("history")) setCurrentTab("history");
    if (lower.includes("profile") || lower.includes("account")) setCurrentTab("profile");
  };

  return (
    <div className="flex flex-col h-screen max-w-md mx-auto bg-slate-50 relative overflow-hidden shadow-2xl">
      {/* Top Header */}
      <header className="p-4 bg-white border-b flex items-center justify-between sticky top-0 z-50">
        <h1 className="text-xl font-bold text-green-800 flex items-center gap-2">
          <Leaf className="w-6 h-6" />
          {t("app_name")}
        </h1>
        <div className="flex gap-2">
          <button 
            onClick={toggleLanguage}
            className="p-2 hover:bg-slate-100 rounded-full transition-colors"
          >
            <Languages className="w-5 h-5 text-slate-600" />
          </button>
          <VoiceAssistant onResult={handleGlobalVoice} />
        </div>
      </header>

      {/* Main Content Area */}
      <main className="flex-1 overflow-y-auto pb-24">
        <AnimatePresence mode="wait">
          <motion.div
            key={currentTab}
            initial={{ opacity: 0, y: 10 }}
            animate={{ opacity: 1, y: 0 }}
            exit={{ opacity: 0, y: -10 }}
            transition={{ duration: 0.2 }}
            className="p-4"
          >
            {renderContent()}
          </motion.div>
        </AnimatePresence>
      </main>

      {/* Bottom Navigation */}
      <nav className="fixed bottom-0 w-full max-w-md bg-white border-t flex justify-around p-3 z-50">
        {navItems.map(({ id, icon: Icon, label }) => (
          <button
            key={id}
            onClick={() => setCurrentTab(id)}
            className={`flex flex-col items-center gap-1 transition-all ${
              currentTab === id ? "text-green-600 scale-110" : "text-slate-400"
            }`}
          >
            <Icon className="w-6 h-6" />
            <span className="text-[10px] font-medium">{label.split(" ")[0]}</span>
          </button>
        ))}
      </nav>
    </div>
  );
};

export default function App() {
  return (
    <AuthProvider>
      <AppContent />
    </AuthProvider>
  );
}
