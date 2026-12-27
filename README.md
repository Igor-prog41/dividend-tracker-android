# Dividend Tracker — Android

Android client for [Dividend Tracker](https://github.com/Igor-prog41/dividend_tracker_mvp),
a what-if dividend forecast for Canadian dividend stocks and ETFs.
Enter tickers and quantities, see declared and estimated payouts
for the next 3, 6 or 12 months.

## Status

Early development. The app currently runs on hardcoded demo data
behind a repository layer; the same layer will later call the
Dividend Tracker API hosted on Render.

## Tech

- Kotlin, Jetpack Compose, Material 3
- Single-activity app, three screens: sign in / guest, cabinet, forecast
- Demo data now, REST API later

## Authorship

Built with AI assistance (Muse) under the author's direction:
product decisions, architecture and review are the author's,
code is written by the AI. The companion web project,
[dividend_tracker_mvp](https://github.com/Igor-prog41/dividend_tracker_mvp),
is written by the author himself.

## Architecture

![Architecture](architecture.svg)

One database, three APIs: a client API serving prices and the computed
forecast to any client, an agent write API (per-agent keys, audit-logged)
for AI agents entering dividends and prices from open sources, and a
provider import behind an adapter.
