# HeliONPlay IPTV Migration Specification

Status: Approved

## 1. Objective

Convert HeliONPlay into an IPTV-only application while preserving the current
AFinity/Jellyfin visual experience. Xtream Codes is the first active provider.
The architecture must support future M3U and M3U Plus providers without another
UI or domain-model rewrite.

Jellyfin must not remain accessible to users. Its code and dependencies will be
removed progressively after equivalent IPTV flows are verified.

## 2. Product Principles

- Preserve the current Material 3 design, responsive layouts, cinematic detail
  pages, carousels, themes, and AMOLED support.
- Adapt the existing UI to provider-neutral IPTV models. Do not build a second,
  simplified Xtream-only interface.
- Keep account catalog data separate from profile data.
- Keep secrets out of source control and redact them from logs.
- Deliver one final product release, while maintaining internal compilable
  checkpoints during development.
- Support Spanish and English. English is the fallback language.

## 3. Provider Onboarding

The first screen is a provider selector:

- Xtream Codes: enabled.
- M3U: visible as `Coming soon` and disabled. Tapping shows a short explanation.
- M3U Plus: visible as `Coming soon` and disabled. Tapping shows a short explanation.

Xtream setup supports:

- Manual portal URL, username, and password entry.
- Pasting and automatically parsing `get.php`, `player_api.php`, M3U, M3U Plus,
  and URLs containing `username` and `password` query parameters.
- A required user-entered account name.
- HTTP, custom ports, and self-signed certificates after an explicit per-account
  warning and confirmation.
- Multiple portal addresses with health checks and automatic failover.
- Identity validation when credentials change. Preserve data for the same
  account; create a new account when the identity changes.

## 4. Accounts And Profiles

HeliONPlay supports multiple Xtream accounts and switching between them.

An account owns:

- Provider credentials and alternate addresses.
- Subscription status and server capabilities.
- Shared catalog, categories, images, and EPG cache.

Profiles associated with an account own independent:

- Favorites and custom lists.
- Playback progress, watched state, and history.
- Recommendations and followed series.
- UI section order and visibility.
- Playback, language, subtitle, and notification overrides.
- Parental-control rules and downloads.

Identical URL, username, and password values resolve to one account and one
shared catalog. They do not duplicate catalog storage.

On application start, users select an account and then a profile. Profile
creation requires name, avatar, type, and an optional PIN.

Profile types:

- Adult.
- Child.

Adult PIN is required when leaving a child profile or opening protected settings.
Biometric unlock is not included.

Deleting an account deletes profiles, personal data, cache, and associated
downloads after confirmation and offers backup first. Deleting a profile removes
only that profile's personal data and exclusive downloads.

## 5. Parental Controls

Child profiles use an adult-managed allowlist of categories. Individual title
exceptions are not included.

Controls include:

- Allowed categories.
- Live TV access.
- Download permission.
- Allowed usage schedule.

There is no daily duration quota. If a schedule ends during playback, the
current item may finish, but another item cannot start. Schedule restrictions
also apply to downloaded content while offline.

## 6. Main Navigation

Primary destinations:

1. Home
2. TV
3. Movies
4. Series
5. My List

Search and profile access remain in the top bar. Responsive navigation continues
to use a bottom bar or rail according to available width.

`My List` contains tabs for:

- Favorites.
- Custom lists.
- Downloads.
- History.

Jellyfin-only destinations are removed, including server administration,
Jellyseerr requests, SyncPlay, and Audiobookshelf.

## 7. Home Experience

Preserve the current configurable home and its visual components. Section order
and visibility are saved per profile.

IPTV-backed sections include, when data exists:

- Hero carousel.
- Continue watching.
- Recently added movies.
- Recently added series.
- New episodes from followed series.
- Favorites.
- Recommended for the profile.
- Movie and series categories.
- Recent and favorite channels.

Provider category order is the default. Profiles can reorder, hide, and pin
categories.

## 8. Catalog And Synchronization

Create provider-neutral contracts for account, catalog item, movie, series,
season, episode, channel, program, category, stream source, and provider
capabilities. Xtream is the first implementation.

The first synchronization is progressive:

- Show usable categories and items as they arrive.
- Build the complete local search index in the background.
- Do not block entry until the complete catalog downloads.

