# لست تایپ | LastType

**لست تایپ (LastType)** یک برنامه اندروید آفلاین و متن‌باز در دسته ابزارهای **بازیابی متن (Text Recovery / Typing Protection)** است. هنگام تایپ در برنامه‌های دیگر (با هر کیبوردی)، متن شما را به‌صورت بی‌صدا و بدون پاپ‌آپ در حافظه محلی رمزنگاری‌شده ذخیره می‌کند تا اگر برنامه‌ای ناگهان کرش کرد یا بسته شد، متن از دست نرود.

- **زبان‌ها:** فارسی، انگلیسی و چینی ساده (با انتخاب زبان در اولین اجرا)
- **شناسه برنامه (`applicationId`):** `io.github.mohammadsh2003.lasttype`
- **مجوز:** GPL-3.0

---

## فارسی

### معرفی
بسیاری از کاربران هنگام نوشتن یک پیام یا فرم طولانی، با کرش کردن یا رفرش شدن برنامه مقصد تمام متن خود را از دست می‌دهند. لست تایپ بدون نیاز به نصب کیبورد جدید و بدون بازنویسی مداوم کلیپ‌بورد (که در اندروید ۱۳+ باعث پاپ‌آپ مزاحم «کپی شد» می‌شود)، متن‌های تایپ‌شده را بی‌صدا در صندوقچه محلی گوشی ذخیره می‌کند.

### قابلیت‌ها
- کارکرد با هر کیبوردی (سامسونگ کیبورد، Gboard، کیبوردهای شخص ثالث و کیبورد فیزیکی خارجی) در برنامه‌های مختلف.
- ذخیره خودکار و بی‌صدا در صندوقچه محلی بدون پاپ‌آپ و بدون بازنویسی کلیپ‌بورد.
- مکانیزم ذخیره با ۴۰۰ میلی‌ثانیه مکث و سقف اجباری حداکثر **۱ ثانیه** در تایپ پیوسته، به‌همراه ذخیره فوری هنگام تعویض برنامه و ذخیره همگام قبل از توقف سرویس (`onDestroy`).
- ویرایشگر داخلی با شمارنده کاراکتر/کلمه/خط، Undo/Redo، تغییر جهت متن (RTL/LTR/خودکار)، کپی دستی، چسباندن، اشتراک‌گذاری و اندازه فونت قابل تنظیم.
- صندوقچه بازیابی (Vault) با جستجو، فیلترهای همه/پین‌شده/امروز، پین کردن، کپی دستی، اشتراک‌گذاری، حذف با امکان برگشت (Undo)، پاک‌سازی نوشته‌های غیرپین‌شده/غیرفعال و نمایش محتوای فعلی کلیپ‌بورد.
- پشتیبانی از پوسته سیستم/روشن/تاریک و سه زبان فارسی، انگلیسی و چینی ساده.
- اعلان وضعیت بی‌صدا (اختیاری) با دکمه «کپی آخرین متن».
- هشدار هنگام غیرفعال بودن سرویس دسترسی‌پذیری در ورود به برنامه و هشدار در صورت بسته شدن سرویس توسط سیستم گوشی.

### مدل امنیتی (Security Model)
لست تایپ به‌دلیل استفاده از `Accessibility Service` نرم‌افزاری حساس است. این بخش دقیقاً توضیح می‌دهد چه چیزی محافظت می‌شود و چه چیزی **محافظت نمی‌شود**.

