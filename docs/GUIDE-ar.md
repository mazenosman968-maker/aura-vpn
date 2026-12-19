# دليل Aura VPN: من التجربة للنشر والربح

الدليل ده بيمشي معاك خطوة بخطوة من تجربة التطبيق لحد نشره على Google Play وبداية الربح من الإعلانات.

---

## 1. إيه اللي في المشروع

| الجزء | المكان |
|---|---|
| كود التطبيق (الشاشات، الاتصال، الإعلانات) | `app/` |
| مكتبة OpenVPN (ics-openvpn) | `vpnLib/` |
| نسخة تلقائية من قائمة السيرفرات على GitHub | `.github/workflows/vpngate-mirror.yml` و `mirror/` |
| سياسة الخصوصية | `docs/privacy-policy.html` (ونسخة جوه التطبيق في `app/src/main/assets/`) |
| ملف APK للتجربة | `release/AuraVPN-debug.apk` |

**الإعلانات الحالية إعلانات تجربة من Google.** متضغطش وتكسب منها، ولازم تحط الأكواد بتاعتك قبل النشر (خطوة 3).

---

## 2. تجربة التطبيق على موبايلك

1. انقل ملف `release/AuraVPN-debug.apk` للموبايل وافتحه. لو طلب "السماح بالتثبيت من مصادر غير معروفة" وافق.
2. افتح التطبيق، استنى قائمة السيرفرات تتحمّل، واضغط زر التشغيل.
3. أول مرة أندرويد هيسألك "طلب اتصال VPN"، اضغط موافق.
4. هيظهر إعلان تجربة فوراً، والاتصال شغال في الخلفية.

**اتأكد من دول على موبايلك** (المحاكي اللي جربت عليه مفيهوش إنترنت، فدول متجربوش على اتصال حقيقي):

- [ ] الزرار يبقى أخضر ومكتوب "✓ متصل" والعداد بيعدّ، وتحته "IP الجديد".
- [ ] افتح موقع زي whatismyip وشوف إن الـ IP اتغيّر لبلد السيرفر.
- [ ] الإعلان البانر بيظهر تحت الصفحة الرئيسية، والإعلان المدمج بيظهر في صفحة السيرفرات.
- [ ] اقفل الاتصال: يظهر إعلان (مرة كل دقيقة بالكتير).
- [ ] اختار دولة من صفحة السيرفرات واتصل بيها.

حاجات مفيدة: اسحب صفحة السيرفرات لتحت عشان تحدّث القائمة، والقلب ♡ بيحط الدولة في "المفضلة"، والضغط على العلم الكبير في الرئيسية مرة تانية بيرجّعك لـ "أسرع سيرفر". لو حاجة منهم مشتغلتش، ابعتلي صورة الشاشة.

> **ملاحظة:** في بعض الشبكات موقع vpngate.net محجوب. لو القائمة مش بتتحمّل، فعّل النسخة الاحتياطية على GitHub (خطوة 4).

---

## 3. AdMob: حط أكواد الإعلانات بتاعتك

