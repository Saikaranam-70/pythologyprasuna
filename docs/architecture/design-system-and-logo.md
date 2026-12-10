# Brand Identity, Logo Design Direction & Design System

## 1. Brand Positioning & Visual Philosophy

**Knowledge of Quantum Medicine** (founded by **Dr. Siva Kumar, MBBS, MD (Pathology), Professor of Pathology, 14 Years of Teaching Experience**) is an authoritative, scholarly digital medical publishing house.

The design avoids flashy startup tropes, neon gradients, or cluttered generic e-commerce patterns. Instead, it combines **classical academic gravitas** (warm ivory paper surfaces, crisp editorial serif headlines, hairline rules) with **clinical precision** (clean UI grids, disciplined whitespace, accessible contrast, restrained deep-red and burnished-gold accents).

---

## 2. Official Logo Decision (Client-Confirmed Final)

### Supplied Original Logo (`details/original-logo/WhatsApp Image 2026-12-08 at 10.18.40 AM.jpeg`)
- **Client Decision (2026-12-09):** Use the **original Knowledge of Quantum Medicine logo as the final official logo** across the website (`pathologyprasunna.com`), Admin Panel, and `JSS` mobile apps.
- **Elements present:** Heart-shaped red-and-gold outer frame, royal-blue sky with clouds and golden sunbeams, central deep-red cross acting as a candle with a radiant flame at top, open book at the base, flanking laurel/olive branches, white dove with olive branch, and red-and-gold ribbon banner reading *"KNOWLEDGE OF QUANTUM MEDICINE"*.
- **Implementation Rule:** Preserve the original artwork faithfully without distorting aspect ratio or altering its symbolism. Generate cleanly sized web/mobile exports (PNG/WebP/ICO) directly from the high-resolution master (`1254×1254 px`), paired with clean horizontal and dark/light framing lockups so it remains crisp across headers, footers, favicons, and `JSS` app icons.

### Logo Asset Suite (Derived from Official Original Logo)

| Variant | Implementation | Usage |
|---|---|---|
| **1. Primary Logo** | `1254×1254` & optimized `512×512` WebP/PNG of original emblem | Hero centerpiece, About Dr. Siva Kumar crest, invoices, official certificates |
| **2. Horizontal Lockup** | Original emblem left + editorial typography *"KNOWLEDGE OF QUANTUM MEDICINE"* / *"Dr. Siva Kumar • MBBS, MD (Pathology)"* right | Website sticky header, Admin Panel header, footer masthead |
| **3. Compact Icon** | `64×64` / `96×96` high-DPI square export of the original emblem | Mobile navbar, collapsed Admin sidebar |
| **4. Mobile App Icon (`JSS`)** | Original emblem centered on clean warm-ivory / deep-navy adaptive plate (`1024×1024` iOS, Adaptive Icon foreground/background Android) | Android & iOS `JSS` launcher icons |
| **5. Favicon** | `favicon.ico` (`16/32/48px`), `icon-192.png`, `apple-touch-icon.png` (`180×180px`) generated directly from original emblem | Browser tabs & bookmarks |
| **6. Light-Background Lockup** | Original emblem + Deep Navy (`#121C2D`) & Deep Red (`#9B1B24`) lockup text | Used on `#FAF7F2` / `#FFFFFF` |
| **7. Dark-Background Lockup** | Original emblem with subtle warm-ivory halo/ring + Warm Ivory (`#F4EFE6`) & Luminous Gold (`#DDB257`) lockup text | Used on `#0D1522` / `#152033` |

---

## 3. Design System Tokens

### 3.1 Color Palette

#### Light Theme (Default)
| Token | Hex | Role |
|---|---|---|
| `--bg-canvas` | `#FAF7F2` | Warm Ivory primary page background |
| `--bg-surface` | `#FFFFFF` | Elevated cards, book detail panels, modals |
| `--bg-subtle` | `#F2ECE1` | Secondary bands, category pills, table headers |
| `--text-primary` | `#121C2D` | Deep Navy primary headings & body ink |
| `--text-secondary` | `#3D4859` | Charcoal muted prose & metadata |
| `--text-muted` | `#647082` | Captions, breadcrumbs, timestamps |
| `--brand-primary` | `#9B1B24` | Deep Red — primary CTAs, active indicators, seal accents |
| `--brand-primary-hover` | `#7E141C` | Deep Red hover/pressed state |
| `--brand-secondary` | `#B8862D` | Rich Gold — editorial rules, badges, ratings, premium borders |
| `--brand-supporting` | `#1E4D92` | Royal Blue — informational highlights, academic links |
| `--border-subtle` | `#E3DDD2` | Soft neutral warm-grey hairline borders |
| `--border-strong` | `#C9C0B1` | Input borders, focused outlines |
| `--status-success` | `#1B6B46` | Verified purchase, approved device |
| `--status-warning` | `#B4690E` | Pending payment / pending device verification |
| `--status-danger` | `#B42318` | Failed payment, revoked device, errors |

