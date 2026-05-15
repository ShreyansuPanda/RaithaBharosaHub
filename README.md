# Raitha-Bharosa Hub
### AI-Powered Smart Sowing Assistant for Indian Farmers

Raitha-Bharosa Hub is a decision support application designed to help Indian farmers identify the best sowing and fertilization actions from crop, soil, and weather signals.

This repository now contains:
- A native Android Studio app in `app/` built with Kotlin and Jetpack Compose.
- The original React/Vite prototype in `src/`.
- Firestore security rules in `firestore.rules`.

## Android Features

- Firebase Auth email/password login and account creation.
- Farmer profile data stored in Firestore.
- Sowing Index dashboard with clear green/red decisions.
- Soil Input Center for N-P-K, pH, and moisture.
- 7-day Krishi Calendar action plan.
- Farming History log for seasonal comparison.
- Kannada/English language preference field.

## Core Features

- **AI Sowing Index**: Suitability score based on crop, weather, and soil data.
- **Localized Farmer Flow**: Simple onboarding with crop, soil, village, and language preference.
- **Krishi Calendar**: 7-day personalized farming planner.
- **Soil Health Tracking**: Log and monitor NPK levels, pH, and moisture.

## Android Tech Stack

- **App**: Kotlin, Jetpack Compose, Material 3.
- **Backend**: Firebase Auth and Firestore.
- **Rules**: Attribute-based Firestore ownership rules.

## Web Prototype Tech Stack

- **Frontend**: React 19, Tailwind CSS 4, Framer Motion, Lucide Icons.
- **Backend**: Express.js mock API.
- **Database**: Firebase Firestore, Firebase Auth.

## Android Setup

See `ANDROID_SETUP.md`.

## Web Prototype Setup

1. Define `GEMINI_API_KEY` if using the prototype AI path.
2. Run `npm install`.
3. Run `npm run dev`.
4. Build with `npm run build`.

## Project Structure

- `/app`: Native Android app.
- `/src`: Original web prototype.
- `/server.ts`: Express backend for the web prototype.
- `/firestore.rules`: Firestore access control rules.

## Security

- Firebase Auth stores user credentials.
- Firestore stores farmer profiles, soil records, and farming history.
- Rules restrict farmers to their own `/users/{uid}` document tree.
