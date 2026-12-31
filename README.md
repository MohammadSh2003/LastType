# لست تایپ | LastType

**لست تایپ (LastType)** یک برنامه اندروید آفلاین و متن‌باز است که هنگام تایپ در برنامه‌های دیگر (با هر کیبوردی)، متن شما را به‌صورت بی‌صدا و بدون پاپ‌آپ در حافظه محلی گوشی ذخیره می‌کند تا اگر برنامه‌ای ناگهان کرش کرد یا بسته شد، متن از دست نرود.

- **زبان‌ها:** فارسی، انگلیسی و چینی ساده (با انتخاب زبان در اولین اجرا)
- **شناسه برنامه (`applicationId`):** `io.github.mohammadsh2003.lasttype`
- **مجوز:** GPL-3.0

---

## فارسی

### معرفی
بسیاری از کاربران هنگام نوشتن یک پیام یا متن طولانی، با کرش کردن برنامه مقصد تمام متن خود را از دست می‌دهند. لست تایپ بدون نیاز به نصب کیبورد جدید و بدون بازنویسی مداوم کلیپ‌بورد (که در اندروید ۱۳+ باعث پاپ‌آپ مزاحم «کپی شد» می‌شود)، متن‌های تایپ‌شده را بی‌صدا در صندوقچه محلی گوشی ذخیره می‌کند.

### قابلیت‌ها
- کارکرد با هر کیبوردی (سامسونگ کیبورد، Gboard، کیبوردهای شخص ثالث و کیبورد فیزیکی خارجی) در برنامه‌های مختلف.
- ذخیره خودکار و بی‌صدا در صندوقچه محلی بدون پاپ‌آپ و بدون بازنویسی کلیپ‌بورد.
- مکانیزم ذخیره با ۴۰۰ میلی‌ثانیه مکث و سقف اجباری حداکثر **۱ ثانیه** در تایپ پیوسته، به‌همراه ذخیره فوری هنگام تعویض برنامه و هنگام توقف سرویس (`onDestroy`).
- ویرایشگر داخلی با شمارنده کاراکتر/کلمه/خط، Undo/Redo، تغییر جهت متن (RTL/LTR/خودکار)، کپی دستی، چسباندن، اشتراک‌گذاری و اندازه فونت قابل تنظیم.
- صندوقچه بازیابی (Vault) با جستجو، فیلترهای همه/پین‌شده/امروز، پین کردن، کپی دستی، اشتراک‌گذاری، حذف با امکان برگشت (Undo) و نمایش محتوای فعلی کلیپ‌بورد.
- پشتیبانی از پوسته سیستم/روشن/تاریک و سه زبان فارسی، انگلیسی و چینی ساده.
- اعلان وضعیت بی‌صدا (اختیاری) با دکمه «کپی آخرین متن».
- هشدار هنگام غیرفعال بودن سرویس دسترسی‌پذیری در ورود به برنامه و هشدار در صورت بسته شدن سرویس توسط سیستم گوشی.