**موارد محافظت‌شده:**
- **بدون اینترنت:** هیچ مجوز `INTERNET` در مانیفست نهایی وجود ندارد و امکان ارسال داده به بیرون در ساختار برنامه تعریف نشده است.
- **عدم بک‌آپ ابری:** مقدار `android:allowBackup="false"` تنظیم شده است.
- **رمزنگاری فایل ذخیره‌شده:** عنوان و متن پیش‌نویس‌ها با **AES-256-GCM** و کلید ذخیره‌شده در `AndroidKeyStore` در دیتابیس محلی Room ذخیره می‌شوند. در صورت خطای رمزنگاری، متن خام ذخیره نمی‌شود و خطا به کاربر نمایش داده می‌شود.
- **دامنه محدود رویدادها:** سرویس فقط رویدادهای `TYPE_VIEW_TEXT_CHANGED` و `TYPE_WINDOW_STATE_CHANGED` را دریافت می‌کند. قابلیت `canRetrieveWindowContent="true"` فقط برای خواندن اطلاعات فیلد فعال (مثل `isPassword`، `hintText` و `viewIdResourceName`) به‌منظور تشخیص و رد کردن فیلدهای حساس استفاده می‌شود.
- **مدت نگهداری خودکار:** پیش‌فرض **۷ روز** (قابل تنظیم به ۲۴ ساعت، ۷ روز، ۳۰ روز یا همیشه). نوشته‌های غیرپین‌شده منقضی‌شده هنگام باز شدن برنامه و ساعتی یک‌بار در سرویس حذف می‌شوند؛ نوشته‌های پین‌شده تا زمان حذف دستی باقی می‌مانند.

**موارد محافظت‌نشده / محدودیت‌های امنیتی فعلی:**
- **قفل مستقل برای Vault ندارد:** در نسخه فعلی هنوز قفل اثر انگشت/رمز مستقل برای باز کردن صندوقچه وجود ندارد؛ اگر گوشی باز و در اختیار فرد دیگری باشد، او می‌تواند برنامه را باز کند و نوشته‌ها را ببیند.
- **کلید رمزنگاری به قفل صفحه مقید نیست:** برای اینکه سرویس پس‌زمینه بتواند متن را به‌صورت بی‌صدا ذخیره کند، کلید `AndroidKeyStore` بدون شرط احراز هویت لحظه‌ای کاربر ساخته می‌شود. بنابراین رمزنگاری از فایل خام دیتابیس روی حافظه محافظت می‌کند، نه در برابر دسترسی به گوشیِ باز.
- **تشخیص اطلاعات حساس تضمینی نیست (Best-effort):** فیلدهای رمز عبور (`isPassword` و `inputType`)، برچسب‌های حساس با تطبیق کلمه کامل (مثل `password`، `otp`، `cvv2`، `pin`، `رمز پویا`، `شماره کارت`، `عبارت بازیابی`)، شماره کارت‌های ۱۶رقمی دارای Luhn (ارقام انگلیسی و فارسی/عربی) و عبارت‌های بازیابی ۱۲ یا ۲۴کلمه‌ای انگلیسی نادیده گرفته می‌شوند و در صورت تشخیص، نسخه‌های ناقص قبلی آن فیلد از دیتابیس، حافظه و اعلان پاک می‌شوند؛ اما ممکن است در برخی برنامه‌ها اطلاعات حساس بدون پرچم استاندارد یا در قالب متفاوت عبور کنند.
- **حذف دسته‌ای:** دکمه پاک‌سازی در نسخه فعلی نوشته‌های **غیرپین‌شده و غیرفعال** را حذف می‌کند؛ نوشته‌های پین‌شده و پیش‌نویس فعال باید جداگانه حذف یا از پین خارج شوند.
- **عدم ممیزی مستقل:** متن‌باز بودن پروژه به شفافیت کمک می‌کند اما به‌تنهایی جایگزین ممیزی امنیتی مستقل نیست.

<details>
<summary><strong>لیست کامل برنامه‌های مستثناشده پیش‌فرض (۲۹ برنامه)</strong></summary>

این برنامه‌ها به‌صورت پیش‌فرض نادیده گرفته می‌شوند و می‌توانید لیست را در تنظیمات بررسی یا ویرایش کنید:

