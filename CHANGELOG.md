# Changelog

All notable changes to this project are documented here. The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

## [Unreleased]

### Added
- Eye toggle on the home summary card hides spending, income, budget and M-PESA amounts; the choice is remembered.
- Ziidi balance card on the home screen, read from the latest Ziidi SMS (respects the hide toggle).
- Export button on the Insights screen: share the shown month as a spreadsheet (CSV) or a PDF statement with totals, spending by category and every transaction.

### Fixed
- Hiding amounts now also hides the monthly budget figure.
- Ziidi balance is only read from M-PESA/Ziidi senders and no longer mistakes the M-PESA balance for it.
- Incoming SMS are saved before the receiver returns, so a transaction is not lost if Android kills the app right after.
