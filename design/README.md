# BEAUTIZY — Design phase / Gold & Coal

## Purpose
This branch contains a standalone, responsive design prototype created without Figma. It is deliberately isolated from the Android application source.

## Design direction
The current approved direction is **Gold & Coal**:
- Coal background: `#121212`
- Primary gold: `#D4AF37`
- Warm charcoal surfaces, subtle gold borders, restrained highlights
- Premium editorial headings with high-contrast, readable body text
- No external font, image, API, or paid-service dependency in the prototype

This direction supersedes older palette descriptions in legacy design notes where they conflict.

## Included flows
1. Client: home / discovery
2. Client: establishment profile and services
3. Client: professional selection
4. Client: booking flow and time-slot selection
5. Client: appointments
6. Professional: personal dashboard and agenda
7. Establishment: team, services, and operations
8. Administration: moderation and platform oversight

## Interaction and responsive behavior
- Navigation between all eight views
- FR / AR / EN language selector
- Arabic switches the document to RTL; French and English use LTR
- Responsive layout for compact mobile screens and wider desktop screens
- Booking time-slot selection is interactive
- Booking confirmation is intentionally a demo notice; no real booking is created

## Data integrity
All names, prices, ratings, metrics, and appointment rows in this prototype are illustrative placeholders. They are not verified business records and must not be copied into production data.

## Safety boundary
- No Android Kotlin/Compose source files were modified.
- No Room schema, migrations, Firebase rules, authentication, or production data were changed.
- The prototype is not connected to any backend.
- No real appointment, payment, message, or account action can be triggered.

## Next design review
Review the prototype on a phone and desktop. Once the visual direction and screen structure are accepted, map each approved view to existing Compose screens and components in a separate implementation phase, preserving the current data and security layers.
