# API Documentation - Raitha-Bharosa Hub

## 🛠 Base URL
During development: `http://localhost:3000/api`
Production: `https://[APP_URL]/api`

## 📡 Endpoints

### 1. Health Check
`GET /api/health`
- **Description**: Returns the status of the backend server.
- **Response**: `{ "status": "ok", "timestamp": "ISO-8601" }`

### 2. Weather Proxy
`GET /api/weather`
- **Description**: Fetches current weather and 3-day forecast for the user's location.
- **Query Params**: `lat`, `lon` (optional)
- **Response**:
```json
{
  "location": "Village Name",
  "current": { "temp": 28, "humidity": 60, ... },
  "forecast": [ ... ]
}
```

### 3. AI Recommendation (Client-Side)
*Note: This utilizes the Gemini SDK via `src/services/geminiService.ts`*
- **Function**: `getSowingRecommendation(crop, soil, weather)`
- **Input**: Objects containing crop type, NPK levels, and weather metrics.
- **Output**: JSON object with `sowingIndex`, `riskLevel`, and `calendar`.

## 🗄 Database Patterns

### Firestore Collections
- `/users/{userId}`: Root profile for each farmer.
- `/users/{userId}/soil_records/{id}`: Document for each soil test result.
- `/users/{userId}/farming_logs/{id}`: History of seasonal activities.

## 🔐 Security & Auth
- All requests must be authenticated via Firebase Auth.
- Authorization is handled at the database level via `firestore.rules`.
