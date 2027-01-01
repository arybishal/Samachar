# Samachar — Locked Design (from approved prototype, Space slug `samachar`)

User approval 2026-12-21: "Mathiko prototype jastae exact same app banau, ezact color,ui,font sab same bujeu".
Extracted by artifact inspection of the prototype source. Match element-by-element; no approximations.
No yellowish/cream anywhere.

## Colors (light)
- blue `#0B2C5F` · blue2 `#14479C` · red `#C8102E` · ink `#16233A` · muted `#64748F`
- line `#E3E9F2` · soft `#EEF3FA` · card `#FFFFFF` · green `#0E7A4F`
- badge soft-red `#FDE8EC` · stars `#E8A100` · switch-off `#C9D5E6`
- hero gradient: transparent `rgba(6,20,45,0)` → `rgba(6,20,45,0.88)`
## Colors (dark) — true black, user-directed 2026-12-22 (v1.1.0; bluish tint removed)
- bg `#000000` · card `#0A0A0A` · ink `#F2F2F2` · muted `#A3A3A3` · line `#262626` · soft `#171717`
- hero card `#111111` · accent blue `#7FB0F5` · red `#C8102E` unchanged
- (superseded v1.0.0 dark: card/bg `#0D1526` etc. — do not use)

## Fonts (bundled, OFL)
- **Mukta** 400/500/600/700/800 — all UI/body text
- **Noto Serif Devanagari** 600/700/800 — logo mark, wordmark, article H1, rashi hero H3

## Logo
38dp tile, radius 11, blue bg, white serif "स", red triangle bottom-right corner (14dp).
Serif wordmark 24sp blue with red full-stop "समाचार।" style; sub-label "SAMACHAR" 11.5sp muted, letter-spacing 0.14em, uppercase. Screen variants: राशिफल/RASHIFAL, परदेश/PARDESH, सुरक्षित/SAVED, सेटिङ/SETTINGS.

## Home (exact order)
Sticky appbar (logo, search, bell+red dot; icon buttons 40dp radius12 soft) → dateline (BS + AD date) →
red BREAKING strip min-height 40, pulse dot, white pill → padding 16/18/26 →
4 utility tiles radius14 (AED rate, gold/tola, Kathmandu weather, BS date/tithi) →
section head 19sp/800 with 4×19 red bar → hero radius20, image 212dp, gradient, red chip,
headline 21sp/1.35/800, meta 12.5sp → wrapping category chips (9, pill, soft, active blue) →
ताजा समाचार + refresh → news items: thumb 96×72 radius13, red cat-tag 11.5sp/800,
title 16.5sp/1.42/700, source meta blue2 → Pardesh banner radius20 image 150, blue chip, rate pill.

## Reader
Top bar back/title/font−/font+/dark (40dp radius12 tools) → hero 222dp → body pad 18/20/30 →
red chip → serif H1 26sp/1.42/800 → lede 17sp/1.7 muted → source card soft radius14
(avatar 36 radius10 blue initial, source name, "Original मा पढ्नुहोस्" blue2) →
actions: सुन्नुहोस् red primary, Save, Share (radius13, min-height 46; saved state blue) →
prose default 17.5sp (range 15–21), line-height 1.85 → dashed no-ads box border `#B9CBE4`,
green shield → सम्बन्धित समाचार list.

## Rashifal
Blue hero radius20 pad18, sun watermark opacity .14, serif H3 23sp → 4-col grid 12 rashi,
soft radius16 min-height 82, symbol 26sp blue2, name 14.5sp, letters 10.5sp, selected red 2dp border,
"मेरो राशि" red badge → detail card border1.5 radius20, symbol box 56 radius17, stars,
text 15.5sp/1.75, 3 lucky boxes, blue button radius14 min-height 52 → morning 7 push switch.

