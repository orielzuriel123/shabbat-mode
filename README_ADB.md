# מצב שבת (Shabbat Mode) — Wear OS (Galaxy Watch 6)

## פתיחה והתקנה דרך Android Studio
1. חלצו את תיקיית `ShabbatMode` מתוך קובץ ה-ZIP.
2. פתחו את **Android Studio** -> **Open** ובחרו בתיקייה `ShabbatMode`.
3. המתינו לסיום ה-Gradle Sync.
4. חברו את השעון (דרך Wi-Fi Debugging) ולחצו **Run** כדי להתקין על השעון.

---

## מתן הרשאת `WRITE_SECURE_SETTINGS` דרך ADB (לשימוש אישי)
הרשאה זו מאפשרת לאפליקציה לכבות אוטומטית את מחוות הרמת היד (`wake_gesture_enabled`) בכניסת שבת ולהחזיר אותה בצאת השבת.

### שלב א': הפעלת ניפוי באגים אלחוטי בשעון
1. בשעון: **הגדרות (Settings)** -> **אודות השעון (About watch)** -> **מידע תוכנה (Software information)**.
2. הקישו 7 פעמים על **גרסת תוכנה (Software version)** עד שיופיע "מצב מפתח הופעל".
3. חזרו ל-**הגדרות** -> **אפשרויות מפתחים (Developer options)**.
4. הפעילו **ניפוי באגים של ADB (ADB debugging)** וכן **ניפוי באגים אלחוטי (Wireless debugging)**.
5. היכנסו ל-**Wireless debugging** ורשמו את כתובת ה-IP והפורט (למשל `192.168.1.50:37455`).

### שלב ב': הרצת הפקודות מהמחשב (Terminal / CMD)
אם השעון טרם צומד למחשב, בצעו צימוד חד-פעמי (לחצו על "Pair new device" בשעון כדי לקבל קוד ופורט צימוד):
```bash
adb pair <IP>:<PAIR_PORT>
```

לאחר מכן התחברו לשעון (עם הפורט הראשי של Wireless debugging):
```bash
adb connect <IP>:<PORT>
```

כעת הריצו את פקודת מתן ההרשאה:
```bash
adb shell pm grant com.shabbatmode.watch android.permission.WRITE_SECURE_SETTINGS
```

לבדיקה שההרשאה התקבלה (אמור להחזיר `true` או להופיע כ-"מוכן ✓" במסך האפליקציה):
```bash
adb shell dumpsys package com.shabbatmode.watch | grep WRITE_SECURE_SETTINGS
```
