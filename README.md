# عُرّاب التعريب - Orrab Localization (JavaFX)

مشروع ويندوز لتعريب ألعاب Unity إلى العربية بواجهة JavaFX تفاعلية، مع ترجمة مجانية (بدون API Key) وخطوات “ضغط واحدة”.

> **تنبيه**: تعريب Unity ليس موحّداً لكل الألعاب. الأداة تركّز على ملفات النصوص/الجداول الشائعة (خصوصاً داخل `StreamingAssets` وملفات localization) وتتجنب ملفات الكود/الملفات الثنائية لتقليل تخريب اللعبة.

---

## العربية (AR)

### المميزات
- **مجاني 100%**: ترجمة عبر endpoint مجاني شائع الاستخدام (بدون API Key).
- **استخراج ذكي وآمن**: يركّز على Menus/Settings/Dialogues ويتجاهل `System*` و `Internal*` ويستبعد الامتدادات الخطرة.
- **Auto-Fix للعربية**: ICU4J (Arabic shaping + bidi).
- **واجهة تفاعلية**: Dark + Glass + Hover انتقال ناعم + Pulse عند الضغط.
- **Progress Center**: شريط تقدم + اسم الملف الحالي + Logs حيّة.
- **Font Preview + Injection (best-effort)**: معاينة Cairo/Tajawal/Almarai ومحاولة استبدال خطوط `.ttf/.otf` داخل مجلدات UI/StreamingAssets مع نسخة احتياطية.

### التشغيل محلياً
يتطلب JDK 21+ و Maven:

```bash
mvn -q javafx:run
```

### بناء EXE على GitHub (بدون إعدادات عندك)
هذا الريبو يحتوي Workflow جاهز في `.github/workflows/build-windows-exe.yml`.

- GitHub → **Actions** → **Build Windows EXE (JavaFX)** → **Run workflow**
- حمّل الـ Artifact الناتج:
  - `OrrabLocalization-windows-exe` (Installer/EXE)
  - `OrrabLocalization-runtime-image` (Portable ZIP)

---

## English (EN)

### Features
- **100% free** translation (no API key).
- **Safer extraction**: focuses on menus/settings/dialogues, skips `System*`/`Internal*`, avoids risky binaries/code.
- **Arabic auto-fix** using ICU4J shaping + bidi.
- **Interactive JavaFX UI**: dark glassy look + smooth hover + pulse click.
- Live progress, current file label, and logs.
- Font preview + best-effort font replacement with backups.

### Run locally
Requires JDK 21+ and Maven:

```bash
mvn -q javafx:run
```

### Build EXE on GitHub
Use the included GitHub Actions workflow: `.github/workflows/build-windows-exe.yml`.

# عُرّاب التعريب - Orrab Localization (JavaFX)

مشروع ويندوز لتعريب ألعاب Unity إلى العربية بواجهة JavaFX تفاعلية، مع ترجمة مجانية (بدون API Key) وخطوات “ضغط واحدة”.

> **تنبيه**: تعريب Unity ليس موحّداً لكل الألعاب. الأداة تركّز على ملفات النصوص/الجداول الشائعة (خصوصاً داخل `StreamingAssets` وملفات localization) وتتجنب ملفات الكود/الملفات الثنائية لتقليل تخريب اللعبة.

---

## العربية (AR)

### المميزات
- **مجاني 100%**: ترجمة عبر endpoint مجاني شائع الاستخدام (بدون API Key).
- **استخراج ذكي وآمن**: يركّز على Menus/Settings/Dialogues ويتجاهل `System*` و `Internal*` ويستبعد الامتدادات الخطرة.
- **Auto-Fix للعربية**: ICU4J (Arabic shaping + bidi).
- **واجهة تفاعلية**: Dark + Glass + Hover انتقال ناعم + Pulse عند الضغط.
- **Progress Center**: شريط تقدم + اسم الملف الحالي + Logs حيّة.
- **Font Preview + Injection (best-effort)**: معاينة Cairo/Tajawal/Almarai ومحاولة استبدال خطوط `.ttf/.otf` داخل مجلدات UI/StreamingAssets مع نسخة احتياطية.

### التشغيل محلياً
يتطلب JDK 21+ و Maven:

```bash
mvn -q javafx:run
```

### بناء EXE على GitHub (بدون إعدادات عندك)
هذا الريبو يحتوي Workflow جاهز في `.github/workflows/build-windows-exe.yml`.

- GitHub → **Actions** → **Build Windows EXE (JavaFX)** → **Run workflow**
- حمّل الـ Artifact الناتج:
  - `OrrabLocalization-windows-exe` (Installer/EXE)
  - `OrrabLocalization-runtime-image` (Portable ZIP)

---

## English (EN)

### Features
- **100% free** translation (no API key).
- **Safer extraction**: focuses on menus/settings/dialogues, skips `System*`/`Internal*`, avoids risky binaries/code.
- **Arabic auto-fix** using ICU4J shaping + bidi.
- **Interactive JavaFX UI**: dark glassy look + smooth hover + pulse click.
- Live progress, current file label, and logs.
- Font preview + best-effort font replacement with backups.

### Run locally
Requires JDK 21+ and Maven:

```bash
mvn -q javafx:run
```

### Build EXE on GitHub
Use the included GitHub Actions workflow: `.github/workflows/build-windows-exe.yml`.

