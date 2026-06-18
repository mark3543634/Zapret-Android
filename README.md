# Zapret Android

> Обход DPI-блокировок на Android **без root** — YouTube, Discord и другие сервисы.

Ядро на основе [ByeDPI](https://github.com/dovecoteescapee/ByeDPIAndroid) (ciadpi скомпилирован из исходников) + hev-socks5-tunnel в роли TUN↔SOCKS моста. Работает как локальный VPN — трафик не уходит на сторонние серверы.

## Скачать

### **[⬇ Скачать последнюю версию (APK)](https://github.com/mark3543634/Zapret-Android/releases/latest)**

Кнопка выше всегда ведёт на самый свежий релиз — качай файл `Zapret-Android-*.apk` (universal, подходит для всех устройств).

Альтернатива — скачать с сайта: **[zapret-site-eta.vercel.app](https://zapret-site-eta.vercel.app/)** (кнопка скачивания APK).

Все версии: [Releases](https://github.com/mark3543634/Zapret-Android/releases).

## Требования

- Android 7.0+ (API 24)
- Root **не нужен**

## Установка

1. Скачай `Zapret-Android-*.apk` (см. раздел [Скачать](#скачать))
2. Разреши установку из неизвестных источников
3. Установи и запусти приложение
4. Дай разрешение на создание VPN-подключения
5. Выбери стратегию → запусти

## Возможности

- **Стратегии обхода DPI** на движке ByeDPI / ciadpi
- **Раздельный туннель** — выбор приложений, которые идут через обход (allow / disallow)
- **Свои аргументы ciadpi** — произвольная строка параметров для тонкой настройки
- **Плитка в быстрых настройках** — включение/выключение одним тапом
- **Блокировка QUIC** (`--block-quic`)

## Сборка из исходников

```bash
git clone https://github.com/mark3543634/Zapret-Android.git
cd Zapret-Android
./gradlew assembleDebug
```

Требуется Android SDK, NDK 26.1.x и CMake 3.22.x (ciadpi компилируется из исходников для всех ABI).

## Благодарности

- [dovecoteescapee/ByeDPIAndroid](https://github.com/dovecoteescapee/ByeDPIAndroid) — основа архитектуры
- [hev/hev-socks5-tunnel](https://github.com/heiher/hev-socks5-tunnel) — TUN↔SOCKS мост

## Лицензия

MIT
