# Changelog

All notable changes to this project are documented here. The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

## [Unreleased]

### Added
- Eye toggle on the home summary card hides spending, income, budget and M-PESA amounts; the choice is remembered.
- Ziidi balance card on the home screen, read from the latest Ziidi SMS (respects the hide toggle).
- Export button on the Insights screen: share the shown month as a spreadsheet (CSV) or a PDF statement with totals, spending by category and every transaction.
- Theme switch on Home that cycles System, Light and Dark; the choice is remembered and the system bars follow it.
- Home spending chart with Day, Week, Month, Year and Custom (date range) views, plus arrows to step through past periods.
- Export button on the Activity screen that exports the currently filtered list.

### Changed
- Home "This week" card replaced by the range spending chart.
- New blue look: blue gradient summary card, pale blue background, white bottom bar with a centre add button, blue highlights and red expense amounts; dark mode updated to match.

### Fixed
- Hiding amounts now also hides the monthly budget figure.
- Ziidi balance is only read from M-PESA/Ziidi senders and no longer mistakes the M-PESA balance for it.
- Incoming SMS are saved before the receiver returns, so a transaction is not lost if Android kills the app right after.
- Each export writes a new file, so a later export never changes a file already shared; exports older than a day are cleaned up.
- PDF statements show each transaction's fee, and large amounts shrink to fit their column.
- CSV keeps amounts with more than two decimals exactly as stored.
- Home chart moves to the new day/hour when left open, builds hourly bars from real clock hours on daylight-saving days, and shows yearly bars for custom ranges over two years.
