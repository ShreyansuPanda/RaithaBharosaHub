import React, { useState } from "react";
import { useTranslation } from "react-i18next";
import { motion, AnimatePresence } from "framer-motion";
import { ChevronRight, ArrowLeft, Check, MapPin, Sprout, TestTube } from "lucide-react";
import { useAuth } from "../context/AuthContext";
import { db } from "../lib/firebase";
import { doc, setDoc } from "firebase/firestore";

interface OnboardingProps {
  onComplete: () => void;
}

const steps = ["language", "profile", "crop", "soil"];

const Onboarding: React.FC<OnboardingProps> = ({ onComplete }) => {
  const { t, i18n } = useTranslation();
  const { user } = useAuth();
  const [stepIndex, setStepIndex] = useState(0);
  const [formData, setFormData] = useState({
    name: user?.displayName || "",
    language: i18n.language,
    cropType: "",
    soilType: "",
    village: "",
    landSize: ""
  });

  const next = () => {
    if (stepIndex < steps.length - 1) setStepIndex(stepIndex + 1);
    else handleFinish();
  };

  const back = () => {
    if (stepIndex > 0) setStepIndex(stepIndex - 1);
  };

  const handleFinish = async () => {
    if (!user) return;
    try {
      await setDoc(doc(db, "users", user.uid), {
        ...formData,
        uid: user.uid,
        createdAt: new Date().toISOString()
      });
      localStorage.setItem(`onboarded_${user.uid}`, "true");
      onComplete();
    } catch (err) {
      console.error(err);
      alert("Error saving your profile.");
    }
  };

  const currentStep = steps[stepIndex];

  return (
    <div className="h-screen flex flex-col bg-white max-w-md mx-auto relative overflow-hidden">
      {/* Progress Bar */}
      <div className="flex w-full h-1 bg-slate-100">
        <motion.div 
          className="bg-green-500 h-full"
          animate={{ width: `${((stepIndex + 1) / steps.length) * 100}%` }}
        />
      </div>

      <header className="p-6">
        {stepIndex > 0 && (
          <button onClick={back} className="text-slate-400 mb-4 flex items-center gap-1">
            <ArrowLeft className="w-4 h-4" /> {t("actions.back")}
          </button>
        )}
        <h2 className="text-2xl font-bold text-slate-800">
          {t(`onboarding.${currentStep === 'profile' ? 'enter_name' : currentStep}`)}
        </h2>
      </header>

      <main className="flex-1 p-6 overflow-y-auto">
        <AnimatePresence mode="wait">
          <motion.div
            key={currentStep}
            initial={{ opacity: 0, x: 20 }}
            animate={{ opacity: 1, x: 0 }}
            exit={{ opacity: 0, x: -20 }}
            className="space-y-6"
          >
            {currentStep === "language" && (
              <div className="grid grid-cols-1 gap-4">
                {["en", "kn"].map((lang) => (
                  <button
                    key={lang}
                    onClick={() => {
                      i18n.changeLanguage(lang);
                      setFormData(prev => ({ ...prev, language: lang }));
                      next();
                    }}
                    className={`p-6 rounded-2xl border-2 text-xl font-bold transition-all ${
                      i18n.language === lang ? "border-green-500 bg-green-50 text-green-700" : "border-slate-100 text-slate-600"
                    }`}
                  >
                    {lang === "en" ? "English" : "ಕನ್ನಡ"}
                  </button>
                ))}
              </div>
            )}

            {currentStep === "profile" && (
              <div className="space-y-4">
                <input
                  type="text"
                  placeholder={t("onboarding.enter_name")}
                  value={formData.name}
                  onChange={(e) => setFormData({ ...formData, name: e.target.value })}
                  className="w-full p-4 rounded-xl border-2 border-slate-100 focus:border-green-500 outline-none text-lg"
                />
                <div className="relative">
                  <MapPin className="absolute left-4 top-1/2 -translate-y-1/2 text-slate-400 w-5 h-5" />
                  <input
                    type="text"
                    placeholder={t("onboarding.village")}
                    value={formData.village}
                    onChange={(e) => setFormData({ ...formData, village: e.target.value })}
                    className="w-full p-4 pl-12 rounded-xl border-2 border-slate-100 focus:border-green-500 outline-none text-lg"
                  />
                </div>
                <input
                  type="number"
                  placeholder={t("onboarding.land_size")}
                  value={formData.landSize}
                  onChange={(e) => setFormData({ ...formData, landSize: e.target.value })}
                  className="w-full p-4 rounded-xl border-2 border-slate-100 focus:border-green-500 outline-none text-lg"
                />
                <button 
                  onClick={next}
                  disabled={!formData.name}
                  className="w-full bg-green-600 text-white py-4 rounded-xl font-bold disabled:opacity-50"
                >
                  {t("actions.next")}
                </button>
              </div>
            )}

            {currentStep === "crop" && (
              <div className="grid grid-cols-2 gap-4">
                {["paddy", "sugarcane", "ragi", "maize", "wheat", "tomato"].map((crop) => (
                  <button
                    key={crop}
                    onClick={() => {
                      setFormData({ ...formData, cropType: crop });
                    }}
                    className={`p-4 rounded-2xl border-2 flex flex-col items-center gap-2 transition-all ${
                      formData.cropType === crop ? "border-green-500 bg-green-50" : "border-slate-100"
                    }`}
                  >
                    <Sprout className={`w-8 h-8 ${formData.cropType === crop ? "text-green-600" : "text-slate-400"}`} />
                    <span className="font-bold text-slate-700">{t(`crops.${crop}`)}</span>
                  </button>
                ))}
                <button 
                  onClick={next}
                  disabled={!formData.cropType}
                  className="col-span-2 mt-4 bg-green-600 text-white py-4 rounded-xl font-bold disabled:opacity-50"
                >
                  {t("actions.next")}
                </button>
              </div>
            )}

            {currentStep === "soil" && (
              <div className="space-y-4">
                <div className="grid grid-cols-1 gap-3">
                  {["clay", "sandy", "loamy", "black", "red"].map((soil) => (
                    <button
                      key={soil}
                      onClick={() => setFormData({ ...formData, soilType: soil })}
                      className={`p-4 rounded-xl border-2 text-left flex items-center justify-between px-6 ${
                        formData.soilType === soil ? "border-green-500 bg-green-50" : "border-slate-100"
                      }`}
                    >
                      <span className="font-bold text-slate-700">{t(`soil.${soil}`)}</span>
                      {formData.soilType === soil && <Check className="text-green-600" />}
                    </button>
                  ))}
                </div>
                <button 
                  onClick={handleFinish}
                  disabled={!formData.soilType}
                  className="w-full bg-green-800 text-white py-4 rounded-xl font-bold flex items-center justify-center gap-2"
                >
                  {t("onboarding.finish")} <ChevronRight className="w-5 h-5" />
                </button>
              </div>
            )}
          </motion.div>
        </AnimatePresence>
      </main>
    </div>
  );
};

export default Onboarding;
