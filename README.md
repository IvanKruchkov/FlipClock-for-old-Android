# Flip Clock for old Android / Флип-часы для старого Android

![Flip Clock on ASUS Fonepad K004](screenshots/tablet.jpg)

**Русский** | [English](#english)

## Флип-часы для старого Android

Бесплатные часы с анимацией «переворачивающихся карточек» для старых планшетов и телефонов.
Сделаны, чтобы дать вторую жизнь устройствам, на которые уже не ставятся современные приложения.

- Работает на **Android 4.1 и новее** (проверено на ASUS Fonepad K004, Android 4.1)
- Без рекламы, без внешних библиотек, без регистрации
- Полный экран, экран не гаснет

### Возможности
- Анимированные флип-карточки, секунды по желанию
- 6 цветовых тем, 3 размера
- **Растяжение по вертикали**: карточки и цифры тянутся на весь экран (ползунок 100–200%)
- 12/24 часа (как в системе или вручную), дата
- Ночной режим: в заданные часы затемняется экран
- Ежедневный будильник со звуком и вибрацией, «Ещё 10 минут»
- Погода для выбранного города

### Управление
- **Тап** по часам: показать или скрыть секунды
- **Долгое нажатие**: настройки

### Установка
1. Откройте раздел [**Releases**](../../releases) и скачайте последний `FlipClock.apk`.
2. На устройстве разрешите установку из неизвестных источников (Настройки → Безопасность).
3. Откройте скачанный файл и установите.

Версии из Releases подписываются временным ключом сборки, поэтому при установке новой версии старую
сначала нужно удалить.

### Приватность
Приложение не собирает данные и не содержит рекламы. Единственный сетевой запрос делается, если вы
включили погоду: название вашего города отправляется сервисам [Open-Meteo](https://open-meteo.com)
(а при сбое на старых устройствах: [wttr.in](http://wttr.in), по обычному HTTP). Если погода выключена,
приложение вообще не использует сеть.

### Ограничения
Приложение разрабатывалось и проверялось на одном устройстве. На других размерах экрана и версиях Android
оно может выглядеть или работать иначе. Если нашли проблему, напишите в [Issues](../../issues).

### Сборка самостоятельно
Репозиторий собирается автоматически в GitHub Actions. Локально: JDK 17 + Android SDK, затем
`gradle assembleDebug` (Gradle 8.9). Готовый файл: `app/build/outputs/apk/debug/app-debug.apk`.

### Лицензия
MIT, см. файл [LICENSE](LICENSE).

---

<a name="english"></a>
## Flip Clock for old Android

A free flip clock with animated flipping cards for old tablets and phones, made to give new life to
devices that can no longer run modern apps.

- Works on **Android 4.1+** (tested on ASUS Fonepad K004, Android 4.1)
- No ads, no third-party libraries, no sign-up
- Fullscreen, keeps the screen on

### Features
- Animated flip cards, optional seconds
- 6 colour themes, 3 sizes
- **Vertical stretch**: cards and digits stretch to fill the screen (slider 100–200%)
- 12/24-hour format (system or manual), date
- Night mode: dims the screen during chosen hours
- Daily alarm with sound and vibration, snooze 10 minutes
- Weather for a chosen city

### Controls
- **Tap**: show or hide seconds
- **Long press**: settings

### Install
1. Open [**Releases**](../../releases) and download the latest `FlipClock.apk`.
2. Allow installing from unknown sources on your device.
3. Open the downloaded file and install.

Release builds are signed with a temporary build key, so to install a newer version you need to
uninstall the old one first.

### Privacy
The app collects no data and has no ads. The only network request is made when weather is enabled:
your city name is sent to [Open-Meteo](https://open-meteo.com) (with a plain-HTTP fallback to
[wttr.in](http://wttr.in) on old devices). With weather off, the app does not use the network at all.

### Limitations
The app was developed and tested on a single device. It may look or behave differently on other screen
sizes and Android versions. If you find a problem, please open an [issue](../../issues).

### Building
Built automatically by GitHub Actions. Locally: JDK 17 + Android SDK, then `gradle assembleDebug`
(Gradle 8.9). Output: `app/build/outputs/apk/debug/app-debug.apk`.

### License
MIT, see [LICENSE](LICENSE).
