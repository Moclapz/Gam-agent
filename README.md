# Gam-agent

Mandinka-first AI assistant for **The Gambia**, then Wolof for Senegal. Built for a
cheap Android phone, running on a cloud model — the phone is only the screen.

Part of the Senegal Project: Solomon brings the idea, the language and the app.
Chongyang brings the server and model hosting — one year of API, cloud hosting,
VPS and model hosting free. Prototype clock: 2 to 3 months from December 2026.
Revenue share noted for later, no numbers yet.

## What it is

One screen. You type or speak in Mandinka, the assistant answers in Mandinka.
Information, news, letters — the everyday things people need, in their own
language. English and Wolof follow the same screen, Mandinka first.

## How it runs

- Android app, Kotlin + Jetpack Compose. Min SDK 26, target SDK 35.
- The model lives in the cloud. The app talks to an OpenAI-compatible chat
  endpoint. Base URL, API key and model are entered in Settings on the phone —
  nothing is hardcoded, no key ever ships in the code.
- Small data by design: text in, text out. No downloads without asking.

## Status

Scaffold. One chat screen wired to the API, settings for the endpoint.
Not yet run on a phone.

## License

MIT. Change it if the project needs another one.
