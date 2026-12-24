# Офлайн-лицензии Money (Ed25519)

Этот инструмент выпускает ключи активации Money Premium без сервера.
Приложение проверяет подпись локально через `OfflineLicenseVerifier`.
Приватный ключ храните только офлайн. В сборку попадает только публичный ключ.

Формат ключа, который принимает приложение:

```text
MONEY1.<payload Base64URL>.<подпись Ed25519 Base64URL>
```

Полезная нагрузка JSON:

```json
{"v":1,"plan":"LIFETIME","iat":1700000000000,"sub":"customer-42"}
```

- `plan`: `MONTHLY`, `YEARLY` или `LIFETIME`
- `iat`: время выпуска в миллисекундах
- `exp`: необязательный срок окончания в миллисекундах; без поля ключ бессрочный
- `sub`: метка клиента или устройства

Инструмент написан на Node.js и использует встроенный модуль `crypto`. Дополнительные пакеты не нужны.

## 1. Создать пару ключей

```bash
node tools/license-keygen/license-keygen.js keygen --out-dir ./money-license-keys
```

Команда печатает публичный ключ и сохраняет:

- `money-license-private.pem` — приватный ключ, не коммитить и не класть в CI
- `money-license-public.b64` — публичный ключ для Gradle
- `money-license-public.hex` — тот же ключ в hex

## 2. Подставить публичный ключ в сборку

Перед релизом задайте переменную окружения или Gradle property:

```bash
export MONEY_LICENSE_PUBLIC_KEY='BASE64_ИЗ_money-license-public.b64'
./gradlew assemblePlayRelease assembleRustoreRelease
```

Либо в `gradle.properties` / `-P`:

```properties
money.licensePublicKey=BASE64_ИЗ_money-license-public.b64
```

Значение попадает в `BuildConfig.LICENSE_PUBLIC_KEY`. Если переменная не задана, debug-сборка использует встроенный dev-ключ и пишет предупреждение. Для магазина всегда задавайте production-ключ: `BuildConfig.LICENSE_PUBLIC_KEY_PRODUCTION` станет `true`.

## 3. Выпустить ключ клиенту

Бессрочный lifetime:

```bash
node tools/license-keygen/license-keygen.js sign \
  --private ./money-license-keys/money-license-private.pem \
  --plan LIFETIME \
  --lifetime \
  --sub "Иван / устройство 1"
```

Годовая лицензия до даты:

```bash
node tools/license-keygen/license-keygen.js sign \
  --private ./money-license-keys/money-license-private.pem \
  --plan YEARLY \
  --expires 2027-12-31 \
  --sub "shop-dushanbe"
```

Скопируйте строку `MONEY1....` и передайте клиенту. В приложении: Настройки → Money Premium → «Активировать лицензионный ключ».

## 4. Проверить ключ локально

```bash
node tools/license-keygen/license-keygen.js verify \
  --public "$(cat ./money-license-keys/money-license-public.b64)" \
  --key "MONEY1...."
```

Успешная проверка печатает `"ok": true`. Просроченный, повреждённый или подписанный другим ключом токен будет отклонён и приложением, и этой командой.