Automatic synchronization defaults to every six hours and can run on any
network. Users can enable `Wi-Fi only`. Manual refresh is always available.

Requests use adaptive concurrency, retry with exponential backoff, and cached
fallback data. Very large catalogs must be stored and queried through Room,
not retained as complete in-memory lists.

Cache defaults to 2 GB and is adjustable. Eviction is least-recently-used and
must never delete profile data. Metadata and artwork for favorites, lists,
progress items, and followed content receive retention priority.

## 9. Metadata Enrichment

Xtream data is authoritative for availability and playback. TMDB supplements
missing synopsis, cast, artwork, logos, trailers, ratings, recommendations, and
related titles.

Matching order:

1. Provider-supplied TMDB or IMDb identifier.
2. Normalized title, year, and media type with a confidence score.
3. Manual correction for ambiguous matches.

Metadata uses each profile's selected language and falls back to the original
language.

The application has an integrated TMDB API read-access token with an optional
user replacement. The token must be supplied through a non-versioned build
secret, exposed through BuildConfig at build time, replaceable in settings, and
never committed or logged. Any bundled APK credential must be considered
extractable and rotatable.

Trailers use the Xtream value first and TMDB/YouTube as fallback.

## 10. Search And Recommendations

Search covers the complete active account only:

- Movies.
- Series and episodes.
- Live channels.

It uses a local indexed catalog for speed and offline browsing.

Recommendations combine local profile behavior, favorites, genres, TMDB similar
content, and actual availability in the active Xtream catalog.

## 11. Movie And Series Details

Preserve the current full cinematic detail pages:

- Backdrop, poster, and logo.
- Synopsis, cast, genres, ratings, and external metadata.
- Trailers and similar content.
- Playback and list actions.
- Seasons, episodes, progress, and next episode.

Duplicate provider entries such as SD, HD, FHD, and 4K remain separate catalog
items. They are not automatically grouped as versions.

Series support automatic next-episode playback. Profiles may define local intro
and credit markers; markers remain profile-specific.

Profiles can follow series. Synchronization detects new episodes, adds them to a
home section, and sends optional notifications.

## 12. Live TV And EPG

Preserve the current Live TV home experience with:

- Favorite and recent channels.
- Provider categories.
- Current and highlighted programs.
- Channel list and full guide access.

The default TV destination is the adapted Live TV home, not a plain channel grid.
Channel order follows the provider and can be customized per profile.

EPG sources:

1. Xtream API.
2. Configurable XMLTV fallback.

Timezone is detected automatically and supports a manual per-account offset.

Catch-up is detected automatically. Compatible channels show past programs and
`Watch from start` actions.

During playback, users can zap to previous/next channel and open a side guide.
Local timeshift is not implemented; seeking live content is available only when
the provider supports Catch-up.

## 13. Playback

MPV remains the internal player. External-player launch is optional.

Stream selection:

- Detect account-supported formats.
- Select a preferred format automatically.
- Fall back between HLS/M3U8 and MPEG-TS when playback fails.
- Store a per-account format preference and permit manual override.

Mobile-data mode warns before high-quality playback and remembers network-based
quality preferences.

Preserve:

- Audio and subtitle selection.
- Subtitle appearance.
- Playback speed where applicable.
- Picture-in-Picture automatically when leaving playback.
- Continuous playback.

Chromecast supports compatible Live TV and VOD. Prefer or convert to HLS when
the Cast target cannot consume the original format.

When `max_connections` appears exhausted, warn and allow retry or stopping a
local playback session. Do not hard-block solely on potentially stale server
counts.

## 14. Subtitles

Use embedded or external subtitle tracks delivered by Xtream first.

OpenSubtitles is optional:

- A global account can be configured as the default.
- Each profile may configure its own account as an override.
- Credentials are encrypted.

## 15. Progress, History, And Lists

All personal state is local and scoped to profile.

- Playback progress and watched state are distinct.
- Watched state is retained until explicitly changed.
- Playback activity older than 90 days is deleted automatically.
- Deleting old activity does not reset watched state.
- Favorites provide a fast default collection.
- Profiles can create custom lists containing movies, series, or channels.

## 16. Downloads And Offline Mode

Downloads support compatible movies and series episodes. Download actions are
hidden or disabled when the provider/source does not support them. Live-channel
recording is out of scope.