## Pardesh
Blue fx card radius20: currency select AED/QAR/SAR/MYR/USD + amount (white radius13 min-height 52),
translucent result radius14 value 23sp, Nepali digits + Indian grouping → rate rows border1.5
radius16, code tile 42 radius12, value 17sp, green change → Pardesh news list.

## Saved / Settings
Saved list or empty state; nav badge red pill min-width17 height17.
Settings grouped cards border1.5 radius18, rows pad14/15, icon tile 38 radius11.
Push: breaking-only ON, 7am digest ON, quiet hours 10pm–6am OFF, push category chips
(default मुख्य/खेलकुद/परदेश); red push-preview button; reading: dark switch,
font segmented (सानो 16 / मध्यम 17.5 / ठूलो 19.5), offline ON; sources with toggles; about.
Switch 52×31, green on, off `#C9D5E6`, knob 25 white.

## Bottom nav
5 tabs गृह/राशिफल/परदेश/सुरक्षित/सेटिङ, stroke line icons 23dp, label 12sp/700 muted,
active blue with 26×3.5 red bar above, min-height 52, top border.
All icons: 24 viewBox stroke ~2.1 round caps (not filled Material).

## Do NOT carry from prototype
Desktop guide panel, phone frame/notch/fake status bar, प्रोटोटाइप·नमुना badges,
sample notes/labels, hardcoded sample content, seeded saved items, placeholder webp photos.

## v1.2.0 changes (user-directed)
- Card tab/style REMOVED completely; bottom nav: गृह/खेलकुद/राशिफल/पात्रो/उपयोगी/सेटिङ
- Patro = user-selected Prototype A Modern Clean: blue date card (bar, big gate/month,
  BS+AD, red tithi pill, live time) + small Nepali analog clock right; clean white
  calendar card (month nav, Saturday red, today red circle, tithi + AD date small);
  holiday card below. Dark version true black card.
- उपयोगी hub: every tool under category (पैसा र बचत / Document-Visa-श्रम /
  Emergency-स्वास्थ्य / यात्रा-समय / नेपाल-दैनिक / मनोरञ्जन) + search. No loose tools.
- v1.3.0 home-screen widgets (7, resizable, phone+tablet): app design format
  exactly — white radius20 card, line border, 4dp red section bar + bold title,
  soft radius14 tiles, blue patro card, true-black dark variants. RemoteViews.
- v1.3.0 मोबाइल मूल्य in उपयोगी (📱 मोबाइल category): GadgetByte Nepal price
  list, daily auto-refresh cache, source+date labelled unofficial.
- v1.4.0 offline/auto-refresh (2h worker, Offline Pack, library कथा/लेख/
  किताब/धर्म reader). v1.5.0: home dateline beside BS date a soft pill
  chip "📥 X समाचार offline" (tap → Offline screen), AD date + updated
  label below; refresh timing chips २५/४० मिनेट, १/२ घण्टा + charging-only
  toggle in Offline settings card; उपयोगी category "💻 ग्याजेट्स / टेक"
  (ग्याजेट्स, नेपाल टेक, मोबाइल मूल्य) — tech screens reuse SubBar, source
  chips, NewsRow, hero-card phone-price banner, source list card.

- v1.6.0 Nepali voice: reader headline muni TOP ma full-width red
  (radius15, min-height 58) "▶ समाचार सुन्नुहोस् / नेपाली आवाज" button —
  play/pause/preparing state tyahi button ma; prompt/player bar tyasko
  muni, source card ra Save/Share tespachhi. Settings ma "नेपाली आवाज"
  card (download progress/cancel/delete/speed chips/test) ustai card
  design ma. Library reader ma red "🎙 सुन्नुहोस्" button.

- v1.8.0 khelkud: cricket first — next-match hero card (heroCard radius20,
  red countdown pill, front bell icon 42dp radius13 top-right, reminder
  state red), upcoming match cards, recent-5 results with jit/haar badge,
  football upcoming/results, honest empty cards, live red border+badge.
  Match card: title/format blue2, teams left scores right, result bold,
  date (AD+BS+Nepal time) muted. Front icons only, no buried options.