#### Dark Theme (Persistent Toggle)
| Token | Hex | Role |
|---|---|---|
| `--bg-canvas` | `#0D1522` | Deep Navy nocturnal canvas |
| `--bg-surface` | `#152033` | Elevated cards & panels |
| `--bg-subtle` | `#1C2A42` | Secondary sections & inputs |
| `--text-primary` | `#F4EFE6` | Warm Ivory primary ink |
| `--text-secondary` | `#C2CBD8` | Secondary readable prose |
| `--text-muted` | `#8D99AD` | Metadata & captions |
| `--brand-primary` | `#C93640` | Accessible Crimson for dark surfaces |
| `--brand-secondary` | `#DDB257` | Luminous Gold accents |
| `--brand-supporting` | `#4D82D6` | Accessible Royal Blue links |
| `--border-subtle` | `#25344E` | Subtle slate borders |

#### Dedicated Book Reader Modes (JSS Mobile)
- **Day (Paper):** Background `#FAF7F2`, Text `#18202C`, Accent `#9B1B24`
- **Sepia (Warm Study):** Background `#F3E9D2`, Text `#3B2F23`, Accent `#8C2D19`
- **Night (Low-Glare):** Background `#0F141D`, Text `#DFD8CC`, Accent `#DDB257`

### 3.2 Typography Scale

- **Display / Editorial Headings:** `'Playfair Display'`, Georgia, serif (`600`, `700`)
- **UI / Navigation / Controls:** `'Inter'` (Website & Admin), `'Plus Jakarta Sans'` / System Sans (`Roboto` / `SF Pro`) on native mobile
- **Long-Form Reading (Book Reader & Synopses):** `'Newsreader'` / `'Lora'` / system serif (`Literata` on Android, `New York` / `Georgia` on iOS)

| Scale | Size / Line-Height | Weight | Usage |
|---|---|---|---|
| `display-xl` | `clamp(2.5rem, 4.5vw, 3.75rem)` / `1.12` | 700 | Hero headline |
| `h1` | `2.25rem` (`36px`) / `1.2` | 700 | Page titles |
| `h2` | `1.75rem` (`28px`) / `1.25` | 600 | Section headings |
| `h3` | `1.25rem` (`20px`) / `1.35` | 600 | Card & panel titles |
| `body-lg` | `1.125rem` (`18px`) / `1.65` | 400 | Hero lead & book synopses |
| `body` | `1rem` (`16px`) / `1.6` | 400 | Standard UI & descriptions |
| `caption` | `0.875rem` (`14px`) / `1.45` | 500 | Author meta, prices, badges |
| `overline` | `0.75rem` (`12px`) / `1.3` | 600 | Uppercase tracked labels (`0.08em`) |

### 3.3 Spacing, Radii & Elevation

- **Spacing Grid:** `4px` base unit (`4, 8, 12, 16, 24, 32, 48, 64, 96, 128`). Max content container: `1280px` (`max-w-7xl`).
- **Radii:** Crisp editorial corners — `6px` inputs/buttons, `10px` book cards, `14px` feature panels, `9999px` badges/pills.
- **Shadows (Subtle, Warm-Tinted):**
  - `shadow-card`: `0 2px 10px -2px rgba(18, 28, 45, 0.06), 0 1px 3px rgba(18, 28, 45, 0.04)`
  - `shadow-book`: `0 18px 36px -12px rgba(18, 28, 45, 0.22), 0 4px 12px -4px rgba(18, 28, 45, 0.10)`
  - `shadow-modal`: `0 24px 48px -12px rgba(18, 28, 45, 0.24)`

### 3.4 Component Standards
- **Buttons:** Primary (Deep Red `#9B1B24`, white text), Secondary (Royal Blue `#1E4D92` or Charcoal outline), Gold Accent (for editorial CTAs only), Ghost. Minimum touch target `44×44px`.
- **Book Cards:** Sharp 2:3 cover aspect ratio with subtle spine highlight, title, author, category badge, verified rating (hidden if 0 reviews — never fake counts), INR/currency price + discount strike-through, quick "View Details" & "Purchase / Add to Cart".
- **Motion Discipline:** `150–250ms` cubic-bezier transitions for UI feedback; subtle GSAP/Framer Motion book-cover depth tilt on hero/detail views respecting `prefers-reduced-motion`.