1. ادخل [admob.google.com](https://admob.google.com) بحساب Gmail وسجّل (مجاني).
2. **Apps ← Add app ← Android**. لو التطبيق لسه مش على Play اختار "No" وكمّل.
3. من صفحة التطبيق اعمل **4 وحدات إعلانية (Ad units)**:
   - **Interstitial**: الإعلان اللي بيظهر لما المستخدم يضغط اتصال.
   - **App open**: الإعلان اللي بيظهر لما المستخدم يرجع للتطبيق.
   - **Banner**: الشريط تحت في الرئيسية.
   - **Native advanced**: الإعلان اللي جوه قائمة السيرفرات.
4. افتح `app/build.gradle.kts` وبدّل الأكواد دي بأكوادك:

```kotlin
manifestPlaceholders["admobAppId"] = "ca-app-pub-XXXXXXXX~YYYYYYYY"   // App ID
buildConfigField("String", "AD_INTERSTITIAL", "\"ca-app-pub-XXXX/1111\"")
buildConfigField("String", "AD_APP_OPEN", "\"ca-app-pub-XXXX/2222\"")
buildConfigField("String", "AD_BANNER", "\"ca-app-pub-XXXX/3333\"")
buildConfigField("String", "AD_NATIVE", "\"ca-app-pub-XXXX/4444\"")
```

5. في AdMob ← **Privacy & messaging** اعمل رسالة **GDPR** (موافقة أوروبا). التطبيق بيعرضها تلقائياً للمستخدمين اللي محتاجينها.
6. بعد النشر حط ملف `app-ads.txt` على موقعك أو على GitHub Pages (AdMob بيديك محتواه).

### قواعد عشان حسابك ميتقفلش
- **متضغطش أبداً على إعلاناتك** ومتطلبش من حد يضغط. ده أشهر سبب لقفل حسابات AdMob.
- وأنت بتجرّب بأكوادك الحقيقية ضيف موبايلك كـ **Test device** من إعدادات AdMob.
- التطبيق بيستبعد نفسه من نفق الـ VPN، يعني طلبات الإعلانات بتخرج من IP المستخدم الحقيقي. **متغيرش ده.** إعلانات جاية من IPs بتاعة VPN بتتحسب "زيارات غير صالحة".
- التطبيق مبيعرضش أكتر من إعلان ملء شاشة كل 60 ثانية. **متقللش المدة دي.**

---

## 4. انشر الكود على GitHub (إجباري بالترخيص ومجاني)

مكتبة OpenVPN اللي التطبيق مبني عليها ترخيصها **GPLv2**، وده معناه إن لازم كود التطبيق كله يبقى متاح للناس. ده مش بيأثر على الربح من الإعلانات.

1. اعمل حساب على [github.com](https://github.com) وبعدين **New repository** (Public)، مثلاً باسم `aura-vpn`.
2. ارفع المشروع كله (من GitHub Desktop أو بالأوامر):
   ```
   git remote add origin https://github.com/اسمك/aura-vpn.git
   git push -u origin aura-vpn
   ```
3. **فعّل النسخة الاحتياطية من السيرفرات:** في الريبو ← **Actions** ← فعّل الـ workflows ← افتح "VPN Gate server list mirror" ← **Run workflow**. هيتحدّث تلقائياً كل ساعتين.
4. في `app/build.gradle.kts` حط الرابطين دول (بدّل اسمك):
   ```kotlin
   buildConfigField("String", "SERVER_MIRROR_URL", "\"https://raw.githubusercontent.com/اسمك/aura-vpn/aura-vpn/mirror/vpngate.csv\"")
   buildConfigField("String", "SOURCE_URL", "\"https://github.com/اسمك/aura-vpn\"")
   ```
5. **رابط سياسة الخصوصية:** فعّل GitHub Pages (Settings ← Pages ← Branch: aura-vpn، Folder: /docs). الرابط هيبقى:
   `https://اسمك.github.io/aura-vpn/privacy-policy.html`
   وقبلها افتح `docs/privacy-policy.html` و`app/src/main/assets/privacy-policy.html` وحط إيميلك مكان `[ضع بريد التواصل الخاص بك هنا]`.

---

## 5. بناء التطبيق بنفسك

المتطلبات: Android Studio، وNDK 29 وCMake (من SDK Manager)، و[SWIG](https://www.swig.org) (على ويندوز: `winget install SWIG.SWIG`).

على ويندوز مسار المشروع لازم يبقى قصير وإلا البناء يفشل. اعمل حرف درايف للمجلد:

```powershell
subst W: "C:\المسار\الكامل\للمشروع"
```

وبعدين ابني من `W:\`:

```powershell
cd W:\
.\gradlew :app:testDebugUnitTest
.\gradlew :app:assembleDebug
```

مسار swig.exe متسجل في `gradle.properties` (`swigPath`). لو نقلت المشروع لجهاز تاني عدّله، ولازم كمان مجلد swig يكون في الـ PATH عشان CMake يلاقيه.

---

## 6. نسخة النشر (AAB موقّعة)

1. Android Studio ← **Build ← Generate Signed Bundle / APK ← Android App Bundle**.
2. **Create new keystore**. **احفظ ملف الـ keystore وكلمة السر في مكان آمن.** لو ضاعوا مش هتقدر تحدّث التطبيق تاني.
3. اختار **release** وابني. هيطلع ملف `.aab`.
4. فعّل **Play App Signing** في Play Console (الافتراضي).

---

## 7. النشر على Google Play

> حساب مطوّر Google Play محتاج رسوم **25 دولار مرة واحدة**. دي الحاجة الوحيدة اللي بفلوس في المشروع كله، ومحدش يقدر يتخطاها.

في Play Console ← **Create app**، وبعدين صفحة **App content**:

| البند | تكتب إيه |
|---|---|
| Privacy policy | رابط GitHub Pages من خطوة 4 |
| Ads | Yes, my app contains ads |
| App access | All functionality available without special access |
| Target audience | 18+ (أو 13+). متختارش أطفال |
| **VPN service declaration** | اختار إن الـ VPN هي الوظيفة الأساسية للتطبيق، واكتب: "The app provides a VPN connection through the public VPN Gate academic network. Traffic is encrypted and not logged or used for ads." |
| **Foreground service** | النوع `specialUse`: "Keeps the user-started VPN connection running and shows its status notification." |
| Content rating | جاوب الاستبيان (مفيش عنف/محتوى حساس) |

### Data safety (أمان البيانات)
التطبيق نفسه مش بيجمع بيانات، بس AdMob بيجمع. جاوب حسب [دليل Google الرسمي لـ AdMob](https://developers.google.com/admob/android/privacy/play-data-disclosure):
- **Data collected: Yes**
  - Device or other IDs (Advertising ID): Advertising, Analytics, Fraud prevention
  - Approximate location (من الـ IP): Advertising, Analytics, Fraud prevention
  - App interactions وDiagnostics: Analytics, Fraud prevention
- **Data shared: Yes** (مع Google لعرض الإعلانات)
- **Encrypted in transit: Yes**
- **Users can request deletion:** No account, no stored user data

### صفحة المتجر (Store listing)
- الاسم: Aura VPN (أو اسم تختاره). **متستخدمش أسماء أو لوجوهات تطبيقات تانية.**
- الوصف: اتكلم عن السرعة والمجانية واختيار الدولة. **متقولش "100% مجهول" ومتوعدش إن محدش هيعرف عنك حاجة**، لأن السيرفرات تبع متطوعين وممكن تحتفظ بسجلات اتصال.

---

## 8. توقعات الربح (بصراحة)

- الربح بيعتمد على **عدد المستخدمين ودولهم**. مستخدمي VPN كتير منهم من دول سعر الإعلان فيها قليل.
- البداية بتبقى بطيئة (أيام أو أسابيع قبل أول دولارات). الإعلان اللي بيجيب أكتر فلوس هو إعلان ملء الشاشة عند الاتصال.
- AdMob بيدفع لما رصيدك يوصل **100 دولار**.
- أكتر حاجة بتزوّد الربح: تقييمات حلوة، واسم ووصف وصور قوية في المتجر، وسيرفرات شغالة كويس.

---

## 9. إضافة سيرفرات خاصة بيك بعدين (اختياري ومجاني)

لما يبقى عندك مستخدمين ممكن تضيف سيرفرات بتاعتك أسرع وأثبت من سيرفرات المتطوعين:

1. اعمل سيرفر مجاني على **Oracle Cloud Free Tier** (أوبونتو، شغال دايماً ببلاش).
2. نزّل عليه OpenVPN بسكربت جاهز مشهور (مثلاً `openvpn-install` من GitHub) وطلّع ملف `.ovpn`.
3. اعمل ملف `mirror/own-servers.csv` في الريبو، وضيف فيه سطر لكل سيرفر بنفس أعمدة VPN Gate:
   `HostName,IP,Score,Ping,Speed,CountryLong,CountryShort,NumVpnSessions,Uptime,TotalUsers,TotalTraffic,LogType,Operator,Message,<محتوى ملف .ovpn بترميز Base64>`
   وخلّي الـ Score رقم كبير (مثلاً 99999999) عشان سيرفرك يطلع الأول.
4. الـ workflow هيضيف سيرفراتك للقائمة كل ساعتين، والتطبيق هيعرضها من غير أي تعديل في الكود.

> ملحوظة: التصميم كان ذاكر WireGuard. التطبيق حالياً شغال بـ OpenVPN بس، فالأسهل إن سيرفرك يبقى OpenVPN. دعم WireGuard محتاج إضافة في الكود.