### حریم خصوصی
- **چرا مجوز Accessibility Service لازم است؟** اندروید برای خواندن تغییرات متن هنگام تایپ در برنامه‌های دیگر با هر کیبوردی، این مجوز را الزامی می‌داند. این سرویس فقط رویدادهای `TYPE_VIEW_TEXT_CHANGED` و `TYPE_WINDOW_STATE_CHANGED` را دریافت می‌کند.
- **چه چیزی ذخیره می‌شود؟** متن فیلد فعال در برنامه‌های غیراستثنا (به‌همراه نام و شناسه برنامه مبدأ) فقط روی گوشی شما ذخیره می‌شود.
- **بدون اینترنت:** این برنامه هیچ مجوز `INTERNET` ندارد و بک‌آپ ابری اندروید (`allowBackup`) خاموش است.
- **رمزنگاری محلی:** عنوان و متن پیش‌نویس‌ها با **AES-256-GCM** و کلید ذخیره‌شده در `AndroidKeyStore` در دیتابیس محلی Room رمزنگاری می‌شوند. در صورت خطای رمزنگاری، متن خام ذخیره نمی‌شود و خطا به کاربر نمایش داده می‌شود.
- **مدت نگهداری:** پیش‌فرض **۷ روز** است و در تنظیمات قابل تغییر به **۲۴ ساعت، ۷ روز، ۳۰ روز یا همیشه** است. نوشته‌های غیرپین‌شده منقضی‌شده به‌طور خودکار هنگام باز شدن برنامه و ساعتی یک‌بار حذف می‌شوند؛ نوشته‌های پین‌شده تا زمان حذف دستی باقی می‌مانند.
- **تشخیص اطلاعات حساس (تا حد امکان):** فیلدهای رمز عبور (`isPassword` و `inputType`)، برچسب‌های حساس با تطبیق کلمه کامل (مثل `password`، `otp`، `cvv2`، `pin`، `رمز پویا`، `شماره کارت`، `عبارت بازیابی`)، شماره کارت‌های ۱۶رقمی دارای Luhn (ارقام انگلیسی و فارسی/عربی) و عبارت‌های بازیابی ۱۲ یا ۲۴کلمه‌ای انگلیسی شناسایی و نادیده گرفته می‌شوند. با تشخیص متن حساس، ذخیره معلق لغو و نسخه‌های ناقص قبلی آن فیلد از دیتابیس، حافظه و اعلان پاک می‌شوند. همچنین فهرست پیش‌فرضی از برنامه‌های بانکی، کیف‌پول‌های رمزارز و مدیریت رمز مستثنا شده‌اند و می‌توانید لیست استثنا را ویرایش کنید.

### نصب
1. فایل APK را از بخش Releases گیت‌هاب دانلود و نصب کنید.
2. برنامه را باز کنید و زبان مورد نظر را انتخاب کنید.
3. در پنجره هشدار ابتدایی (یا بنر صفحه اول)، گزینه **«فعال‌سازی در تنظیمات»** را بزنید و سرویس **«لست تایپ»** را در تنظیمات Accessibility اندروید روشن کنید.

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

برای تهیه نسخه بدون لینک و آدرس حمایت بیرونی (مناسب انتشار در فروشگاه‌هایی که لینک پرداخت خارجی را محدود می‌کنند)، مقدار `INCLUDE_EXTERNAL_SUPPORT` را در `app/build.gradle.kts` روی `"false"` قرار دهید.

### محدودیت‌ها
- تشخیص اطلاعات حساس به‌صورت **تا حد امکان** انجام می‌شود و تضمینی برای شناسایی ۱۰۰٪ همه قالب‌های حساس در همه برنامه‌ها وجود ندارد؛ حتماً برنامه‌های بانکی و کیف‌پول خود را در لیست استثنا بررسی کنید.
- به‌دلیل محدودیت اندروید ۱۳+ (نمایش اجباری پاپ‌آپ سیستمی «کپی شد» هنگام نوشتن در کلیپ‌بورد)، لست تایپ در پس‌زمینه فقط در صندوقچه محلی ذخیره می‌کند و کلیپ‌بورد را خودکار تغییر نمی‌دهد.
- رمزنگاری محلی از فایل خام دیتابیس روی حافظه محافظت می‌کند، نه در شرایطی که گوشی باز و در اختیار شخص دیگری باشد.
- برخی فروشگاه‌های اندرویدی مجوز `Accessibility Service` را به‌عنوان مجوز حساس بررسی می‌کنند.

### حمایت از توسعه
حامی‌باش:
```text
https://hamibash.com/lasttype
```

Toncoin یا USDT **فقط روی شبکه TON**:
```text
UQCZsgQY8DISbcVQ_ZjLss8xOhWFHoCDSwjGksE5U4JQtC8d
```

> **هشدار شبکه:** فقط **Toncoin** یا **USDT** روی شبکه **TON** ارسال کنید. ارسال روی هر شبکه دیگری (مثل TRC20 یا ERC20) باعث از دست رفتن دائمی دارایی می‌شود.

### مجوز
این پروژه تحت مجوز **GPL-3.0** منتشر شده است. متن کامل در فایل [`LICENSE`](LICENSE) قرار دارد.

---

## English

