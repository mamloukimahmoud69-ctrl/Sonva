# SONVA — سجل التغييرات (Changelog)

**المرجع:** القسم 12 من `SONVA_DEVELOPMENT_MASTER_PLAN.md`  
**الصيغة:** توثيق كل تغيير فعلي في الملفات أو التوثيق مع الأدلة ونتائج التحقق.

---

## [2026-12-09] — تأسيس مرجعية التطوير والوثائق الحاكمة (Baseline Governance Setup)

### التغييرات المنفذة
- إنشاء الملفات المرجعية الخمسة في المجلد الجذري للمشروع دون أي تعديل على ملفات الكود المصدري أو البناء:
  - `SONVA_DEVELOPMENT_MASTER_PLAN.md` (الوثيقة الرئيسية + مصفوفة حالة M01–M13 المحدّثة)
  - `SONVA_DECISIONS.md` (سجل القرارات المعتمدة والمفتوحة)
  - `SONVA_TECHNICAL_DEBT.md` (سجل الديون التقنية المصنفة P1–P3)
  - `SONVA_TEST_REPORT.md` (تقرير نتائج الفحص والبناء والاختبار الفعلي)
  - `SONVA_CHANGELOG.md` (هذا الملف)

### الأساس المرجعي
- فحص شامل لملفات المصدر تحت `app/src/main/java/com/example/`، وملفات الموارد والأصول، وإعدادات `gradle/libs.versions.toml` و`app/build.gradle.kts` و`AndroidManifest.xml` و`metadata.json`.
- **حالة البناء المسجلة:** `compile_applet` نجح سابقاً (دون أي تعديل لاحق على الكود المصدري).
- **حالة الاختبارات المسجلة:** حزمة `:app:testDebugUnitTest` لم تكتمل (تجاوزت المهلة الزمنية `DEADLINE_EXCEEDED`) وتبقى `UNVERIFIED`.

---

## [2026-12-09] — إعداد خارطة التطوير القادمة (Planning Phase — No Code Edits)

### التغييرات المنفذة
- إنشاء الوثيقة التخطيطية `SONVA_NEXT_DEVELOPMENT_ROADMAP.md` في المجلد الجذري للمشروع بناءً على الوثائق المرجعية الخمس وفحص أحدث ملفات الكود (`MediaEngineHolder.kt`, `NewAudioMonitorWorker.kt`, `PegelBackup.kt`, `UserPreferencesRepository.kt`, `SonvaApp.kt`, `LyricsScreens.kt`).
- تصنيف جميع المهام القادمة إلى (إصلاح خلل، استكمال وظيفة ناقصة، تحسين وظيفة موجودة، إضافة وظيفة جديدة، إنشاء نظام جديد) وتنظيمها في 5 مراحل متسلسلة مع الاعتماديات ومعايير القبول والمخاطر.
- **نطاق التعديل:** وثائق التخطيط والسجل فقط؛ **لم يُعدَّل أي ملف كود مصدري أو إعداد بناء**.

---

## [2026-12-09] — تنفيذ وإغلاق `RM-01`: إصلاح واستقرار حزمة اختبارات `:app:testDebugUnitTest` (`TD-004`)

### التغييرات المنفذة (ضمن النطاق المعتمد فقط)
- `app/build.gradle.kts`:
  - ضبط `maxHeapSize = "2048m"` ضمن `testOptions.unitTests.all`.
  - إضافة حل متوافق مع البيئات لـ `maven.repo.local` (التحقق من `-Dmaven.repo.local` ثم `${user.home}/.m2/repository` ثم `MAVEN_REPO_LOCAL` ثم `/home/appuser/.m2/repository` عند احتوائه على حزم Robolectric) لتلافي طلبات الشبكة الفاشلة (`HTTP 429`).
- `app/src/test/java/com/example/SplashScreenRobolectricTest.kt`:
  - استبدال `performScrollTo()` داخل `assertShortOrLandscapeLayoutClean()` (التي كانت تدخل في حلقة لا نهائية عند `mainClock.autoAdvance = false` بسبب رسوميات التمرير المتحركة في `ScrollableKt.semanticsScrollBy`) بالتحقق من `VerticalScrollAxisRange` والترتيب غير المتداخل، ثم التمرير عبر `SemanticsActions.ScrollBy` مع تقدم ساعة الإطارات (`advanceTimeByFrame()` و`advanceTimeBy(1000L, ignoreFrameDuration = true)`).
- `app/src/test/java/com/example/OrientationLockRobolectricTest.kt` و`app/src/test/java/com/example/StartupActivityRecreationRobolectricTest.kt` و`app/src/test/java/com/example/StartupFlowRobolectricTest.kt`:
  - توحيد آلية إنهاء `DataStore` في `closeStoreJob()` عبر: إعادة ضبط `UserPreferencesRepository` و`MediaEngineHolder`، تفريغ `Shadows.shadowOf(app.mainLooper).idle()`، إلغاء `storeJob` مع تفريغ متدرج للـ `MainLooper`، ثم انتظار `withTimeoutOrNull(3_000L) { job.cancelAndJoin() }` مع رمي `AssertionError` صريح وتسجيل خطأ إذا بقيت أي Coroutine معلقة.

