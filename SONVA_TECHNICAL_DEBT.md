# SONVA — سجل الديون التقنية والمشكلات المفتوحة (Technical Debt & Issues)

**المرجع:** القسم 12 من `SONVA_DEVELOPMENT_MASTER_PLAN.md`  
**آخر تحديث:** 2026-12-09  
**ملاحظة:** مستند بالكامل على فحص الشيفرة الفعلية قبل أي تعديلات برمجية.

---

## أولوية حرجة / عالية (`P0` – `P1`)

### `TD-001` [`P1` — Resolved / Closed (`RM-02`)] فقدان مواضع استئناف الفيديو بعد إغلاق التطبيق
- **الموقع:** `LegacyFlutterPrefsMigrator.kt`, `MediaModels.kt`, `UserPreferencesRepository.kt`, `VideoPlaybackEngine.kt`, `VideoPlaybackService.kt`, `SonvaApp.kt`, `VideoPositionPersistenceRobolectricTest.kt`
- **الوصف والحل المطبّق:**
  1. إضافة مفتاح `VIDEO_PLAYBACK_POSITIONS_JSON` (`video_playback_positions_v1`) ونموذج `VideoPlaybackPositionEntry` مع دوال القراءة والحفظ والتقليم في `UserPreferencesRepository` (حد أقصى `250` سجلاً بالأحدث عبر `updatedAtMs`، ومسح ذري عند تعطيل `rememberPlaybackPosition`).
  2. إبقاء `lastPositionsMs` كذاكرة سريعة محمية بـ `stateLock` مع تحميل أولي غير حاجب للخيط الرئيسي (`ensureHydrated`) وحفظ متسلسل ومجمّع (`5000ms` أثناء التشغيل، `350ms` لـ `seekTo`/`seekBy`، وحفظ فوري عند الإيقاف المؤقت و`STATE_ENDED` وتبديل القائمة و`stopAndReleaseSession` و`ON_STOP` و`onTaskRemoved`/`onDestroy`).
  3. تصفير المواضع المنتهية أو ضمن آخر `2.5s` واستبعاد المقاطع القصيرة جداً (`< 2501ms`).
  4. **الخصوصية وحدود النطاق:** مواضع فيديوهات `Hidden Vault` تبقى بالذاكرة فقط أثناء الجلسة ومستثناة تماماً من التخزين الدائم والنسخ الاحتياطي؛ كما أن استمرار الموضع عند تغيّر `MediaStore ID` بعد نقل أو إعادة تسمية الملف يظل خارج نطاق `RM-02` وغير محلول ضمنها.
- **التحقق:** نجحت حزمة الاختبارات الكاملة `./gradlew :app:testDebugUnitTest --console=plain` (`37/37` حزمة، `213/213` اختباراً، `0` فشل، `0` أخطاء، `0` تجاوز خلال `57s` — متضمنةً `8/8` اختبارات جديدة في `VideoPositionPersistenceRobolectricTest`)؛ وتبقى اختبارات الأجهزة الفعلية `UNVERIFIED`.
- **المرحلة المرتبطة:** M03 (Video Core)

### `TD-002` [`P1` — Open] تجزؤ نظام النسخ الاحتياطي وفقدان بيانات مستخدم مهمة
- **الموقع:** `UserPreferencesRepository.kt` (`exportFullAppBackupJson`/`importFullAppBackupJson`) و`data/pegel/PegelBackup.kt`
- **الوصف:** يوجد مساران منفصلان لا يغطيان: الترتيب اليدوي للأغاني والفيديوهات، عدادات التشغيل (`playCounts`/`lastPlayedAt`)، صور الخلفية/الأفاتار، موضع/طابور التشغيل، مع عدم وجود بيان واضح للمستخدم حول ما هو مشمول ومستثنى.
- **المرحلة المرتبطة:** M12 (Integration & Data)

### `TD-003` [`P1` — Open] عدم تفعيل محرك الصوت تلقائياً عند اختيار غرفة Reverb وازدواجية `eq_*`
- **الموقع:** `ui/sonva/SonvaAudioScreen.kt:424-426`, `ui/viewmodel/SonvaPlayerViewModel.kt`, `data/pegel/PegelSettingsStore.kt`
- **الوصف:**
  1. `onSelectReverb` لا يستدعي `ensurePegelEnabled()` على عكس باقي مؤثرات `Knobs`.
  2. ما زال `SonvaAudioScreen` يقرأ/يكتب `visualizerStyle` من `eqPrefsState` القديم عبر `SonvaPlayerViewModel` بينما باقي استوديو الصوت يعمل عبر `PegelSoundViewModel`.
- **المرحلة المرتبطة:** M04 / M05 / M06

### `TD-004` [`P1` — Resolved / Closed (`RM-01`)] عدم القدرة على إتمام تشغيل حزمة اختبارات الوحدة `:app:testDebugUnitTest` ضمن المهلة
- **الموقع:** `app/build.gradle.kts` واختبارات `SplashScreenRobolectricTest.kt`, `OrientationLockRobolectricTest.kt`, `StartupActivityRecreationRobolectricTest.kt`, `StartupFlowRobolectricTest.kt`
- **الوصف والحل المطبّق:**
  1. ضبط `maxHeapSize = "2048m"` وحل مسار `maven.repo.local` في `testOptions.unitTests.all` داخل `app/build.gradle.kts`.
  2. استبدال `performScrollTo()` العالقة مع `autoAdvance = false` في `SplashScreenRobolectricTest` بتمرير دلالي صريح مع تحريك ساعة الإطارات.
  3. توحيد تنظيف دورة حياة `DataStore` في `OrientationLockRobolectricTest`, `StartupActivityRecreationRobolectricTest`, `StartupFlowRobolectricTest` (تفريغ `MainLooper` وإعادة ضبط `MediaEngineHolder` وإلغاء `storeJob` مع مهلة صريحة تفشل بصراحة عند التسرب).