### Introduction
**LastType** is an offline, open-source Android app that silently saves text you type in other apps (with any keyboard) to an encrypted local vault, helping prevent text loss when an app crashes or closes unexpectedly.

### Features
- Works with any keyboard (Samsung Keyboard, Gboard, third-party, and external physical keyboards) across apps.
- Silent background saving into a local vault with zero popup overlays and no automatic clipboard overwriting.
- 400ms debounce capped by a hard **1-second max-wait flush** during continuous typing, plus immediate flushing on app switch and synchronous flushing before service teardown (`onDestroy`).
- Built-in editor with character/word/line counts, Undo/Redo, RTL/LTR/Auto text direction, manual copy/paste/share, and configurable font size.
- Recovery Vault with search, All/Pinned/Today filters, pinning, manual copy, share, delete with Undo, and current clipboard preview.
- System/Light/Dark themes and Persian, English, and Simplified Chinese localization (first-launch language picker).
- Optional silent status notification with a one-tap Copy Last button.
- Startup prompt whenever Accessibility Service is disabled and a stopped-service warning banner/notification with a shortcut to app battery settings.

### Privacy
- **Why Accessibility Service?** Android requires it to observe text changes typed across apps regardless of keyboard. Only `TYPE_VIEW_TEXT_CHANGED` and `TYPE_WINDOW_STATE_CHANGED` events are subscribed.
- **What is saved?** Active text-field content from non-excluded apps (along with source package name and label), strictly on device.
- **No Internet:** The app declares zero `INTERNET` permission and sets `android:allowBackup="false"`.
- **Local Encryption:** Draft titles and content are encrypted at rest using **AES-256-GCM** with a key stored in `AndroidKeyStore`. Encryption failures fail closed (raw text is never written) and display an in-app error banner.
- **Retention:** Default **7 days** (configurable to **24h, 7 days, 30 days, or Always**). Expired unpinned drafts are deleted automatically on app start and hourly in the background service; pinned drafts stay until unpinned or deleted.
- **Best-Effort Sensitive Data Detection:** Password fields (`isPassword` / `inputType`), whole-word sensitive metadata keywords (e.g., `password`, `otp`, `cvv2`, `pin`, `card number`, `private key`, and Persian equivalents), Luhn-valid 16-digit card numbers (ASCII and Persian/Arabic digits), and 12/24-word lowercase ASCII seed phrases are skipped. When detected, pending saves are cancelled and earlier partial drafts for that field are wiped from the database, memory snapshot, and notification. Common banking, crypto wallet, and password-manager apps are excluded by default and can be customized in Settings.

### Installation
1. Download and install the APK from GitHub Releases.
2. Open LastType and select your language.
3. In the startup warning dialog (or top banner), tap **Open Settings** and enable **LastType** under Android Accessibility Settings.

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

To build without external support links/wallet UI (e.g., for stores that restrict external donation links), set `INCLUDE_EXTERNAL_SUPPORT` to `"false"` in `app/build.gradle.kts`.

### Limitations
- Sensitive data detection is **best-effort** and cannot guarantee catching every sensitive format in every app; review your excluded apps list.
- Because Android 13+ always shows a system "Copied" overlay when writing to the clipboard, background protection saves only to the local vault instead of overwriting your clipboard.
- Local encryption protects data at rest inside the database file, not against someone using an unlocked device.
- Some Android app stores treat `Accessibility Service` as a sensitive permission requiring review.

### Support
HamiBash:
```text
https://hamibash.com/lasttype
```

Toncoin or USDT **on TON network only**:
```text
UQCZsgQY8DISbcVQ_ZjLss8xOhWFHoCDSwjGksE5U4JQtC8d
```

> **Network Warning:** Send **Toncoin** or **USDT** ONLY on the **TON** network. Sending on any other network (such as TRC20 or ERC20) will permanently lose your funds.

### License
Licensed under **GPL-3.0**. See [`LICENSE`](LICENSE).

---

## 中文

### 简介
**LastType** 是一款离线、开源的 Android 应用。当您使用任意输入法在其他应用输入文本时，它会静音、无弹窗地将内容加密保存在本机保险箱中，防止应用崩溃或意外关闭导致文字丢失。

