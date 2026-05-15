import React, { useState, useEffect } from "react";
import { useTranslation } from "react-i18next";
import { motion } from "framer-motion";
import { 
  TrendingUp, 
  AlertTriangle, 
  CheckCircle2, 
  CloudRain, 
  Thermometer, 
  Droplets, 
  Wind,
  Sparkles,
  ChevronRight,
  Calendar,
  Volume2
} from "lucide-react";
import { PieChart, Pie, Cell, ResponsiveContainer } from "recharts";
import { getSowingRecommendation } from "../services/geminiService";
import { useAuth } from "../context/AuthContext";
import { db } from "../lib/firebase";
import { doc, getDoc, collection, query, orderBy, limit, getDocs } from "firebase/firestore";

import { speak } from "./VoiceAssistant";

const Dashboard: React.FC = () => {
  const { t, i18n } = useTranslation();
  const { user } = useAuth();
  const [loading, setLoading] = useState(true);
  const [data, setData] = useState<any>(null);
  const [userData, setUserData] = useState<any>(null);

  const handleSpeak = () => {
    if (data?.recommendation) {
      speak(data.recommendation, i18n.language);
    }
  };

  useEffect(() => {
    async function fetchData() {
      if (!user) return;
      try {
        const uDoc = await getDoc(doc(db, "users", user.uid));
        const uData = uDoc.data();
        setUserData(uData);

        // Fetch latest soil record
        const soilQuery = query(
          collection(db, "users", user.uid, "soil_records"),
          orderBy("recordedAt", "desc"),
          limit(1)
        );
        const soilSnap = await getDocs(soilQuery);
        const latestSoil = !soilSnap.empty ? soilSnap.docs[0].data() : null;

        // Fetch AI recommendation
        const rec = await getSowingRecommendation(
          uData?.cropType || "Ragi",
          latestSoil || { soilType: uData?.soilType || "Red Soil", nitrogen: 20, phosphorus: 30, potassium: 40, moisture: 45, ph: 6.5 },
          { temp: 28, humidity: 65, rain_chance: 20 },
          i18n.language
        );
        setData(rec);
      } catch (err) {
        console.error(err);
      } finally {
        setLoading(false);
      }
    }
    fetchData();
  }, [user, i18n.language]);

  if (loading) {
    return <div className="space-y-4 animate-pulse">
      <div className="h-48 bg-slate-200 rounded-3xl" />
      <div className="h-24 bg-slate-100 rounded-2xl" />
      <div className="h-24 bg-slate-100 rounded-2xl" />
    </div>;
  }

  const scoreData = [
    { value: data?.sowingIndex || 75 },
    { value: 100 - (data?.sowingIndex || 75) }
  ];

  const COLORS = [
    (data?.sowingIndex || 75) > 70 ? "#16a34a" : (data?.sowingIndex || 75) > 40 ? "#eab308" : "#dc2626",
    "#f1f5f9"
  ];

  return (
    <div className="space-y-6">
      {/* Sowing Index Card */}
      <motion.div 
        initial={{ scale: 0.9, opacity: 0 }}
        animate={{ scale: 1, opacity: 1 }}
        className="bg-white p-6 rounded-[32px] shadow-sm border border-slate-100 flex flex-col items-center"
      >
        <span className="text-slate-500 font-bold uppercase tracking-wider text-xs mb-4">
          {t("dashboard.sowing_index")}
        </span>
        <div className="w-64 h-48 relative mx-auto">
          <ResponsiveContainer width="100%" height="100%">
            <PieChart margin={{ top: 0, right: 0, bottom: 0, left: 0 }}>
              <Pie
                data={scoreData}
                innerRadius={60}
                outerRadius={80}
                startAngle={180}
                endAngle={0}
                paddingAngle={0}
                dataKey="value"
                stroke="none"
              >
                {scoreData.map((entry, index) => (
                  <Cell key={`cell-${index}`} fill={COLORS[index % COLORS.length]} cornerRadius={index === 0 ? 10 : 0} />
                ))}
              </Pie>
            </PieChart>
          </ResponsiveContainer>
          <div className="absolute inset-0 flex flex-col items-center justify-center pt-8">
            <span className="text-4xl font-black text-slate-800">{data?.sowingIndex || 75}%</span>
            <span className={`text-xs font-bold px-2 py-0.5 rounded-full mt-1 ${
              (data?.sowingIndex || 75) > 70 ? "bg-green-100 text-green-700" : "bg-yellow-100 text-yellow-700"
            }`}>
              {data?.riskLevel || "Low Risk"}
            </span>
          </div>
        </div>
        <p className="text-center text-slate-600 mt-2 font-medium">
          {data?.recommendation || "Ideal conditions for sowing today."}
        </p>
        <button 
          onClick={handleSpeak}
          className="mt-4 p-2 bg-green-50 text-green-600 rounded-full hover:bg-green-100 transition-colors"
          title="Speak Recommendation"
        >
          <Volume2 className="w-5 h-5" />
        </button>
      </motion.div>

      {/* Weather Highlights */}
      <div className="grid grid-cols-2 gap-4">
        <div className="bg-blue-50 p-4 rounded-2xl flex items-center gap-3 border border-blue-100">
          <div className="bg-blue-500 p-2 rounded-xl text-white">
            <Thermometer className="w-5 h-5" />
          </div>
          <div>
            <p className="text-xs text-blue-600 font-bold uppercase">{t("dashboard.weather")}</p>
            <p className="text-lg font-bold text-blue-900">28°C</p>
          </div>
        </div>
        <div className="bg-amber-50 p-4 rounded-2xl flex items-center gap-3 border border-amber-100">
          <div className="bg-amber-500 p-2 rounded-xl text-white">
            <CloudRain className="w-5 h-5" />
          </div>
          <div>
            <p className="text-xs text-amber-600 font-bold uppercase">Rain</p>
            <p className="text-lg font-bold text-amber-900">12%</p>
          </div>
        </div>
      </div>

      {/* AI Insights Widget */}
      <section>
        <div className="flex items-center justify-between mb-4">
          <h3 className="text-lg font-bold text-slate-800 flex items-center gap-2">
            <Sparkles className="w-5 h-5 text-amber-500" />
            {t("dashboard.ai_insights")}
          </h3>
          <button className="text-green-600 text-sm font-bold flex items-center">
            View All <ChevronRight className="w-4 h-4" />
          </button>
        </div>
        <div className="space-y-3">
          {data?.insights?.map((insight: string, idx: number) => (
            <motion.div 
              key={idx}
              initial={{ x: -10, opacity: 0 }}
              animate={{ x: 0, opacity: 1 }}
              transition={{ delay: idx * 0.1 }}
              className="bg-white p-4 rounded-2xl border border-slate-100 flex gap-3 shadow-sm"
            >
              <div className="mt-1">
                {(idx % 2 === 0) ? <TrendingUp className="w-5 h-5 text-green-500" /> : <AlertTriangle className="w-5 h-5 text-amber-500" />}
              </div>
              <p className="text-slate-700 text-sm leading-relaxed">{insight}</p>
            </motion.div>
          ))}
        </div>
      </section>

      {/* Calendar Preview */}
      <section>
        <h3 className="text-lg font-bold text-slate-800 flex items-center gap-2 mb-4">
          <Calendar className="w-5 h-5 text-green-600" />
          {i18n.language === 'kn' ? 'ಕೃಷಿ ಕ್ಯಾಲೆಂಡರ್' : 'Krishi Calendar'}
        </h3>
        <div className="bg-white rounded-3xl border border-slate-100 overflow-hidden shadow-sm">
          {data?.calendar?.map((item: any, idx: number) => (
            <div key={idx} className={`p-4 flex items-center justify-between ${idx !== data.calendar.length -1 ? "border-b" : ""}`}>
              <div className="flex items-center gap-3">
                <div className="w-10 h-10 bg-slate-50 rounded-full flex items-center justify-center font-bold text-slate-400 text-sm">
                  {item.day.substring(0,3)}
                </div>
                <span className="text-slate-700 font-medium">{item.activity}</span>
              </div>
              {idx === 0 && <CheckCircle2 className="w-5 h-5 text-green-500" />}
            </div>
          ))}
        </div>
      </section>
    </div>
  );
};

export default Dashboard;