- **التحقق:** نجحت 4 تشغيلات متتالية لـ `./gradlew :app:testDebugUnitTest --console=plain` (`36/36` ملفاً، `205/205` اختباراً، `0` فشل، `0` تجاوز) خلال `43s`–`49s`.
- **المرحلة المرتبطة:** M01 / M13

---

## أولوية متوسطة (`P2`)

### `TD-005` [`P2` — Open] شيفرة معزولة أو يتيمة غير متصلة بمسار التنفيذ الفعلي
- **المواقع:**
  - `MediaEngineHolder.kt` (`dspAudioProcessor = SonvaDspAudioProcessor()`, `attachAudioEffects()` المعطّلة عند `usePegelOnly = true`)
  - `SonvaAudioScreen.kt` (منطق وطلب صلاحية `RECORD_AUDIO` و`visualizerNeedsMic` رغم اعتماد `SonvaPcmTapProcessor`)
  - `ui/pegel/` (`PegelSuggestionBanner`, `PegelEqCard`, `PegelCurveView`, `PegelEffectCard` غير مربوطة بأي شاشة نشطة)
  - `AndroidManifest.xml` / `playback/MediaActionReceiver.kt` (أوامر مخصصة لا يستخدمها `PlaybackService` الحالي)
- **المخاطر:** تضليل قراءة البنية وصعوبة الصيانة إذا لم تُحدَّد حالتها (تفعيل أو إزالة بموافقة).
- **المرحلة المرتبطة:** M01 / M04 / M05 / M06 / M09

### `TD-006` [`P2` — Open] غياب التعريب في إشعارات المسارات الجديدة وضعف توحيد Echo
- **الموقع:** `playback/NewAudioMonitorWorker.kt` (`NewAudioNotificationHelper`)
- **الوصف:** عنوان الإشعار ونصه مكتوبان بالإنجليزية مباشرة (`"${newTracks.size} New Tracks Added"`) دون استخدام `SonvaStrings` ثلاثي اللغات (AR/EN/FR).
- **المرحلة المرتبطة:** M09 (Echo)

### `TD-007` [`P2` — Open] تداخل تخزين الحالة بين `MediaPreferences` و`UserPreferencesRepository`
- **المواقع:** `data/preferences/MediaPreferences.kt`, `data/preferences/UserPreferencesRepository.kt`
- **الوصف:** استخدام `SharedPreferences` (`media_prefs`) و`DataStore` (`sonva_prefs`) معاً مع تزامن متقاطع لـ `favorites_ids`، إضافة إلى تخزين خط أساس الإشعارات في ملف `SharedPreferences` ثالث (`sonva_audio_baseline_v1`).
- **المرحلة المرتبطة:** M01 / M12

### `TD-008` [`P2` — Open] تعارض مسارات التوجيه والمشغّل الكامل
- **المواقع:** `MainActivity.kt`, `AndroidManifest.xml`, `ui/SonvaApp.kt`, `ui/navigation/SonvaRoutes.kt`
- **الوصف:** `MainActivity` تفرض `PORTRAIT` مبدئياً ثم تعدله `SonvaApp` ديناميكياً عبر `LaunchedEffect`، كما يوجد `MusicPlayerRoute` في الـ `NavHost` بالتوازي مع تراكب `SonvaMorphPlayerOverlay`.
- **المرحلة المرتبطة:** M01 / M02 / M03

### `TD-009` [`P2` — Open] تضخم بعض الملفات المحورية وغياب فصل طبقة Domain الصريح
- **المواقع:** `MediaEngineHolder.kt`, `SonvaLibraryViewModel.kt`, `SonvaAudioComponents.kt` (1712 سطراً)
- **الوصف:** تجمع ملفات مفردة مسؤوليات كثيرة وحالة متغيرة مشتركة بين الواجهة والخدمة دون عزل واضح، مما يزيد كلفة التعديل والاختبار.
- **المرحلة المرتبطة:** M01

---

## أولوية منخفضة (`P3`)

### `TD-010` [`P3` — Open] ظل `MiniPlayer` المسطّح مقارنة بتوجيه التصميم البارز
- **الموقع:** `ui/components/MiniPlayer.kt:72-73`
- **الوصف:** `Surface` الخاصة بـ `MiniPlayer` تحتوي `shadowElevation = 0.dp`، بينما ينص القسم 7 من الوثيقة الرئيسية على أن البطاقات بما فيها `MiniPlayer` بارزة بظلال خارجية.
- **المرحلة المرتبطة:** M05 / التلميع البصري

### `TD-011` [`P3` — Open] بقايا إعدادات القالب في `build.gradle.kts` و`metadata.json`
- **المواقع:** `app/build.gradle.kts`, `metadata.json`
- **الوصف:** `applicationId` لا يزال `"com.example.native_media_app"`، وإضافة `com.google.gms.google-services` مفعّلة مع تحذير، و`metadata.json` يذكر `MAJOR_CAPABILITY_SERVER_SIDE_GEMINI_API` دون أي ميزة سحابية أو AI في التطبيق.
- **المرحلة المرتبطة:** M01 / M13

### `TD-012` [`P3` — Open] وضوح تسمية رابط الترجمة الخارجي في الكلمات
- **الموقع:** `ui/screens/LyricsScreens.kt` (`lyrics_translate_btn`)
- **الوصف:** يفتح رابط `translate.google.com` خارجياً؛ يلزم التحقق من وضوح التسمية للمستخدم كرابط خارجي وليس ترجمة مدمجة.
- **المرحلة المرتبطة:** M07 (Lyrics / Verse)