Downloads use application-private storage. Metadata and any credential-bearing
information are encrypted. Download URLs and credentials must not appear in logs.

Offline mode permits:

- Cached catalog browsing.
- Profile data.
- Download playback.

If an account is expired or unavailable, streaming is blocked or retried as
appropriate, while existing downloads remain available.

## 17. Subscription Status

Show account status, expiration date, days remaining, allowed output formats,
maximum connections, and active connections when provided.

Default expiration notifications occur 7, 3, and 1 day before expiry and are
configurable.

## 18. Notifications

Notifications include:

- Playback and downloads.
- Subscription expiration.
- Followed-series episodes.
- Optional new content by profile and category.
- Application updates once an official repository exists.

## 19. Backup And Restore

Provide encrypted export/import with selectable profiles. The export includes:

- Accounts and alternate addresses.
- Selected profiles and personal data.
- Favorites, lists, progress, watched state, and retained history.
- Preferences and parental rules.
- Credentials for Xtream, TMDB, and OpenSubtitles only after explicit confirmation.

Downloads are excluded.

The user chooses an export password. Use a modern password KDF and authenticated
encryption. Android Keystore keys are never exported directly.

## 20. Branding And Languages

- Application name: HeliONPlay.
- Package: `com.streamls.helionplay`.
- Preserve current visual styling and themes.
- Adapt the icon, logo, and splash to HeliONPlay while retaining the current
  aesthetic.
- Interface languages: Spanish and English.
- UI language is global; metadata and subtitle preferences are per profile.

## 21. Updates And Diagnostics

Remove all update requests to the original AFinity repository. Prepare a
centralized HeliONPlay update source, but keep update checks disabled until an
official repository is configured.

Diagnostics remain local and exportable. No analytics or automatic crash
telemetry is included.

## 22. Platform And Distribution

- Minimum Android version: Android 8.0, API 26.
- Target form factors: phone and tablet.
- Prepare focus/navigation abstractions for future Android TV support, but TV is
  not part of the initial release acceptance criteria.
- ABIs: `arm64-v8a` and `armeabi-v7a`.
- Artifacts: per-ABI APKs and Android App Bundle.
- Release builds require a release keystore stored outside the repository.
  Publication must fail instead of falling back to debug signing.

## 23. Testing

Required coverage:

- Unit tests for parsing, identity, matching, profile rules, schedules, and state.
- Integration tests for database, synchronization, caching, encryption, and
  repository behavior.
- UI tests for provider selection, account login, profile selection, home,
  details, playback launch, and child restrictions.

Remote Xtream integration tests use a real dedicated test server. Credentials
are stored in a Git-ignored local properties file and protected CI secrets.
When secrets are absent, only remote tests are skipped; local tests and builds
must continue.

## 24. Internal Implementation Order

Although there is one final product delivery, development remains buildable at
internal checkpoints:

1. Provider-neutral domain and persistence schema.
2. Xtream account, address, capability, and profile session flows.
3. Progressive catalog synchronization and local index.
4. Main navigation and configurable home using current UI components.
5. Movie/series details and playback.
6. Live TV, EPG, Catch-up, and zapping.
7. Search, recommendations, lists, history, and followed series.
8. Downloads, offline mode, parental controls, and backup.
9. TMDB/OpenSubtitles enrichment and notification policies.
10. Remove unused Jellyfin code/dependencies and complete compatibility work.
11. Full automated and device validation.

## 25. Release Acceptance Criteria

The migration is complete when:

- A fresh install never requests Jellyfin credentials.
- Xtream works without any Jellyfin service, SDK, server, or session.
- Provider selection, multiple accounts, multiple profiles, and child controls
  work as specified.
- The existing visual experience is preserved across Home, TV, Movies, Series,
  My List, search, details, and playback.
- Catalog synchronization, cache, EPG, Catch-up, search, downloads, offline mode,
  backup, and metadata enrichment meet this specification.
- No runtime path or visible destination depends on Jellyfin, Jellyseerr,
  Audiobookshelf, or SyncPlay.
- Secrets are absent from Git history, logs, exported diagnostics, and generated
  metadata.
- Debug APKs, signed release APKs, and AAB build for both supported ABIs.
- Automated tests pass, with remote tests conditionally executed when secrets
  exist.