- **بانک‌ها و پرداخت‌های ایرانی (۱۷ برنامه):**
  `com.sadadpsp.eva`، `com.fcp.app`، `com.farakav.ap`، `com.asanpardakht.android`، `ir.sep.top`، `ir.blubank.app`، `com.samanpr.blu`، `ir.wepod.app`، `ir.bankino.app`، `com.bmi.mobilebank`، `ir.mellatbank.mobilebank`، `com.bpm.mellat`، `ir.tejaratbank.mobilebank`، `ir.pasargad.mobilebank`، `ir.saman.bank`، `com.mobinnet.sekke`، `ir.shaparak.app`
- **کیف‌پول‌های رمزارز (۷ برنامه):**
  `com.wallet.crypto.trustapp`، `io.metamask`، `org.tonkeeper`، `com.binance.dev`، `com.coinbase.android`، `com.exodusmovement.exodus`، `com.bitkeep.wallet`
- **مدیریت رمز و احراز هویت (۵ برنامه):**
  `com.x8bit.bitwarden`، `com.agilebits.onepassword`، `keepass2android.keepass2android`، `com.google.android.apps.authenticator2`، `com.authy.authy`

</details>

### نصب
1. فایل APK را از بخش Releases گیت‌هاب دانلود و نصب کنید.
2. برنامه را باز کنید و زبان مورد نظر را انتخاب کنید.
3. در پنجره هشدار ابتدایی (یا بنر صفحه اول)، گزینه **«فعال‌سازی در تنظیمات»** را بزنید و سرویس **«لست تایپ»** را در تنظیمات Accessibility اندروید روشن کنید.


### رفع مشکل: مجوز دسترس‌پذیری (Accessibility)

**چرا اندروید هشدار «Restricted setting» نمایش می‌دهد؟**

در اندروید ۱۳ و نسخه‌های جدیدتر، ممکن است دسترسی‌پذیری برنامه‌هایی که مستقیماً از طریق فایل APK نصب شده‌اند (Sideloaded)، به‌صورت پیش‌فرض مسدود شود. این محدودیت امنیتی اندروید است و لزوماً به معنای مخرب بودن برنامه نیست.

LastType برای شناسایی تغییرات متن در فیلدهای ورودی پشتیبانی‌شده و ذخیره محلی آن‌ها جهت بازیابی، به سرویس دسترس‌پذیری نیاز دارد.

**نحوه فعال‌سازی دسترسی‌پذیری برای LastType:**

1. وارد **تنظیمات (Settings)** گوشی شوید.
2. به مسیر **برنامه‌ها (Apps) ← LastType** بروید.
3. روی منوی سه‌نقطه (⋮) در گوشه بالای صفحه بزنید.
4. گزینه **Allow restricted settings** را انتخاب کنید.
5. در صورت درخواست، با رمز، پین یا اثر انگشت دستگاه تأیید کنید.
6. دوباره به مسیر **Settings ← Accessibility ← Installed apps ← LastType** بروید.
7. سرویس دسترس‌پذیری LastType را فعال کنید.

**نکته امنیتی:** دسترسی‌پذیری یک مجوز حساس است و به برنامه امکان مشاهده برخی محتوای صفحه و تعامل با برنامه‌های دیگر را می‌دهد. این دسترسی را فقط زمانی فعال کنید که به برنامه و منبع دریافت آن اعتماد دارید.

*توجه: نام و محل گزینه‌ها ممکن است بسته به نسخه اندروید و سازنده دستگاه متفاوت باشد.*


### تنظیم باتری شیائومی (MIUI / HyperOS)
برخی گوشی‌ها مثل شیائومی سرویس‌های پس‌زمینه را می‌بندند. برای جلوگیری از توقف لست تایپ:
1. وارد **تنظیمات اندروید ← برنامه‌ها ← مدیریت برنامه‌ها ← لست تایپ** شوید (یا از داخل تنظیمات برنامه روی «باز کردن تنظیمات برنامه» بزنید).
2. در بخش **صرفه‌جویی باتری (Battery saver)** گزینه **بدون محدودیت (No restrictions)** را انتخاب کنید.
3. در صورت وجود گزینه **اجرای خودکار (Autostart)**، آن را فعال کنید.

