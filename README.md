# Aura VPN

تطبيق VPN مجاني لأندرويد، بيتصل بسيرفرات [VPN Gate](https://www.vpngate.net/) المجانية عن طريق OpenVPN، وبيتموّل من إعلانات AdMob.

A free Android VPN client for the public VPN Gate relay servers (OpenVPN), funded by AdMob ads.

| الرئيسية | جارٍ الاتصال | السيرفرات | الإعدادات |
|---|---|---|---|
| ![](docs/screenshots/1-home.png) | ![](docs/screenshots/2-connecting.png) | ![](docs/screenshots/3-servers.png) | ![](docs/screenshots/4-settings.png) |

## المميزات

- اتصال بضغطة واحدة بأسرع سيرفر، أو اختيار الدولة.
- لو السيرفر مردّش في 10 ثواني، بيجرّب اللي بعده تلقائياً (لحد 3 سيرفرات).
- قائمة السيرفرات بتتحدّث من VPN Gate، ومن نسخة احتياطية على GitHub لو الموقع محجوب.
- تصنيفات "ستريم" و"ألعاب"، بحث، ومفضلة.
- إعلانات: Interstitial عند الاتصال وقطع الاتصال (مرة كل دقيقة بالكتير)، App Open، بانر، وNative، مع نموذج موافقة UMP.

## البناء

اقرأ [docs/GUIDE-ar.md](docs/GUIDE-ar.md): فيه البناء، وتغيير أكواد AdMob، والنشر على Google Play.

```
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
```

محتاج JDK 21، وAndroid SDK (platform 37.2، وNDK 29.0.14206865، وCMake 3.22.1)، وSWIG. اكتب مسار `swig` في `gradle.properties` (`swigPath=`).

## الترخيص

GPLv2، زي مكتبة [ics-openvpn](https://github.com/schwabe/ics-openvpn) اللي جوه `vpnLib/`. شوف [LICENSE](LICENSE) و[LICENSE-ics-openvpn.txt](LICENSE-ics-openvpn.txt).

"OpenVPN" علامة تجارية لشركة OpenVPN Inc. والمشروع ده مش تابع لها، ولا تابع لجامعة تسوكوبا (VPN Gate).
