# Samachar — नेपाली समाचार App

Nepal ka top news portal haru ko samachar eutai Android app ma, **kunai ads bina** padhna milne app.

## Features
- **Live news** — OnlineKhabar, Setopati, Ratopati, Annapurna Post, Khabarhub, BBC Nepali, DeshSanchar, NepalKhabar ko public RSS feed bata taja samachar
- **आजको मुख्य समाचार** — dherai portal ma aayeko thulo samachar mathi
- **Categories** — राजनीति, समाज, अर्थ, खेलकुद, मनोरञ्जन, प्रदेश, परदेश, अन्तर्राष्ट्रिय
- **Ads-free reader** — font size, dark mode, bookmark, share, सुन्नुहोस् (TTS), source credit + Original link harek samachar ma
- **राशिफल** — daily 12 rashi (srot: Khabarhub), mero rashi save, bihana push
- **परदेश** — AED/QAR/SAR/MYR/USD → NPR calculator (Nepal Rastra Bank official rate), pardesh samachar
- **Daily utility** — sun ko bhau (Hamro Patro), Kathmandu mausam (Open-Meteo), Nepali B.S. date + tithi
- **Notifications** — breaking samachar matra push, bihana 7 baje mukhya samachar digest, quiet hours, category choice (on-device WorkManager check; server FCM push pachhi)
- **Offline** — pachhillo samachar cache, internet nahuda pani padhna milne
- **Search**, saved/bookmark, in-app update (GitHub Releases)

## Sources & credit
Samachar le kunai samachar afai lekhdaina. Sabai samachar sambandhit portal ko public RSS feed bata aauchha, harek samachar ma **mul srot ko naam** ra **Original link** diinchha. Samachar ko sarbadhi­kar sambandhit portal mai rahanchha.
- Rashifal: Khabarhub (jyotish pandit Surya Nath Luitel)
- Binimaya dar: Nepal Rastra Bank
- Mausam: Open-Meteo
- Sun ko bhau: Hamro Patro

## Tech
Kotlin + Jetpack Compose, package `com.arybishal.samachar`, minSdk 26.
Design: approved prototype anusar exact (Mukta + Noto Serif Devanagari font, blue #0B2C5F / red #C8102E) — herau `DESIGN.md`.

## Build
```
./gradlew assembleRelease
```
Release signing key `keystore/` ma chhuttai rakhinchha (git ma chhaina). Update process: `UPDATE_GUIDE.md`.