### ساخت از سورس
پیش‌نیاز: JDK 21 و Android SDK (سازگار با `compileSdk = 37` و `minSdk = 24`).

```sh
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug
```

برای تهیه نسخه بدون لینک و آدرس حمایت بیرونی (مناسب انتشار در کافه‌بازار و مایکت)، مقدار `INCLUDE_EXTERNAL_SUPPORT` را در `app/build.gradle.kts` روی `"false"` قرار دهید.

### محدودیت‌ها
- **فیلدهای سفارشی یا غیرقابل‌دسترسی:** در برنامه‌هایی که متن را روی Canvas، برخی WebViewها، بازی‌ها یا کامپوننت‌های سفارشی بدون رویداد استاندارد Accessibility نمایش می‌دهند، لست تایپ ممکن است هیچ متنی دریافت نکند.
- **تشخیص حساس:** به‌صورت **تا حد امکان** انجام می‌شود؛ حتماً برنامه‌های بانکی و کیف‌پول‌های خود را در لیست استثنا بررسی کنید.
- **کلیپ‌بورد در اندروید ۱۳+:** به‌دلیل نمایش اجباری پاپ‌آپ سیستمی «کپی شد»، لست تایپ در پس‌زمینه فقط در صندوقچه محلی ذخیره می‌کند و کلیپ‌بورد را خودکار تغییر نمی‌دهد.
- **قفل برنامه و فروشگاه‌ها:** در حال حاضر Vault قفل مستقل ندارد و برخی فروشگاه‌ها مجوز `Accessibility Service` را به‌عنوان مجوز حساس بررسی می‌کنند.

