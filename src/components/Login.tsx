import React from "react";
import { motion } from "framer-motion";
import { Leaf, LogIn } from "lucide-react";
import { signInWithGoogle } from "../lib/firebase";

const Login: React.FC = () => {
  const handleLogin = async () => {
    try {
      await signInWithGoogle();
    } catch (err) {
      alert("Login failed. Please check your connection.");
    }
  };

  return (
    <div className="h-screen w-screen flex flex-col items-center justify-center p-6 bg-gradient-to-br from-green-50 to-green-100 max-w-md mx-auto overflow-hidden">
      <motion.div
        initial={{ scale: 0, rotate: -180 }}
        animate={{ scale: 1, rotate: 0 }}
        transition={{ type: "spring", stiffness: 260, damping: 20 }}
        className="mb-8"
      >
        <div className="bg-green-600 p-6 rounded-3xl shadow-xl">
          <Leaf className="w-20 h-20 text-white" />
        </div>
      </motion.div>

      <motion.div
        initial={{ opacity: 0, y: 20 }}
        animate={{ opacity: 1, y: 0 }}
        transition={{ delay: 0.3 }}
        className="text-center mb-12"
      >
        <h1 className="text-3xl font-bold text-green-900 mb-2">Raitha-Bharosa Hub</h1>
        <p className="text-green-700">Digital companion for Indian farmers</p>
      </motion.div>

      <motion.button
        whileHover={{ scale: 1.05 }}
        whileTap={{ scale: 0.95 }}
        onClick={handleLogin}
        className="w-full bg-white text-slate-800 font-bold py-4 px-6 rounded-2xl shadow-lg flex items-center justify-center gap-3 border border-slate-200"
      >
        <img src="https://www.google.com/favicon.ico" alt="Google" className="w-5 h-5" />
        Sign in with Google
      </motion.button>

      <p className="mt-8 text-xs text-slate-500 text-center uppercase tracking-widest">
        Powered by AI Studio
      </p>
    </div>
  );
};

export default Login;
