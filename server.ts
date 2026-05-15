import express from "express";
import { createServer as createViteServer } from "vite";
import path from "path";
import { fileURLToPath } from "url";
import dotenv from "dotenv";

dotenv.config();

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);

async function startServer() {
  const app = express();
  const PORT = 3000;

  app.use(express.json());

  // API Routes
  app.get("/api/health", (req, res) => {
    res.json({ status: "ok", timestamp: new Date().toISOString() });
  });

  // Mock Weather API for demonstration if real one fails
  app.get("/api/weather", (req, res) => {
    const { lat, lon } = req.query;
    res.json({
      location: "Sample Village",
      current: {
        temp: 28,
        humidity: 65,
        wind_speed: 12,
        description: "Partly Cloudy",
        rain_chance: 20
      },
      forecast: [
        { day: "Today", recommendation: "Optimal sowing day", rain: false },
        { day: "Tomorrow", recommendation: "Irrigate early morning", rain: false },
        { day: "Monday", recommendation: "Rain expected", rain: true }
      ]
    });
  });

  // Vite middleware for development
  if (process.env.NODE_ENV !== "production") {
    const vite = await createViteServer({
      server: { middlewareMode: true },
      appType: "spa",
    });
    app.use(vite.middlewares);
  } else {
    const distPath = path.join(process.cwd(), "dist");
    app.use(express.static(distPath));
    app.get("*", (req, res) => {
      res.sendFile(path.join(distPath, "index.html"));
    });
  }

  app.listen(PORT, "0.0.0.0", () => {
    console.log(`Raitha-Bharosa Backend running on http://localhost:${PORT}`);
  });
}

startServer();
