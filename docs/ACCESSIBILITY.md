# Accessibility notes

Fern aims to stay usable with TalkBack and large fonts.

## Bottom navigation
Each tab icon is decorative (`contentDescription = null`) and its visible label announces the destination, so TalkBack reads it once:

| Tab | Label |
| --- | --- |
| Home | Home |
| Details | Details |
| Apps | Apps |
| More | More |

## Detail sheets and cards
Tapping a Home card opens a bottom sheet that TalkBack can swipe through. Details cards are headers you double-tap to open or close, and the one-line summary is read while a card is closed.

## Sharing
Share actions on Details include distinct labels for plain text, Markdown, and CSV exports so screen readers can distinguish them.

## Audits
Open issues tagged `accessibility` welcome content-description and contrast reports.