### التحقق والنتائج
- `compile_applet`: نجح (`Build succeeded`).
- `./gradlew :app:testDebugUnitTest --console=plain` (دون متغيرات بيئة إضافية):
  - **4 تشغيلات كاملة متتالية:** نجحت جميعها بالكامل خلال **`49s`، `45s`، `46s`، `43s`**.
  - **الإجمالي المؤكد من تقارير XML:** `36` ملف اختبار، `205` اختبارات ناجحة، `0` فشل، `0` أخطاء، `0` تجاوز.
- تم الحفاظ على جميع ملفات التطبيق الإنتاجية ومحرك Pegel دون أي تعديل، وعلى جميع الاختبارات الـ 205 دون تعطيل أو تقليص تغطية.

---

## [2026-12-09] — تنفيذ وإغلاق `RM-02`: الحفظ الدائم لمواضع تشغيل الفيديو عبر DataStore (`TD-001`)

### التغييرات المنفذة (ضمن النطاق المعتمد فقط)
- `app/src/main/java/com/example/data/preferences/LegacyFlutterPrefsMigrator.kt`:
  - إضافة مفتاح DataStore `UserPrefKeys.VIDEO_PLAYBACK_POSITIONS_JSON` (`video_playback_positions_v1`).
- `app/src/main/java/com/example/data/model/MediaModels.kt`:
  - إضافة نموذج `VideoPlaybackPositionEntry(positionMs, durationMs, updatedAtMs)`.
- `app/src/main/java/com/example/data/preferences/UserPreferencesRepository.kt`:
  - إضافة `VideoResumeBootstrapSnapshot` و`videoPlaybackPositionsFlow` ودوال القراءة والحفظ والمسح والتهذيب بحد أقصى `MAX_VIDEO_PLAYBACK_POSITIONS = 250` (LRU حسب `updatedAtMs`).
  - تطبيق المسح الذري لمواضع الفيديو عند تعطيل `rememberPlaybackPosition` في `savePlaybackBehavior(...)`، واستبعاد معرفات الفيديوهات المخفية من `VIDEO_IDENTITY_RECORDS_JSON`.
  - الإبقاء على `exportFullAppBackupJson()` و`importFullAppBackupJson()` دون تضمين مواضع الفيديو.
- `app/src/main/java/com/example/playback/VideoPlaybackEngine.kt`:
  - الإبقاء على `lastPositionsMs` كذاكرة سريعة مسندة بكتابة متسلسلة غير متصادمة (`persistenceScope` + `persistenceMutex` + `NonCancellable`).
  - منع الكتابة كل `250ms` واستبدالها بنقاط تحقق كل `5000ms` وإرجاء `350ms` لـ `seekTo`/`seekBy` وحفظ فوري عند الإيقاف المؤقت و`STATE_ENDED` وتبديل القائمة و`stopAndReleaseSession` و`flushPlaybackPosition`.
  - إضافة تحميل أولي غير حاجب للخيط الرئيسي (`ensureHydrated` دون `runBlocking`) مع معالجة التشغيل البارد قبل استئناف الموضع القديم والحفاظ على توافق `MediaSession`.
  - تطبيق عزل الخزنة (Option A: مواضع `Hidden Vault` في الذاكرة فقط ولا تُحفظ في DataStore ولا تدخل النسخ الاحتياطي) والتطبيع عند النهاية/المقاطع القصيرة وإلغاء الكتابات المعلقة عند إيقاف `rememberPlaybackPosition`.
- `app/src/main/java/com/example/playback/VideoPlaybackService.kt`:
  - استدعاء `VideoPlaybackEngine.flushPlaybackPosition(this)` في `onTaskRemoved` و`onDestroy`.
- `app/src/main/java/com/example/ui/SonvaApp.kt`:
  - استدعاء `flushPlaybackPosition(appContext)` في `ON_STOP`، ومزامنة `rememberPlaybackPosition` و`markKnownHiddenVideos` وتمرير `isHiddenVault`.
- `app/src/test/java/com/example/VideoPositionPersistenceRobolectricTest.kt` *(جديد)*:
  - إضافة `8` اختبارات Robolectric تغطي الاستمرارية عبر إعادة التشغيل البارد غير الحاجب، حفظ الفيديو الصادر عند التنقل في القائمة مع بدء التالي من `0L`، تفريغ `VideoPlaybackService`، تعطيل التذكّر، التطبيع، عزل `Hidden Vault`، حد `250` سجلاً واستبعاده من النسخ الاحتياطي، والحفظ المؤجل وإلغاؤه.

### حدود النطاق الموثّقة
- **مواضع `Hidden Vault`:** مستثناة من التخزين الدائم في DataStore ومن النسخ الاحتياطي وتبقى بالذاكرة فقط أثناء الجلسة.
- **هوية الملفات بعد النقل أو إعادة التسمية:** لم تُعدّل `VideoIdentityEngine`، وبقيت معالجة تغيّر `MediaStore ID` بعد النقل أو إعادة التسمية خارج نطاق `RM-02` وغير محلولة ضمنها.

### التحقق والنتائج
- `compile_applet`: نجح (`Build succeeded`).
- `./gradlew :app:testDebugUnitTest --console=plain`: نجحت **`37/37` حزمة — `213/213` اختباراً (`0` فشل، `0` أخطاء، `0` تجاوز)** خلال **`57s`** (منها `8/8` اختبارات في `VideoPositionPersistenceRobolectricTest` خلال `1.37s`).
- اختبارات الأجهزة الفعلية: تبقى **`UNVERIFIED`** (الاختبارات المنفذة كلها اختبارات JVM / Robolectric).