## v1.9.0 Liquid Glass (2026-12-26, user order via MUVI chat)
- iPhone Liquid Glass System from user's LiquidGlassKit (Luma Gallery
  v0.2.0): kit alpha/blur/lens tokens unchanged (Surface .42, Fallback
  .78, Card .66, Panel .72, Chip .58, Dialog .90, Highlight .35,
  Blur 10 / Lens 20/28, button 4/12/24, MinBlur API31, MinLens API33),
  colours adapted to locked navy #0B2C5F / red #C8102E light, true-black
  dark (glass #FAFAFA / #121212). No yellowish.
- Crash-safe topology: ONLY content column recorded (recordBackdrop,
  App.kt); glass top bar + floating bottom nav pill are siblings ABOVE
  it — max 2 real-blur surfaces/screen, never inside recorded layer.
  Cards/chips/search/dialogs/update/toast/player = translucent tint.
- Engine: Kyant0 Backdrop 2.0.2 needs compileSdk 37.2 + Compose 1.13 +
  Kotlin 2.4.21; VM SDK is 37.0, app AGP 8.7.3/Compose 1.7 — so real
  blur is platform recorded-layer (GraphicsLayer + RenderEffect,
  API 31+), lens = scaled edge pass + specular highlight (API 33+),
  same as MUVI Plus. Backdrop © Kyant0 Apache-2.0 credited.
- Settings front: Liquid Glass on/off kill-switch (off = no recording,
  near-opaque) + intensity slider/chips 0.4–1.6. API<31 tint fallback.
- Widgets: RemoteViews, card tint 92% alpha only, no backdrop.

## v2.0.0 Real Liquid Glass + Nepal cricket hub (2026-12-27)
- REAL Kyant0 Backdrop 2.0.2 drawBackdrop blur+lens (kit v2 R1–R14,
  lens 24/36) on glass top bar + floating bottom nav only, siblings
  above layerBackdrop content; content scrolls UNDER bars (home list
  top padding + 110dp bottom clearance). Tint-only (v1.9.1) rejected
  by user: transparent effect must be VISIBLE over news/photo.
  Stack = TechKura-proven: AGP 9.1.1/Kotlin 2.4.10/compileSdk 37.2/
  compose-bom 2026.08.00, AARs vendored app/libs (Apache-2.0).
- STRONG RULE (user 2026-12-27): नेपालको खेल COMPLETELY update —
  every individual player profile देखि सबै, professional sports app
  जस्तै. खेलकुद = Nepal cricket hub: Upcoming | Results | खेलाडी |
  News tabs, Men/Women toggle, match scorecard detail (batting/
  bowling both innings), player profiles (photo/role/styles/recent
  form). Data ESPN site API live (cricinfo HTML Akamai-403 was root
  cause of stale sports); per-section cache merge; never invent
  stats — career stats link out (no live JSON source).
- Morning 7AM WiFi-only fresh replace: WiFi भए मात्र old news delete
  + नयाँ update; WiFi नभए पुरानो सुरक्षित (bookmarks/voice/library
  कहिल्यै delete हुँदैन).

## Taste rules (learn-taste, 2027-01-01 skills comparison)
- No yellowish/cream backgrounds — looks AI-made (user). Blue #0B2C5F / red #C8102E lock.
- Front icons, not hidden options: useful actions visible on front/home.
- Glass = honest tint, never sold as real blur; recorded-layer blur crashed
  launch twice (v1.9.0/v2.0.0) — launch safety beats refraction.
- Chips never wrap (maxLines=1); bars near-opaque, no ghost text through nav.
- Motion: frequent actions no animation; UI <300ms ease-out; press scale 0.97;
  transform/opacity only; reduced-motion respected (v2.0.5 MotionTokens).
- Touch targets >=48dp, TalkBack labels on every icon control (v2.0.5).
