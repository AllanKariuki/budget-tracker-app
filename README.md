# Budget Tracker (Android · Kotlin · Jetpack Compose)

Reads M-PESA, bank and other transaction SMS, records them, auto-labels them, and asks you at 8 PM to label anything it wasn't sure about.

## How it works
| Piece | File |
|---|---|
| Live SMS capture | `sms/SmsReceiver.kt` |
| Inbox back-fill (last 60 days, plus a catch-up on every app open) | `sms/InboxImporter.kt` |
| Parsing (M-PESA send/paybill/till/withdraw/airtime/Fuliza/M-Shwari/reversal, plus generic bank/card/Airtel) | `parser/SmsParser.kt` |
| Auto-labelling: learned rules → channel → Kenyan merchant keywords → low-confidence fallback | `parser/Categorizer.kt` |
| Anything below 70% confidence is flagged `needsReview` | `Categorizer.REVIEW_THRESHOLD` |
| In-memory store (`StateFlow`), saved to `files/ledger.json` | `data/LedgerRepository.kt`, `data/LedgerStore.kt` |
| 8 PM reconciliation notification (WorkManager) | `reconcile/ReconcileWorker.kt` |
| Design tokens (colors, shapes, type) | `ui/theme/Theme.kt` |

Labelling a transaction in Review teaches the app: future (and currently pending) transactions from the same counterparty are labelled automatically.

## Run
```bash
./gradlew testDebugUnitTest      # parser tests
./gradlew installDebug
```
Emulator testing:
```bash
adb emu sms send MPESA "TK24AAA1BB Confirmed. Ksh120.00 paid to MAMA WANJIKU. on 2/11/26 at 1:00 PM.New M-PESA balance is Ksh730.00. Transaction cost, Ksh0.00."
adb shell am broadcast -n com.allankariuki.budgettracker/.DebugReconcileReceiver   # fire the 8 PM review now (debug builds only)
```

## Notes
- Google Play restricts READ_SMS/RECEIVE_SMS to default SMS apps or approved use cases. Sideloading is fine; Play distribution needs a permissions declaration (or a different capture approach).
- The storage layer is a single seam (`LedgerStore`) so cloud sync can be added later.
