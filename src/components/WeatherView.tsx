import React, { useState, useEffect } from "react";
import { useTranslation } from "react-i18next";
import { 
  CloudRain, 
  Thermometer, 
  Droplets, 
  Wind, 
  Sun, 
  CloudSun,
  MapPin,
  RefreshCw,
  ChevronRight
} from "lucide-react";

interface WeatherData {
  location: string;
  current: {
    temp: number;
    humidity: number;
    wind_speed: number;
    description: string;
    rain_chance: number;
  };
  forecast: Array<{
    day: string;
    recommendation: string;
    rain: boolean;
  }>;
}

const WeatherView: React.FC = () => {
  const { t } = useTranslation();
  const [loading, setLoading] = useState(true);
  const [weather, setWeather] = useState<WeatherData | null>(null);

  const fetchWeather = async () => {
    setLoading(true);
    try {
      const response = await fetch("/api/weather");
      const data = await response.json();
      setWeather(data);
    } catch (err) {
      console.error(err);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchWeather();
  }, []);

  if (loading) {
    return <div className="space-y-4 animate-pulse">
      <div className="h-64 bg-slate-200 rounded-[40px]" />
      <div className="grid grid-cols-2 gap-4">
        <div className="h-32 bg-slate-100 rounded-3xl" />
        <div className="h-32 bg-slate-100 rounded-3xl" />
      </div>
    </div>;
  }

  return (
    <div className="space-y-6 pb-12">
      {/* Current Weather Card */}
      <div className="bg-gradient-to-br from-blue-500 to-blue-700 p-8 rounded-[40px] text-white shadow-xl relative overflow-hidden">
        <div className="absolute -right-8 -top-8 w-40 h-40 bg-white/10 rounded-full blur-3xl" />
        
        <div className="flex items-center justify-between mb-8">
          <div className="flex items-center gap-2">
            <MapPin className="w-5 h-5 text-blue-200" />
            <span className="font-bold text-blue-100 text-lg">{weather?.location}</span>
          </div>
          <button onClick={fetchWeather} className="p-2 bg-white/20 rounded-full hover:bg-white/30 transition-colors">
            <RefreshCw className="w-5 h-5" />
          </button>
        </div>

        <div className="flex items-end justify-between">
          <div>
            <h3 className="text-7xl font-black mb-2">{weather?.current.temp}°</h3>
            <p className="text-xl font-medium text-blue-100">{weather?.current.description}</p>
          </div>
          <div className="bg-white/20 p-4 rounded-3xl backdrop-blur-md">
            <Sun className="w-16 h-16 text-yellow-300" />
          </div>
        </div>

        <div className="grid grid-cols-3 gap-4 mt-12 bg-white/10 p-4 rounded-3xl backdrop-blur-sm">
          <div className="flex flex-col items-center">
            <Droplets className="w-5 h-5 text-blue-200 mb-1" />
            <span className="text-xs font-bold text-blue-100 uppercase">Humidity</span>
            <span className="font-black">{weather?.current.humidity}%</span>
          </div>
          <div className="flex flex-col items-center border-x border-white/10">
            <Wind className="w-5 h-5 text-blue-200 mb-1" />
            <span className="text-xs font-bold text-blue-100 uppercase">Wind</span>
            <span className="font-black">{weather?.current.wind_speed} km/h</span>
          </div>
          <div className="flex flex-col items-center">
            <CloudRain className="w-5 h-5 text-blue-200 mb-1" />
            <span className="text-xs font-bold text-blue-100 uppercase">Rain</span>
            <span className="font-black">{weather?.current.rain_chance}%</span>
          </div>
        </div>
      </div>

      {/* 3-Day Forecast Highlights */}
      <section>
        <h3 className="text-xl font-bold text-slate-800 mb-4 px-2">3-Day Farm Forecast</h3>
        <div className="space-y-4">
          {weather?.forecast.map((fc, idx) => (
            <div key={idx} className="bg-white p-5 rounded-3xl border border-slate-100 shadow-sm flex items-center justify-between">
              <div className="flex items-center gap-4">
                <div className={`w-12 h-12 rounded-2xl flex items-center justify-center ${fc.rain ? "bg-blue-50 text-blue-600" : "bg-amber-50 text-amber-600"}`}>
                  {fc.rain ? <CloudRain className="w-7 h-7" /> : <Sun className="w-7 h-7" />}
                </div>
                <div>
                  <h4 className="font-bold text-slate-800">{fc.day}</h4>
                  <p className="text-xs text-slate-500">{fc.recommendation}</p>
                </div>
              </div>
              <ChevronRight className="text-slate-300" />
            </div>
          ))}
        </div>
      </section>

      {/* Seasonal Alert */}
      <div className="bg-amber-50 p-6 rounded-3xl border border-amber-100 flex gap-4">
        <div className="bg-amber-500 p-3 rounded-2xl h-fit text-white">
          <CloudSun className="w-6 h-6" />
        </div>
        <div>
          <h4 className="font-black text-amber-900 mb-1 leading-none uppercase tracking-wider text-xs">Crop Alert</h4>
          <p className="text-amber-800 text-sm font-medium">Heatwave expected next week. Consider increasing irrigation cycles for Sugarcane.</p>
        </div>
      </div>
    </div>
  );
};

export default WeatherView;
