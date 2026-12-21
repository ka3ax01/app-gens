# Booking с JWT · генерация по API 2.0.0

[JDL](booking.jdl) · [ТЗ серии](../../../spec/v2/README.md) · [ER-диаграмма](../../../spec/v2/MODEL.md) · [Карточка проверки](../../../experiments/pilot-jwt/jhipster-9-5/002/README.md)

## Запустить генерацию

**Вставьте блок целиком в PowerShell из корня `app-gens`.** JHipster 9.5.0 уже установлен. В блоке одна команда JHipster, а остальные строки создают пустой каталог, сохраняют вывод и замеряют время.

```powershell
$raw = Join-Path $PWD 'backs/jhipster-9-5/002/raw'
$log = Join-Path $PWD 'experiments/pilot-jwt/jhipster-9-5/002/generation.log'
New-Item -ItemType Directory -Path $raw -ErrorAction Stop | Out-Null
Copy-Item 'backs/jhipster-9-5/002/booking.jdl' $raw -ErrorAction Stop
Push-Location $raw
try {
    $timer = [Diagnostics.Stopwatch]::StartNew()
    jhipster.cmd --no-insight --skip-install --skip-cache jdl booking.jdl --skip-sample-repository --skip-git --skip-commit-hook --skip-fake-data --database-migration liquibase 2>&1 |
        Tee-Object -FilePath $log
    $exitCode = $LASTEXITCODE
    $timer.Stop()
    "Генерация: $($timer.Elapsed) | Код выхода: $exitCode" | Tee-Object -FilePath $log -Append
} finally {
    Pop-Location
}
```

`jhipster.cmd` запускает мастер с вопросами. `jhipster.cmd jdl booking.jdl` запускает тот же генератор с уже заполненной конфигурацией. Для нашего проекта имя, PostgreSQL, JWT, сущности и связи записаны в JDL, поэтому отвечать на вопросы мастера вручную не нужно.

Флаги сохраняют миграции Liquibase и отключают демонстрационные данные, автоустановку зависимостей, действия Git и запросы к каталогу примеров. Время выводится в строке `Генерация` и сохраняется в `generation.log`. Код `0` означает, что генератор завершился успешно. Исходники будут в `backs/jhipster-9-5/002/raw`. Если `raw` уже существует, блок остановится и сохранит первую попытку.

На этом замер генерации закончен. Чтобы зафиксировать содержимое `raw` до правок, запишите контрольную сумму. Выполните после первого блока, в том числе при ошибке генерации.

```powershell
$manifest = Join-Path (Split-Path $log -Parent) 'raw-files.sha256'
Get-ChildItem -LiteralPath $raw -Recurse -Force -File |
    Sort-Object FullName |
    ForEach-Object {
        $relative = [IO.Path]::GetRelativePath($raw, $_.FullName).Replace('\', '/')
        $hash = (Get-FileHash -LiteralPath $_.FullName -Algorithm SHA256).Hash
        "$hash  $relative"
    } |
    Set-Content -LiteralPath $manifest -Encoding utf8
Get-FileHash -LiteralPath $manifest -Algorithm SHA256
```

Сборку Maven выполните отдельно по [инструкции сборки](../001/README.md#5-проверить-сборку-и-оценить-объём-доработок), если хотите измерить время до собранного JAR.

## Что даёт конфигурация

| Изменение | Зачем нужно |
| --- | --- |
| `authenticationType jwt` и `skipUserManagement false` | JHipster добавляет встроенные `User` и `Authority` и код входа с выдачей JWT. Клиент передаёт токен как `Authorization: Bearer …`. `ROLE_USER` и `ROLE_ADMIN` используются для проверки доступа в серверных операциях. |
| `Reservation.owner` | Каждая бронь принадлежит пользователю. Бэкенд определяет владельца по проверенному токену. Проверку владельца при чтении и отмене нужно добавить в бизнес-операции. |
| `StockReplenishment` | Каждое пополнение хранит товар, положительное количество, пользователя, выполнившего операцию, и ключ идемпотентности. Это позволяет учесть повтор запроса и увидеть, кто добавил товар. |
| `Reservation.issuedBy` | Администратор, подтвердивший выдачу. До выдачи это поле пустое. |
| `ProductReturn` | Каждая операция возврата хранит количество, бронь, администратора и ключ идемпотентности. Несколько записей по одной брони позволяют оформлять частичные возвраты и вычислять суммарное `returnedQuantity` для API. |

Ролевой доступ и проверку владельца нужно реализовать в прикладном коде. Стандартные контроллеры JHipster не выражают эти правила. [Безопасность в JHipster](https://www.jhipster.tech/security/) · [Связь с встроенным User](https://www.jhipster.tech/jdl/relationships/)

## Пополнение, выдача и возврат

Администратор пополняет товар через `POST /products/{id}/replenishments`. Бэкенд увеличивает остаток и записывает пополнение в одной транзакции. При выдаче через `POST /reservations/{id}/issue` остаток уже зарезервирован. Бронь становится `ISSUED`, и администратор может возвращать выданное через `POST /reservations/{id}/returns`.

Каждый успешный возврат увеличивает доступный остаток на возвращённое число единиц и переводит бронь в `PARTIALLY_RETURNED` или `RETURNED`. Клиентские операции создания, чтения и отмены доступны пользователю для его броней. Администратор может прочитать любую бронь для выдачи и возврата.

Ключи идемпотентности ограничены владельцем брони или автором операции. Составные ограничения уникальности нужно добавить в миграциях. Права доступа, транзакции и правила перехода между статусами реализуются в Java.

## Что будет после генерации

Снимок `raw` показывает, какие сущности, CRUD и миграции создаёт генератор. Для версии стенда реализуйте [API 2.0.0](../../../spec/v2/openapi.yaml), отключите штатные демонстрационные аккаунты и примените правила подготовки данных и секретов из [ТЗ серии](../../../spec/v2/README.md).
