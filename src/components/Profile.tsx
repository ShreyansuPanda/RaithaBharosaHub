import React, { useState, useEffect } from "react";
import { useTranslation } from "react-i18next";
import { motion } from "framer-motion";
import { User as UserIcon, Sprout, MapPin, Globe, Save, LogOut, Check } from "lucide-react";
import { useAuth } from "../context/AuthContext";
import { db, auth } from "../lib/firebase";
import { doc, getDoc, updateDoc } from "firebase/firestore";

const Profile: React.FC = () => {
  const { t, i18n } = useTranslation();
  const { user } = useAuth();
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [formData, setFormData] = useState({
    name: "",
    cropType: "",
    soilType: "",
    village: "",
    language: i18n.language
  });

  useEffect(() => {
    async function fetchProfile() {
      if (!user) return;
      try {
        const uDoc = await getDoc(doc(db, "users", user.uid));
        if (uDoc.exists()) {
          const data = uDoc.data();
          setFormData({
            name: data.name || "",
            cropType: data.cropType || "",
            soilType: data.soilType || "",
            village: data.village || "",
            language: data.language || i18n.language
          });
        }
      } catch (err) {
        console.error(err);
      } finally {
        setLoading(false);
      }
    }
    fetchProfile();
  }, [user]);

  const handleSave = async () => {
    if (!user) return;
    setSaving(true);
    try {
      await updateDoc(doc(db, "users", user.uid), formData);
      i18n.changeLanguage(formData.language);
      alert("Profile updated successfully!");
    } catch (err) {
      console.error(err);
      alert("Failed to update profile.");
    } finally {
      setSaving(false);
    }
  };

  const cropOptions = ["paddy", "sugarcane", "ragi", "maize", "wheat", "tomato"];
  const soilOptions = ["clay", "sandy", "loamy", "black", "red"];

  if (loading) return <div className="p-8 animate-pulse space-y-4">
    <div className="w-24 h-24 bg-slate-200 rounded-full mx-auto" />
    <div className="h-10 bg-slate-100 rounded-xl" />
    <div className="h-10 bg-slate-100 rounded-xl" />
  </div>;

  return (
    <div className="space-y-6 pb-20">
      <header className="text-center pt-4">
        <div className="w-24 h-24 bg-green-100 rounded-full flex items-center justify-center mx-auto mb-4 border-4 border-white shadow-lg">
          <UserIcon className="w-12 h-12 text-green-600" />
        </div>
        <h2 className="text-2xl font-bold text-slate-800">{formData.name || "Farmer"}</h2>
        <p className="text-slate-500 text-sm">{user?.email}</p>
      </header>

      <div className="space-y-4">
        {/* Basic Info */}
        <div className="bg-white p-5 rounded-3xl border border-slate-100 shadow-sm space-y-4">
          <label className="block">
            <span className="text-xs font-bold text-slate-400 uppercase ml-1">Full Name</span>
            <input 
              type="text" 
              value={formData.name}
              onChange={(e) => setFormData({...formData, name: e.target.value})}
              className="w-full mt-1 p-3 bg-slate-50 border-none rounded-xl focus:ring-2 focus:ring-green-500 outline-none"
            />
          </label>
          <label className="block">
            <span className="text-xs font-bold text-slate-400 uppercase ml-1">Village</span>
            <div className="relative mt-1">
              <MapPin className="absolute left-3 top-1/2 -translate-y-1/2 w-4 h-4 text-slate-400" />
              <input 
                type="text" 
                value={formData.village}
                onChange={(e) => setFormData({...formData, village: e.target.value})}
                className="w-full p-3 pl-10 bg-slate-50 border-none rounded-xl focus:ring-2 focus:ring-green-500 outline-none"
              />
            </div>
          </label>
        </div>

        {/* Crop & Soil Selection */}
        <div className="bg-white p-5 rounded-3xl border border-slate-100 shadow-sm space-y-4">
          <div>
            <span className="text-xs font-bold text-slate-400 uppercase ml-1">Primary Crop</span>
            <div className="flex flex-wrap gap-2 mt-2">
              {cropOptions.map(crop => (
                <button
                  key={crop}
                  onClick={() => setFormData({...formData, cropType: crop})}
                  className={`px-4 py-2 rounded-full text-sm font-bold transition-all ${
                    formData.cropType === crop ? "bg-green-600 text-white shadow-md" : "bg-slate-50 text-slate-500"
                  }`}
                >
                  {t(`crops.${crop}`)}
                </button>
              ))}
            </div>
          </div>

          <div>
            <span className="text-xs font-bold text-slate-400 uppercase ml-1">Soil Type</span>
            <div className="flex flex-wrap gap-2 mt-2">
              {soilOptions.map(soil => (
                <button
                  key={soil}
                  onClick={() => setFormData({...formData, soilType: soil})}
                  className={`px-4 py-2 rounded-full text-sm font-bold transition-all ${
                    formData.soilType === soil ? "bg-amber-600 text-white shadow-md" : "bg-slate-50 text-slate-500"
                  }`}
                >
                  {t(`soil.${soil}`)}
                </button>
              ))}
            </div>
          </div>
        </div>

        {/* Language Preference */}
        <div className="bg-white p-5 rounded-3xl border border-slate-100 shadow-sm">
          <span className="text-xs font-bold text-slate-400 uppercase ml-1">App Language</span>
          <div className="flex gap-4 mt-3">
            <button 
              onClick={() => setFormData({...formData, language: "en"})}
              className={`flex-1 p-3 rounded-2xl border-2 flex items-center justify-center gap-2 font-bold ${formData.language === "en" ? "border-green-600 bg-green-50 text-green-700" : "border-slate-100 text-slate-500"}`}
            >
              English {formData.language === "en" && <Check className="w-4 h-4" />}
            </button>
            <button 
              onClick={() => setFormData({...formData, language: "kn"})}
              className={`flex-1 p-3 rounded-2xl border-2 flex items-center justify-center gap-2 font-bold ${formData.language === "kn" ? "border-green-600 bg-green-50 text-green-700" : "border-slate-100 text-slate-500"}`}
            >
              ಕನ್ನಡ {formData.language === "kn" && <Check className="w-4 h-4" />}
            </button>
          </div>
        </div>

        <button 
          onClick={handleSave}
          disabled={saving}
          className="w-full bg-green-600 text-white py-4 rounded-3xl font-black shadow-lg shadow-green-100 flex items-center justify-center gap-2"
        >
          <Save className="w-5 h-5" />
          {saving ? "UPDATING..." : "UPDATE ACCOUNT"}
        </button>

        <button 
          onClick={() => auth.signOut()}
          className="w-full flex items-center justify-center gap-2 py-4 text-red-500 font-bold"
        >
          <LogOut className="w-5 h-5" /> Sign Out
        </button>
      </div>
    </div>
  );
};

export default Profile;
