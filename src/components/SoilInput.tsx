import React, { useState, useEffect } from "react";
import { useTranslation } from "react-i18next";
import { motion } from "framer-motion";
import { Save, TestTube2, Droplets, FlaskConical, Scale, Mic } from "lucide-react";
import { useAuth } from "../context/AuthContext";
import { db } from "../lib/firebase";
import { collection, addDoc, query, orderBy, limit, getDocs } from "firebase/firestore";
import VoiceAssistant from "./VoiceAssistant";

const SoilInput: React.FC = () => {
  const { t } = useTranslation();
  const { user } = useAuth();
  const [loading, setLoading] = useState(false);
  const [formData, setFormData] = useState({
    nitrogen: 20,
    phosphorus: 30,
    potassium: 40,
    ph: 6.5,
    moisture: 45
  });

  useEffect(() => {
    async function fetchLatest() {
      if (!user) return;
      try {
        const q = query(
          collection(db, "users", user.uid, "soil_records"),
          orderBy("recordedAt", "desc"),
          limit(1)
        );
        const snap = await getDocs(q);
        if (!snap.empty) {
          const data = snap.docs[0].data();
          setFormData({
            nitrogen: data.nitrogen || 20,
            phosphorus: data.phosphorus || 30,
            potassium: data.potassium || 40,
            ph: data.ph || 6.5,
            moisture: data.moisture || 45
          });
        }
      } catch (err) {
        console.error("Error fetching latest soil data:", err);
      }
    }
    fetchLatest();
  }, [user]);

  const handleVoiceResult = (text: string) => {
    // Basic parser for voice commands like "Nitrogen 50" or "PH 7"
    const lower = text.toLowerCase();
    if (lower.includes("nitrogen")) {
      const val = parseInt(lower.replace(/[^0-9]/g, ""));
      if (!isNaN(val)) setFormData(p => ({ ...p, nitrogen: val }));
    }
    if (lower.includes("ph")) {
      const val = parseFloat(lower.match(/[0-9.]+/)?.[0] || "");
      if (!isNaN(val)) setFormData(p => ({ ...p, ph: val }));
    }
    if (lower.includes("moisture")) {
      const val = parseInt(lower.replace(/[^0-9]/g, ""));
      if (!isNaN(val)) setFormData(p => ({ ...p, moisture: val }));
    }
  };

  const handleSave = async () => {
    if (!user) return;
    setLoading(true);
    try {
      await addDoc(collection(db, "users", user.uid, "soil_records"), {
        ...formData,
        userId: user.uid,
        recordedAt: new Date().toISOString()
      });
      alert("Soil data saved successfully!");
    } catch (err) {
      console.error(err);
      alert("Failed to save data.");
    } finally {
      setLoading(false);
    }
  };

  const inputs = [
    { id: "nitrogen", label: "Nitrogen (N)", icon: TestTube2, color: "text-blue-500", bg: "bg-blue-50", min: 0, max: 100, unit: "kg/ha" },
    { id: "phosphorus", label: "Phosphorus (P)", icon: FlaskConical, color: "text-purple-500", bg: "bg-purple-50", min: 0, max: 100, unit: "kg/ha" },
    { id: "potassium", label: "Potassium (K)", icon: Scale, color: "text-amber-500", bg: "bg-amber-50", min: 0, max: 100, unit: "kg/ha" },
    { id: "ph", label: "Soil pH", icon: Droplets, color: "text-green-500", bg: "bg-green-50", min: 0, max: 14, step: 0.1, unit: "" },
    { id: "moisture", label: "Moisture", icon: Droplets, color: "text-cyan-500", bg: "bg-cyan-50", min: 0, max: 100, unit: "%" }
  ];

  return (
    <div className="space-y-6">
      <header className="flex items-center justify-between">
        <div>
          <h2 className="text-2xl font-bold text-slate-800">Update Soil Health</h2>
          <p className="text-slate-500 text-sm">Enter the latest lab results or sensor data</p>
        </div>
        <VoiceAssistant onResult={handleVoiceResult} />
      </header>

      <div className="grid grid-cols-1 gap-6">
        {inputs.map((input) => (
          <div key={input.id} className="bg-white p-6 rounded-3xl border border-slate-100 shadow-sm">
            <div className="flex items-center justify-between mb-4">
              <div className="flex items-center gap-3">
                <div className={`${input.bg} p-2 rounded-xl ${input.color}`}>
                  <input.icon className="w-6 h-6" />
                </div>
                <span className="font-bold text-slate-700">{input.label}</span>
              </div>
              <span className="text-xl font-black text-slate-900">
                {(formData as any)[input.id]}
                <span className="text-xs text-slate-400 ml-1">{input.unit}</span>
              </span>
            </div>
            <input
              id={`range-${input.id}`}
              type="range"
              min={input.min}
              max={input.max}
              step={input.step || 1}
              value={(formData as any)[input.id]}
              onChange={(e) => setFormData({ ...formData, [input.id]: parseFloat(e.target.value) })}
              className="w-full h-2 bg-slate-100 rounded-lg appearance-none cursor-pointer accent-green-600"
            />
          </div>
        ))}
      </div>

      <button
        onClick={handleSave}
        disabled={loading}
        className="w-full bg-green-600 text-white py-5 rounded-3xl font-black shadow-xl shadow-green-200 flex items-center justify-center gap-2 sticky bottom-4 z-10"
      >
        <Save className="w-5 h-5" />
        {loading ? "SAVING..." : "SAVE SOIL DATA"}
      </button>
    </div>
  );
};

export default SoilInput;