### حمایت از توسعه دهنده
حمایت مالی کاملاً اختیاری است و استفاده از قابلیت‌های اصلی برنامه به پرداخت وابسته نیست
- **حامی‌باش:** [https://hamibash.com/lasttype](https://hamibash.com/lasttype)

```text
https://hamibash.com/lasttype
```

- **Toncoin یا USDT (فقط روی شبکه TON):**

```text
UQCZsgQY8DISbcVQ_ZjLss8xOhWFHoCDSwjGksE5U4JQtC8d
```

> **هشدار شبکه:** فقط **Toncoin** یا **USDT** روی شبکه **TON** ارسال کنید. ارسال روی هر شبکه دیگری (مثل TRC20 یا ERC20) باعث از دست رفتن دائمی دارایی می‌شود.

*(حمایت مالی فقط در نسخه گیت‌هاب و این صفحه قرار دارد؛ نسخه‌های کافه‌بازار و مایکت بدون بخش دونیت و با صفر مجوز اینترنت منتشر می‌شوند.)*

### مجوز
این پروژه تحت مجوز **GPL-3.0** منتشر شده است. متن کامل در فایل [`LICENSE`](LICENSE) قرار دارد.

---

## English

### Introduction
**LastType** is an offline, open-source Android **Text Recovery / Typing Protection** app. As you type in other apps (with any keyboard), it silently saves active text to an encrypted local vault with zero popup overlays—helping prevent lost drafts when an app crashes, refreshes, or closes unexpectedly.

### Features
- Works with any keyboard (Samsung Keyboard, Gboard, third-party, and external physical keyboards) across apps.
- Silent background saving into a local vault with zero popup overlays and no automatic clipboard overwriting.
- 400ms debounce capped by a hard **1-second max-wait flush** during continuous typing, plus immediate flushing on app switch and synchronous flushing before service teardown (`onDestroy`).
- Built-in editor with character/word/line counts, Undo/Redo, RTL/LTR/Auto text direction, manual copy/paste/share, and configurable font size.
- Recovery Vault with search, All/Pinned/Today filters, pinning, manual copy, share, delete with Undo, clearing unpinned/inactive drafts, and current clipboard preview.
- System/Light/Dark themes and Persian, English, and Simplified Chinese localization (first-launch language picker).
- Optional silent status notification with a one-tap Copy Last button.
- Startup prompt whenever Accessibility Service is disabled and a stopped-service warning banner/notification with a shortcut to app battery settings.

### Security Model
Because LastType relies on `Accessibility Service`, it is a sensitive app. Below is an honest summary of what is protected and what is **not**.

**What is protected:**
- **Zero Internet:** The merged manifest declares no `INTERNET` permission.
- **No Cloud Backup:** `android:allowBackup="false"` is set.
- **Encryption at Rest:** Draft titles and content are encrypted using **AES-256-GCM** with a key stored in `AndroidKeyStore` inside the local Room database. Encryption failures fail closed (raw plaintext is never stored) and surface an error banner.
- **Minimal Event Scope:** Only `TYPE_VIEW_TEXT_CHANGED` and `TYPE_WINDOW_STATE_CHANGED` events are subscribed. `canRetrieveWindowContent="true"` is used solely to inspect active-field metadata (such as `isPassword`, `hintText`, and `viewIdResourceName`) so sensitive fields can be skipped.
- **Automatic Retention:** Default **7 days** (configurable to 24h, 7 days, 30 days, or Always). Expired unpinned drafts are deleted on app start and hourly in the background service; pinned drafts stay until unpinned or deleted.

**What is NOT protected / current security limits:**
- **No independent Vault lock yet:** There is currently no biometric or PIN app lock for the Vault. Anyone holding an unlocked device can open LastType and read saved drafts.
- **Key is not gated by per-use user auth:** Because the background service must encrypt silently while typing, the `AndroidKeyStore` key does not require `setUserAuthenticationRequired`. Encryption protects the database file at rest, not against someone using an unlocked phone.
- **Best-effort sensitive detection:** Password fields (`isPassword` / `inputType`), whole-word sensitive metadata keywords (e.g., `password`, `otp`, `cvv2`, `pin`, `card number`, `private key`, and Persian equivalents), Luhn-valid 16-digit card numbers (ASCII and Persian/Arabic digits), and 12/24-word lowercase ASCII seed phrases are skipped—and earlier partial drafts for that field are wiped from DB, memory, and notification. However, apps that omit standard flags or use unusual formats may still slip through.
- **Clear-all scope:** Bulk clear removes **unpinned and inactive** drafts only; pinned drafts and the active draft must be removed or unpinned separately.
- **No third-party audit:** Open source enables inspection, but it is not a substitute for an independent security audit.

<details>
<summary><strong>Default excluded packages (29 apps)</strong></summary>

These apps are skipped by default and can be reviewed or edited in Settings:

- **Iranian banking & payment apps (17):**
  `com.sadadpsp.eva`, `com.fcp.app`, `com.farakav.ap`, `com.asanpardakht.android`, `ir.sep.top`, `ir.blubank.app`, `com.samanpr.blu`, `ir.wepod.app`, `ir.bankino.app`, `com.bmi.mobilebank`, `ir.mellatbank.mobilebank`, `com.bpm.mellat`, `ir.tejaratbank.mobilebank`, `ir.pasargad.mobilebank`, `ir.saman.bank`, `com.mobinnet.sekke`, `ir.shaparak.app`
- **Crypto wallets (7):**
  `com.wallet.crypto.trustapp`, `io.metamask`, `org.tonkeeper`, `com.binance.dev`, `com.coinbase.android`, `com.exodusmovement.exodus`, `com.bitkeep.wallet`
- **Password managers & authenticators (5):**
  `com.x8bit.bitwarden`, `com.agilebits.onepassword`, `keepass2android.keepass2android`, `com.google.android.apps.authenticator2`, `com.authy.authy`

</details>

### Installation
1. Download and install the APK from GitHub Releases.
2. Open LastType and select your language.
3. In the startup warning dialog (or top banner), tap **Open Settings** and enable **LastType** under Android Accessibility Settings.


### Troubleshooting: Accessibility Permission

**Why does Android show a "Restricted setting" warning?**

On Android 13 and later, Accessibility access may be blocked by default for apps installed directly from APK files (sideloaded apps). This is an Android security restriction and does not necessarily mean that the app is harmful.

LastType requires its Accessibility Service to detect text changes in supported input fields and save them locally for recovery.

**How to enable Accessibility for LastType:**

1. Open your device's **Settings**.
2. Go to **Apps → LastType** (App info).
3. Tap the three-dot menu (⋮) in the top-right corner.
4. Select **Allow restricted settings**.
5. Confirm your choice using your device PIN, password, or biometrics if requested.
6. Return to **Settings → Accessibility → Installed apps → LastType**.
7. Enable the LastType Accessibility Service.

**Security notice:** Accessibility is a sensitive permission. It allows an app to observe certain screen content and interact with other apps. Only enable this permission if you trust the application and its distribution source.

*Note: Menu names and locations may vary depending on your Android version and device manufacturer.*

### Xiaomi Battery Settings (MIUI / HyperOS)
To reduce the chance of the system stopping the background service:
1. Open **Settings → Apps → Manage apps → LastType** (or use **Open app settings** inside LastType Settings).
2. Set **Battery saver** to **No restrictions**.
3. Enable **Autostart** if available.

### Build from Source
Requirements: JDK 21 and Android SDK (`compileSdk = 37`, `minSdk = 24`).

```sh
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug
```

To build without external support links/wallet UI (e.g., for Cafe Bazaar or Myket), set `INCLUDE_EXTERNAL_SUPPORT` to `"false"` in `app/build.gradle.kts`.

### Limitations
- **Custom or inaccessible fields:** Apps that render inputs via Canvas, certain WebViews, games, or custom widgets that suppress Accessibility text events cannot be reliably recovered.
- **Sensitive data detection** is best-effort; review your excluded apps list for banking and wallet apps.
- **Android 13+ clipboard overlay:** Because Android 13+ displays a system "Copied" popup on clipboard writes, background saving only writes to the local vault and never overwrites your clipboard.
- **Vault lock & store reviews:** There is currently no standalone Vault lock, and some app stores review `Accessibility Service` as a sensitive permission.

### Support
Financial support is entirely optional. All core features of the application remain free to use and do not require any payment.
- **HamiBash:** [https://hamibash.com/lasttype](https://hamibash.com/lasttype)

```text
https://hamibash.com/lasttype
```

- **Toncoin or USDT (TON network only):**

```text
UQCZsgQY8DISbcVQ_ZjLss8xOhWFHoCDSwjGksE5U4JQtC8d
```

> **Network Warning:** Send **Toncoin** or **USDT** ONLY on the **TON** network. Sending on any other network (such as TRC20 or ERC20) will permanently lose your funds.

*(Donations are only included in the GitHub release and this README; Cafe Bazaar and Myket builds ship with no donation UI and zero `INTERNET` permission.)*

### License
Licensed under **GPL-3.0**. See [`LICENSE`](LICENSE).

---

## 中文

### 简介
**LastType** 是一款离线、开源的 Android **文本恢复 / 输入保护（Text Recovery）** 应用。当您使用任意输入法在其他应用输入文本时，它会静音、无弹窗地将内容加密保存在本机保险箱中，防止应用崩溃、刷新或意外关闭导致文字丢失。

### 功能特性
- 兼容所有输入法（三星输入法、Gboard、第三方输入法及外接物理键盘）。
- 静音后台保存到本地保险箱，无弹窗、不自动覆盖系统剪贴板。
- 400ms 防抖 + 持续输入最长 **1 秒强制刷盘**，切换应用时立即保存，服务销毁（`onDestroy`）前同步完成最后一次写入。
- 内置编辑器：字/词/行数统计、撤销/重做、RTL/LTR/自动方向切换、手动复制/粘贴/分享及字体大小调节。
- 恢复保险箱（Vault）：支持搜索、全部/置顶/今天筛选、置顶、手动复制、分享、可撤销删除、清理未置顶/非活动草稿及当前剪贴板预览。
- 支持跟随系统/浅色/深色主题，以及波斯语、英语、简体中文（首次启动选择语言）。
- 可选的静音状态通知，提供一键「复制最近文本」按钮。
- 启动时若无障碍服务未启用会自动提示；若服务被系统关闭，将显示警告横幅/通知并提供应用电池设置快捷入口。

### 安全模型（Security Model）
由于 LastType 使用了 `Accessibility Service`，它属于敏感权限应用。以下如实说明哪些风险已防护、哪些**尚未防护**。

**已防护内容：**
- **零联网权限：** 合并后的 Manifest 不包含 `INTERNET` 权限。
- **禁用云备份：** 已设置 `android:allowBackup="false"`。
- **静态加密存储：** 草稿标题与正文使用 **AES-256-GCM**（密钥保存在 `AndroidKeyStore`）加密后存入本地 Room 数据库。加密失败时不会明文保存，并显示错误提示。
- **最小事件范围：** 仅监听 `TYPE_VIEW_TEXT_CHANGED` 与 `TYPE_WINDOW_STATE_CHANGED`。`canRetrieveWindowContent="true"` 仅用于读取当前输入框元数据（如 `isPassword`、`hintText`、`viewIdResourceName`）以识别并跳过敏感字段。
- **自动保留策略：** 默认 **7 天**（可在设置中改为 24 小时、7 天、30 天或永久）。过期的未置顶草稿在应用启动时及后台每小时自动清理；置顶记录将保留直至手动移除。

**尚未防护 / 当前安全限制：**
- **暂无独立 Vault 锁：** 当前版本尚未提供独立的指纹/PIN 应用锁，已解锁设备上他人可直接打开 LastType 查看保存的内容。
- **密钥不绑定逐次用户验证：** 为确保后台服务能静音写入，`AndroidKeyStore` 密钥未开启 `setUserAuthenticationRequired`。本地加密仅保护静态数据库文件，不防备设备已解锁并被他人直接操作。
- **尽最大努力识别敏感信息（Best-effort）：** 跳过密码框（`isPassword` / `inputType`）、按完整单词匹配的敏感关键词（如 `password`、`otp`、`cvv2`、`pin`、`card number`、`private key` 及波斯语对应词）、通过 Luhn 校验的 16 位银行卡号（含英文与波斯/阿拉伯数字）以及 12/24 个英文单词的助记词，并在命中时清除该输入框此前已保存的残缺内容。但未设置标准标记或格式特殊的应用仍可能绕过检测。
- **批量清理范围：** 批量清理仅删除**未置顶且非活动**的草稿；置顶内容与当前活动草稿需单独删除或取消置顶。
- **未经第三方审计：** 开源有助于透明审查，但不能替代独立的安全审计。

<details>
<summary><strong>默认排除应用列表（29 个）</strong></summary>

以下应用默认不进行文本捕获，您可以在设置中查看或增删：

- **伊朗银行与支付应用（17 个）：**
  `com.sadadpsp.eva`、`com.fcp.app`、`com.farakav.ap`、`com.asanpardakht.android`、`ir.sep.top`、`ir.blubank.app`、`com.samanpr.blu`、`ir.wepod.app`、`ir.bankino.app`、`com.bmi.mobilebank`、`ir.mellatbank.mobilebank`、`com.bpm.mellat`、`ir.tejaratbank.mobilebank`、`ir.pasargad.mobilebank`、`ir.saman.bank`、`com.mobinnet.sekke`、`ir.shaparak.app`
- **加密钱包（7 个）：**
  `com.wallet.crypto.trustapp`、`io.metamask`、`org.tonkeeper`、`com.binance.dev`、`com.coinbase.android`、`com.exodusmovement.exodus`、`com.bitkeep.wallet`
- **密码管理器与验证器（5 个）：**
  `com.x8bit.bitwarden`、`com.agilebits.onepassword`、`keepass2android.keepass2android`、`com.google.android.apps.authenticator2`、`com.authy.authy`

</details>

### 安装
1. 从 GitHub Releases 下载并安装 APK。
2. 打开 LastType 并选择界面语言。
3. 在启动提示窗口（或顶部状态横幅）点击「前往设置开启」，在系统无障碍设置中启用 **LastType**。


### 故障排除：无障碍权限

**为什么 Android 会显示“受限设置”（Restricted setting）警告？**

在 Android 13 及更高版本中，对于直接通过 APK 文件安装的应用（侧载应用），Android 可能会默认阻止其使用无障碍服务。这是 Android 的一项安全限制，并不一定意味着该应用具有恶意行为。

LastType 需要使用无障碍服务来检测受支持输入框中的文本变化，并将文本保存在本地，以便日后恢复。

**如何为 LastType 启用无障碍权限：**

1. 打开设备的**设置（Settings）**。
2. 进入 **应用（Apps）→ LastType**（应用信息）。
3. 点击右上角的三点菜单（⋮）。
4. 选择 **Allow restricted settings**（允许受限设置）。
5. 如果系统要求验证，请使用设备 PIN 码、密码或生物识别进行确认。
6. 返回 **设置 → 无障碍 → 已安装的应用 → LastType**。
7. 启用 LastType 无障碍服务。

**安全提示：** 无障碍权限属于敏感权限。它允许应用查看部分屏幕内容并与其他应用进行交互。请仅在信任该应用及其分发来源的情况下启用此权限。

*注意：具体菜单名称和位置可能因 Android 版本及设备制造商而异。*

### 小米电池设置（MIUI / HyperOS）
为降低后台服务被系统清理的概率：
1. 打开 **设置 → 应用设置 → 应用管理 → LastType**（或点击应用设置内的「打开应用设置」）。
2. 将 **省电策略** 设为 **无限制**。
3. 如有 **自启动** 选项，请一并开启。

### 从源码构建
环境要求：JDK 21 及 Android SDK（`compileSdk = 37`，`minSdk = 24`）。

```sh
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug
```

如需构建不含外部赞助链接与钱包界面的版本（例如上架 Cafe Bazaar 或 Myket），请将 `app/build.gradle.kts` 中的 `INCLUDE_EXTERNAL_SUPPORT` 设为 `"false"`。

### 已知限制
- **自定义或不可访问的输入框：** 使用 Canvas、部分 WebView、游戏引擎或屏蔽无障碍文本事件的自定义控件，可能无法恢复输入内容。
- **敏感信息识别** 为尽最大努力策略，请自行核对排除应用列表。
- **Android 13+ 剪贴板提示：** 由于系统写入剪贴板会强制弹出提示，后台仅保存到本地保险箱，不自动改写剪贴板。
- **独立锁与商店审核：** 当前版本暂无独立 Vault 锁；部分应用商店会将 `Accessibility Service` 视为敏感权限并要求额外审核。

### 赞助支持
财务支持完全自愿。应用的所有核心功能均可免费使用，无需付费。
- **HamiBash：** [https://hamibash.com/lasttype](https://hamibash.com/lasttype)

```text
https://hamibash.com/lasttype
```

- **Toncoin 或 USDT（仅限 TON 网络）：**

```text
UQCZsgQY8DISbcVQ_ZjLss8xOhWFHoCDSwjGksE5U4JQtC8d
```

> **网络警告：** 仅限通过 **TON** 网络发送 **Toncoin** 或 **USDT**。使用其他任何网络（如 TRC20、ERC20）转账将导致资产永久丢失。

*（赞助入口仅包含在 GitHub 发布版本与本 README 中；Cafe Bazaar 和 Myket 版本不含赞助界面，且保持零 `INTERNET` 权限。）*

### 许可证
本项目采用 **GPL-3.0** 许可证发布，详见 [`LICENSE`](LICENSE)。
