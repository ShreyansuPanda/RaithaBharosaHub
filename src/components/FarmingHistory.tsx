import React, { useState, useEffect } from "react";
import { useTranslation } from "react-i18next";
import { motion } from "framer-motion";
import { History, TrendingUp, Filter, Search } from "lucide-react";
import { useAuth } from "../context/AuthContext";
import { db } from "../lib/firebase";
import { collection, query, orderBy, getDocs } from "firebase/firestore";

const FarmingHistory: React.FC = () => {
  const { t } = useTranslation();
  const { user } = useAuth();
  const [logs, setLogs] = useState<any[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    async function fetchLogs() {
      if (!user) return;
      try {
        const q = query(
          collection(db, "users", user.uid, "farming_logs"),
          orderBy("date", "desc")
        );
        const snapshot = await getDocs(q);
        setLogs(snapshot.docs.map(doc => ({ id: doc.id, ...doc.data() })));
      } catch (err) {
        console.error(err);
      } finally {
        setLoading(false);
      }
    }
    fetchLogs();
  }, [user]);

  return (
    <div className="space-y-6">
      <header className="flex items-center justify-between">
        <h2 className="text-2xl font-bold text-slate-800">Farming History</h2>
        <button className="bg-slate-100 p-2 rounded-full text-slate-600">
          <Filter className="w-5 h-5" />
        </button>
      </header>

      <div className="relative">
        <Search className="absolute left-4 top-1/2 -translate-y-1/2 text-slate-400 w-5 h-5" />
        <input 
          type="text" 
          placeholder="Search activities..."
          className="w-full p-4 pl-12 bg-white border border-slate-100 rounded-2xl outline-none focus:border-green-500 shadow-sm"
        />
      </div>

      {loading ? (
        <div className="space-y-4">
          {[1,2,3].map(i => <div key={i} className="h-24 bg-slate-100 rounded-2xl animate-pulse" />)}
        </div>
      ) : logs.length === 0 ? (
        <div className="text-center py-12">
          <div className="bg-slate-50 w-20 h-20 rounded-full flex items-center justify-center mx-auto mb-4">
            <History className="w-10 h-10 text-slate-300" />
          </div>
          <p className="text-slate-500">No activities recorded yet.</p>
        </div>
      ) : (
        <div className="space-y-4">
          {logs.map((log, idx) => (
            <motion.div
              key={log.id}
              initial={{ x: -20, opacity: 0 }}
              animate={{ x: 0, opacity: 1 }}
              transition={{ delay: idx * 0.1 }}
              className="bg-white p-5 rounded-3xl border border-slate-100 shadow-sm flex items-start gap-4"
            >
              <div className="bg-green-50 p-3 rounded-2xl text-green-600">
                <TrendingUp className="w-6 h-6" />
              </div>
              <div className="flex-1">
                <div className="flex justify-between items-start mb-1">
                  <h4 className="font-bold text-slate-800">{log.activity}</h4>
                  <span className="text-[10px] bg-slate-100 text-slate-400 px-2 py-0.5 rounded-full">
                    {new Date(log.date).toLocaleDateString()}
                  </span>
                </div>
                <p className="text-sm text-slate-500 line-clamp-2">{log.notes || "No notes provided."}</p>
                <div className="mt-2 flex items-center gap-2">
                  <span className="text-[10px] font-bold text-green-600 bg-green-50 px-2 py-0.5 rounded-md">
                    {log.crop}
                  </span>
                  {log.yieldEstimation && (
                    <span className="text-[10px] font-bold text-blue-600 bg-blue-50 px-2 py-0.5 rounded-md">
                      Yield: {log.yieldEstimation} quintals
                    </span>
                  )}
                </div>
              </div>
            </motion.div>
          ))}
        </div>
      )}
    </div>
  );
};

export default FarmingHistory;
