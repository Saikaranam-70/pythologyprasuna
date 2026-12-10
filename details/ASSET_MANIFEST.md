# Client Asset Manifest (`/details`)

> **Audit Date:** 2026-12-09
> **Rule:** Original client files are preserved untouched. Copies are organized into classified subdirectories using their exact original filenames.

## 1. Asset Classification & Audit

| Supplied File (Exact Name) | Dimensions / Size | Actual Content Identified | Classified Location | Status |
|---|---|---|---|---|
| `original-logo.jpeg` | 1145 × 1374 px<br>202,726 bytes | **Dr. Siva Kumar's Professional Portrait** — Seated in a white medical coat with stethoscope over a navy collared shirt, wearing dark-rimmed glasses, bright clinical office background. | `details/doctor-portrait/original-logo.jpeg` (original also preserved at `details/original-logo.jpeg`) | **Verified (Filename Swapped)** — Do not use as logo; use strictly as Dr. Siva Kumar's portrait on Homepage, About page, and Profile sections. |
| `WhatsApp Image 2026-12-08 at 10.18.40 AM.jpeg` | 1254 × 1254 px<br>286,225 bytes | **Original Knowledge of Quantum Medicine Logo** — Heart-shaped red & gold frame enclosing a royal-blue sky with clouds and golden sunbeams, a central deep-red gold-trimmed cross styled as a candle with a radiant flame at top, an open book with gold-edged pages at base, green laurel/olive leaves flanking both sides, a white dove carrying an olive branch on the right, and a deep-red ribbon banner reading *"KNOWLEDGE OF QUANTUM MEDICINE"* (white + gold serif lettering) above a blue/gold scroll ornament. | `details/original-logo/WhatsApp Image 2026-12-08 at 10.18.40 AM.jpeg` (original also preserved at `details/WhatsApp Image 2026-12-08 at 10.18.40 AM.jpeg`) | **Verified** — Primary visual reference for color palette (deep red, rich gold, royal blue) and brand symbolism. |
| *(Missing)* | — | **Client's Handwritten Requirement & Logo Concept Image** | `details/client-logo-concept/` | **GAP / MISSING** — Not present in `/details` during initial inspection. Request upload from client before finalizing vector logo sign-off. |

## 2. Visual Analysis of Existing Logo (`WhatsApp Image 2026-12-08 at 10.18.40 AM.jpeg`)

- **Core Symbolism:**
  - Illuminated flame/light rising above a central deep-red cross.
  - Open book at the base symbolizing medical & educational publishing.
  - White dove with olive branch symbolizing peace, healing, and truth.
  - Heart-shaped golden-red shield frame with royal blue celestial sky background.
  - Ornamental ribbon banner: **"KNOWLEDGE OF QUANTUM MEDICINE"**.
- **Extracted Brand Palette:**
  - Deep Crimson Red (cross, frame border, ribbon)
  - Rich Burnished Gold (trim, flame halo, text, scroll)
  - Royal Blue (sky backdrop, lower ornament field)
  - Warm Ivory / White (open book pages, dove, highlights)

## 3. Handwritten Logo Concept (Per Client Specification)

Until the handwritten image is placed in `details/client-logo-concept/`, the documented client specification requires:
1. **Circular emblem** framing.
2. **Illuminated lamp / light symbol** at the top.
3. **Cross symbol** underneath the lamp.
4. **Dr. Siva Kumar**'s name.
5. **MBBS, MD (Pathology)** qualification line.
6. **Knowledge of Quantum Medicine** brand name.

See [design-system-and-logo.md](../docs/architecture/design-system-and-logo.md) for the proposed reconciliation between the original emblem and the circular handwritten concept, along with documented design differences for client approval.