### 功能特性
- 兼容所有输入法（三星输入法、Gboard、第三方输入法及外接物理键盘）。
- 静音后台保存到本地保险箱，无弹窗、不自动覆盖系统剪贴板。
- 400ms 防抖 + 持续输入最长 **1 秒强制刷盘**，切换应用时立即保存，服务销毁（`onDestroy`）前同步完成最后一次写入。
- 内置编辑器：字/词/行数统计、撤销/重做、RTL/LTR/自动方向切换、手动复制/粘贴/分享及字体大小调节。
- 恢复保险箱（Vault）：支持搜索、全部/置顶/今天筛选、置顶、手动复制、分享、可撤销删除及当前剪贴板预览。
- 支持跟随系统/浅色/深色主题，以及波斯语、英语、简体中文（首次启动选择语言）。
- 可选的静音状态通知，提供一键「复制最近文本」按钮。
- 启动时若无障碍服务未启用会自动提示；若服务被系统关闭，将显示警告横幅/通知并提供应用电池设置快捷入口。

### 隐私说明
- **为什么需要无障碍服务？** Android 系统要求通过 Accessibility Service 读取跨应用输入法产生的文本变化。本应用仅监听 `TYPE_VIEW_TEXT_CHANGED` 与 `TYPE_WINDOW_STATE_CHANGED`。
- **保存哪些内容？** 仅保存非排除应用中当前输入框的文本内容（以及来源应用包名与名称），严格存储在设备本地。
- **零联网权限：** 不申请 `INTERNET` 权限，且禁用云备份（`android:allowBackup="false"`）。
- **本地加密：** 草稿标题与正文使用 **AES-256-GCM**（密钥保存在 `AndroidKeyStore`）加密后存入本地 Room 数据库。加密失败时不会明文保存，并会显示错误提示。
- **保留时长：** 默认 **7 天**（可在设置中改为 **24 小时、7 天、30 天或永久**）。过期的未置顶草稿会在应用启动时及后台每小时自动清理；置顶记录将保留直至手动移除。
- **尽最大努力识别敏感信息：** 自动跳过密码框（`isPassword` / `inputType`）、按完整单词匹配的敏感字段关键词（如 `password`、`otp`、`cvv2`、`pin`、`card number`、`private key` 等）、通过 Luhn 校验的 16 位银行卡号（含英文与波斯/阿拉伯数字）以及 12/24 个英文单词的助记词。一旦检测到敏感内容，将取消待保存任务并从数据库、内存快照与通知中清除该输入框此前已保存的残缺内容。默认已排除常见银行、加密钱包与密码管理器应用，可在设置中自行增删。

### 安装
1. 从 GitHub Releases 下载并安装 APK。
2. 打开 LastType 并选择界面语言。
3. 在启动提示窗口（或顶部状态横幅）点击「前往设置开启」，在系统无障碍设置中启用 **LastType**。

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

如需构建不含外部赞助链接与钱包界面的版本，请将 `app/build.gradle.kts` 中的 `INCLUDE_EXTERNAL_SUPPORT` 设为 `"false"`。

### 已知限制
- 敏感信息识别为**尽最大努力（best-effort）**策略，无法保证覆盖所有应用中的所有敏感格式，请自行核对排除应用列表。
- 由于 Android 13+ 写入系统剪贴板时会强制弹出系统提示，后台保护仅保存到本地保险箱，不会自动改写剪贴板。
- 本地加密保护静态数据库文件，不防备设备已解锁并由他人直接操作的情况。
- 部分应用商店会将 `Accessibility Service` 视为敏感权限并要求额外审核。

### 赞助支持
HamiBash：
```text
https://hamibash.com/lasttype
```

Toncoin 或 USDT（**仅限 TON 网络**）：
```text
UQCZsgQY8DISbcVQ_ZjLss8xOhWFHoCDSwjGksE5U4JQtC8d
```

> **网络警告：** 仅限通过 **TON** 网络发送 **Toncoin** 或 **USDT**。使用其他任何网络（如 TRC20、ERC20）转账将导致资产永久丢失。

### 许可证
本项目采用 **GPL-3.0** 许可证发布，详见 [`LICENSE`](LICENSE)。
