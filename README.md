# Fitness (personal Android app)

Workouts, nutrition tracking, meal planning and body-fat tracking in one app. Everything is stored on the phone.

## Install / update
Each push to `main` makes GitHub Actions build the APK and attach it to the **Latest build** release:
`Releases → Latest build → FitnessApp.apk`. Open the APK on your phone to install. Builds are signed
with the same key every time, so a new build installs over the old one and keeps your data.

## Features
- **Today**: calorie ring, macro progress, today's planned meals (one-tap log), next workout, body stats.
- **Food**: diary by day and meal. Add foods by:
  - **Search**: USDA FoodData Central and Open Food Facts together
  - **Barcode scan**: Google code scanner + Open Food Facts (no camera permission needed)
  - **AI photo**: snap your plate and Claude estimates each item (needs a Claude API key in Settings)
  - **Manual** entry and **Recent** foods
- **Meals**: 21 built-in recipes plus your own. Weekly meal plan with auto-fill toward your calorie target, and a shopping list.
- **Train**: Planet Fitness plans (Beginner Full Body, Upper/Lower, Push/Pull/Legs, Strength + Cardio, 30-Min Express) plus a home bodyweight plan.
  - Each exercise lists a swap for when the machine is taken
  - The logger pre-fills your last weights and has a rest timer
  - History with volume
  - **Soreness-aware**: tracks which muscles each workout hit and how long they need to recover (24–72 h, depending on sets). If your next plan day would hit sore muscles, the app offers another plan day that trains recovered muscles instead, and the skipped day stays next in line. Tap any muscle to mark it still sore or feeling fine.
- **Body**: U.S. Navy tape-measure body fat %, weight and body-fat trend charts, and private progress photos with side-by-side compare.
- **Settings**: profile, activity level, goal (cut/maintain/bulk) → Mifflin–St Jeor targets; API keys; JSON backup and restore.

## Notes
- Body fat from the Navy method is an estimate (about ±3–4% vs DEXA). It's best for watching your trend.
- `keystore/fitness.jks` is a personal signing key committed so CI builds stay installable as updates. Keep this repo private.
- Stack: Kotlin, Jetpack Compose (Material 3), kotlinx.serialization, Coil, ML Kit code scanner. Built with Gradle 8.11 / AGP 8.7.
