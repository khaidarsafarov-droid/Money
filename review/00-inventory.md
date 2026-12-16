# Инвентарь Android-приложения Money

Снято с `master` (`183984c`, после PR #83). Скриншоты и пакеты исходников лежат рядом, номер совпадает: `03-debts.png` и `03-debts.txt`.

## Счёт

| Что | Число |
| --- | ---: |
| Экраны | **20** |
| Именованные диалоги и нижние листы | **30** |
| Из них снято на JVM | 22 |
| Из них не снято | 8 |
| Встроенные подтверждения без своего composable | 7 (в 30 не входят, отдельно не сняты) |
| Пользовательские функции | **51** |

Как посчитаны экраны. В `NavHost` 16 маршрутов (`AppRoutes`). Онбординг — не маршрут, а гейт до `NavHost`. Маршруты `clients/new` и `clients/{clientId}/edit` — один `ClientEditorScreen`. У маршрута `home` пять вкладок, и четыре из них (кроме самой главной) посчитаны отдельными экранами. Итого: 15 уникальных composable маршрутов + онбординг + 4 дополнительные вкладки = 20.

Как посчитаны диалоги. Именованный composable, который открывается поверх экрана (`AlertDialog`, `ModalBottomSheet`, `MoneyDialog`, карточка чек-ина). Обёртки `MoneyDialog` и `MoneyInWindowSheet` не считаются. Семь коротких подтверждений, вшитых в родительский экран, перечислены отдельно и в 30 не входят.

## Экраны

| № | Русское имя | Код | Файлы | Composable / ViewModel |
| --- | --- | --- | --- | --- |
| 01 | Как вас зовут | `OnboardingScreen` | `ui/onboarding/OnboardingScreen.kt`, `OnboardingViewModel.kt` | `OnboardingScreen`, `OnboardingViewModel` |
| 02 | Главная | `HomeTab.Home`, маршрут `home` | `ui/home/HomeScreen.kt`, `PhoneHomeLayout.kt`, `TabletHomeLayout.kt`, `ui/budget/BudgetViewModel.kt` | `HomeScreen`, `BudgetViewModel` |
| 03 | Долги | `HomeTab.Debts` | `ui/home/PhoneHomeLayout.kt`, `ui/debtors/DebtorsViewModel.kt`, `data/repository/DebtorRepositoryImpl.kt` | `HomeScreen`, `DebtorsViewModel`, `addDebtor`, `processDebtPaymentInternal`, `openCounterDebt` |
| 04 | Цели (вкладка) | `HomeTab.Goals` | `ui/components/GoalListItem.kt`, `GoalsSectionSummary.kt`, `ui/goal/GoalViewModel.kt` | `HomeScreen`, `GoalViewModel`, `GoalRepository.addGoal` |
| 05 | Заметки | `HomeTab.Notes` | `ui/notes/NotesPage.kt`, `NoteViewModel.kt` | `NotesPage`, `NoteViewModel`, `NoteRepository.addNote` |
| 06 | Ещё | `HomeTab.More` | `ui/home/MorePage.kt` | `MorePage` внутри `HomeScreen` |
| 07 | Хаб целей | `GoalScreen`, маршрут `goal_hub` | `ui/goal/GoalScreen.kt`, `GoalHubViewModel.kt` | `GoalScreen`, `GoalHubViewModel` |
| 08 | Карточка цели | `GoalDetailScreen`, `goals/{goalId}` | `ui/goal/GoalDetailScreen.kt`, `GoalViewModel.kt` | `GoalDetailScreen`, `GoalViewModel` |
| 09 | Корзина | `TrashScreen`, маршрут `trash` | `ui/trash/TrashScreen.kt`, `data/trash/TrashStore.kt` | `TrashScreen`, `TrashStore.list/restore/purge/purgeExpired` |
| 10 | Клиенты | `ClientListScreen`, маршрут `clients` | `ui/clients/ClientsScreens.kt`, `ClientsViewModel.kt` | `ClientListScreen`, `ClientsViewModel` |
| 11 | Новый клиент | `ClientEditorScreen`, `clients/new` и `clients/{id}/edit` | тот же `ClientsScreens.kt` | `ClientEditorScreen`, `ClientsViewModel`, `ClientRepository.save` |
| 12 | Карточка клиента | `ClientDetailScreen`, `clients/{clientId}` | тот же `ClientsScreens.kt` | `ClientDetailScreen` |
| 13 | Резервные копии | `BackupSettingsScreen`, `backup_settings` | `ui/settings/BackupSettingsScreen.kt`, `BackupSettingsViewModel.kt` | `BackupSettingsScreen`, `BackupSettingsViewModel` |
| 14 | Синхронизация | `SyncPairingScreen`, `sync_settings` | `ui/settings/SyncPairingScreen.kt`, `data/sync/SyncService.kt` | `SyncPairingScreen`, `SyncService.pairWithQr`, `pairWithPin` |
| 15 | Конфиденциальность | `PrivacySettingsScreen` | `ui/settings/PrivacySettingsScreen.kt`, `PrivacySettingsViewModel.kt` | `PrivacySettingsScreen` |
| 16 | Голосовой отчёт | `VoiceSettingsScreen` | `ui/settings/VoiceSettingsScreen.kt`, `VoiceSettingsViewModel.kt` | `VoiceSettingsScreen` |
| 17 | Язык | `AppLanguageScreen` | `ui/settings/AppLanguageScreen.kt` | `AppLanguageScreen`, `AppLanguageStorage` |
| 18 | Автопилот | `AutopilotSettingsScreen` | `ui/settings/AutopilotSettingsScreen.kt`, `AutopilotSettingsViewModel.kt` | `AutopilotSettingsScreen` |
| 19 | Календарь | `CalendarSettingsScreen` | `ui/settings/CalendarSettingsScreen.kt`, `CalendarSettingsViewModel.kt` | `CalendarSettingsScreen` |
| 20 | Уведомления о долгах | `DebtNotificationSettingsScreen` | `ui/settings/DebtNotificationSettingsScreen.kt` | `DebtNotificationSettingsScreen`, `DebtorsViewModel` |

Маршруты `NavHost`: `home`, `goals/{goalId}`, `goal_hub`, `app_language`, `privacy_settings`, `trash`, `autopilot_settings`, `calendar_settings`, `debt_notification_settings`, `voice_settings`, `backup_settings`, `sync_settings`, `clients`, `clients/new`, `clients/{clientId}/edit`, `clients/{clientId}`.

## Диалоги и нижние листы

| № | Русское имя | Код | Файл | Снимок |
| --- | --- | --- | --- | --- |
| 21 | Форма долга | `DebtorFormDialog` | `ui/debtors/AddDebtorDialog.kt` | да |
| 22 | Добавить оплату | `DebtPaymentDialog` | `ui/debtors/DebtPaymentDialog.kt` | да |
| 23 | Переплата | `OverpaymentSheet` | `ui/debtors/OverpaymentSheet.kt` | да |
| 24 | Новая цель | `GoalFormDialog` | `ui/goal/GoalFormDialog.kt` | да |
| 25 | Журнал цели | `GoalProgressLogDialog` | `ui/goal/GoalProgressLogDialog.kt` | да |
| 26 | Валюта по умолчанию | `CurrencyPickerDialog` | `ui/settings/CurrencyPickerDialog.kt` | да |
| 27 | Перевод на цель | `AddTransferDialog` | `ui/budget/AddBudgetDialogs.kt` | да |
| 28 | Расход | `AddExpenseDialog` | `ui/budget/AddBudgetDialogs.kt` | да |
| 29 | Быстрая оплата | `QuickPaymentSheet` | `ui/components/QuickPaymentSheet.kt` | да |
| 30 | История долга | `DebtHistorySheet` | `ui/debtors/DebtHistorySheet.kt` | да |
| 31 | История контакта | `ContactDebtHistorySheet` | `ui/debtors/ContactDebtHistorySheet.kt` | да |
| 32 | Напомнить | `DebtMessageChannelSheet` | `ui/debtors/DebtMessageChannelSheet.kt` | да |
| 33 | Советник | `DebtAdvisorBottomSheet` | `ui/debtors/DebtAdvisorBottomSheet.kt` | да |
| 34 | Еженедельная проверка | `DebtCheckInSheet` | `ui/debtors/DebtCheckInSheet.kt` | да |
| 35 | Долг закрыт | `DebtCelebrationDialog` | `ui/debtors/DebtCelebrationDialog.kt` | да |
| 36 | Идеи дохода | `IncomeIdeasDialog` | `ui/debtors/IncomeIdeasDialog.kt` | да |
| 37 | Что добавить | `AddActionSheet` | `ui/home/AddActionSheet.kt` | да |
| 38 | Меню нового долга | `DebtAddMenuSheet` | `ui/home/AddActionSheet.kt` | да |
| 39 | Разбор фото | `DebtPhotoReviewSheet` | `ui/debtors/DebtPhotoReviewSheet.kt` | да |
| 40 | Тест психотипа | `PsychotypeTestDialog` | `ui/goal/PsychotypeTestDialog.kt` | да |
| 41 | Пароль бэкапа | `BackupPasswordDialog` | `ui/settings/BackupSettingsDialogs.kt` | да |
| 42 | Новая заметка | `NoteFormDialog` | `ui/notes/NotesPage.kt` | да |
| — | Просмотр файла восстановления | `BackupRestorePreviewDialog` | `BackupSettingsDialogs.kt` | нет, нужен выбранный файл бэкапа |
| — | Удалить копию на Диске | `DeleteRemoteBackupDialog` | `BackupSettingsDialogs.kt` | нет, нужен подключенный Drive |
| — | Отключить Google Диск | `DisconnectGoogleBackupDialog` | `BackupSettingsDialogs.kt` | нет, нужен аккаунт |
| — | Удалить все данные | `DeleteAllLocalDataDialog` | `BackupSettingsDialogs.kt` | нет, подтверждение разрушительного действия, открывается из экрана бэкапа |
| — | Выбор челленджа | `ChallengePickerDialog` (private) | `ui/goal/GoalScreen.kt` | нет, private, живёт внутри хаба |
| — | Выбор долга для челленджа | `DebtPickDialog` (private) | `GoalScreen.kt` | нет, private |
| — | Запись дневника удачи | `LuckDiaryEntryDialog` (private) | `GoalScreen.kt` | нет, private |
| — | Шаги цели | `GoalActionsDialog` | `ui/goal/GoalActionsPanel.kt` | нет: на JVM падает, вложенный `verticalScroll` внутри уже скроллящегося `MoneyDialog` получает бесконечную высоту |

Встроенные подтверждения без отдельного composable (в 30 не входят):

- закрытие события календаря — `HomeDialogs.kt`
- удаление цели — `GoalDetailScreen.kt`
- подтверждение в настройках уведомлений — `DebtNotificationSettingsScreen.kt`
- «перевод больше остатка цели» — третий `AlertDialog` в `AddBudgetDialogs.kt`
- время голосового отчёта и отзыв о тесте — два `AlertDialog` в `VoiceSettingsScreen.kt`
- шторка возврата на телефоне — `PhoneHomeLayout.kt`
- шторка на карточке клиента — `ClientsScreens.kt`

## Пользовательские функции

1. Онбординг — `OnboardingScreen`, `OnboardingViewModel.finish`
2. Баланс и ближайшие долги — `HomeScreen`, `BudgetViewModel`
3. Добавить долг — `DebtorFormDialog`, `DebtorRepository.addDebtor`
4. Редактировать долг — `DebtorFormDialog`, `DebtorsViewModel.updateDebtor`
5. Платёж — `DebtPaymentDialog`, `processDebtPaymentInternal`
6. Переплата: закрыть долг ровно на остаток — `OverpaymentSheet`, `settleExactSync`
7. Переплата: встречный долг — `openCounterDebt`, операция `COUNTER_DEBT_OFFSET`
8. Отметить оплаченным из меню карточки — `DebtorsViewModel.markAsPaidReturningId`
9. Удаление с отменой 5 секунд — `StagedDeleteCoordinator`
10. Корзина — `TrashScreen`, `TrashStore`
11. Восстановить — `TrashStore.restore`
12. Удалить навсегда — `TrashStore.purge` (пишет `sync_tombstones`)
13. Автоочистка старше 30 дней — `TrashStore.purgeExpired` из `MoneyApplication.onCreate`
14. Валюта конкретного долга — чипы в `DebtorFormDialog`
15. Валюта по умолчанию — `CurrencyPickerDialog`, `Formatters.activeRegion`
16. Итоги по валютам — `CurrencyTotals`
17. Напоминание через приложение SMS — `SmsSender.openSmsApp` (`ACTION_SENDTO`, без `SEND_SMS`)
18. Напоминание в WhatsApp, Telegram или почту — `DebtMessageChannelSheet`, `DebtReminderShare`
19. История долга и аванс — `DebtHistorySheet`
20. История долгов одного контакта — `ContactDebtHistorySheet`
21. Импорт долгов с фото — `DebtPhotoReviewSheet`, `DebtPhotoParser`
22. Быстрая оплата — `QuickPaymentSheet`
23. Советник — `DebtAdvisorBottomSheet`, `buildAdvisorMessages`
24. Еженедельная проверка — `DebtCheckInSheet`
25. Празднование закрытия — `DebtCelebrationDialog`
26. Идеи дохода — `IncomeIdeasDialog`
27. Календарь долгов — `CalendarSettingsScreen`, `DebtCalendarSyncService`
28. Уведомления о долгах — `DebtNotificationSettingsScreen`, `PersonalDebtMessageWorker`
29. Создать цель — `GoalFormDialog`, `GoalRepository.addGoal`
30. Карточка цели — `GoalDetailScreen`
31. Перевод на цель — `AddTransferDialog`, `BudgetRepository.addGoalTransfer`
32. Расход с цели — `AddExpenseDialog`
33. Журнал прогресса цели — `GoalProgressLogDialog`
34. Хаб целей и план погашения — `GoalScreen`, `GoalHubViewModel`
35. Тест психотипа — `PsychotypeTestDialog`
36. Челленджи — `ChallengePickerDialog` внутри `GoalScreen`
37. Дневник удачи — `LuckDiaryEntryDialog`, `LuckDiaryRepository`
38. Список заметок — `NotesPage`
39. Новая заметка — `NoteFormDialog`, `NoteRepository.addNote`
40. Клиенты рабочего режима — `ClientListScreen`, `ClientRepository.save`
41. Личный / рабочий режим — `AppMode`, переключатель в `MorePage`
42. Язык — `AppLanguageScreen`
43. Приватность: скрыть суммы и текст «данные только на устройстве» — `PrivacySettingsScreen`
44. Автопилот — `AutopilotSettingsScreen`
45. Голосовой отчёт — `VoiceSettingsScreen`, `VoiceReportScheduler`
46. Локальный бэкап в файл — `BackupSettingsScreen`
47. Бэкап в Google Drive — `BackupSettingsViewModel`
48. Удалить все локальные данные — `DeleteAllLocalDataDialog`
49. Синхронизация по Wi-Fi (QR и PIN) — `SyncPairingScreen`, `SyncService`
50. Поиск долгов — кнопка поиска в `HomeScreen` открывает вкладку долгов с `openDebtSearch`
51. Виджет прогресса цели на рабочем столе — `widget/GoalProgressWidget.kt` (`RemoteViews`, не Compose)

Процентная ставка (`interest_rate_bps`) в формах скрыта, колонка в базе остаётся. Это не отдельная функция.
