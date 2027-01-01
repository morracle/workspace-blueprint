---
title: "Minimal Gallery design notes"
status: draft
created: 2027-01-02
updated: 2027-01-02
tags: [design, inspiration, minimalism, typography, layout, dark-ui]
skills: [minimal-gallery]
---

# Minimal Gallery

- **Source:** https://minimal.gallery — [about](https://minimal.gallery/about/), [legal terms](https://minimal.gallery/legal/), [example entry](https://minimal.gallery/hubble-studios/), and the homepage stylesheet, which was read as source.
- **License:** No open license. Copyrighted by Minimal Gallery and its licensors. Our summary of the terms: people may browse and save bookmarks only for their own inspiration. Publishing or commercially using anything from the gallery, whether changed or unchanged, requires the owner's prior written consent. Automated collection and downloading many images are also forbidden. Showcased websites remain their owners' work. [Terms](https://minimal.gallery/legal/).
- Discovered through [@csaba_kissi's X post](https://x.com/csaba_kissi/status/2138931345061715979); reviewed 2027-01-02.
- **Skill:** [skills/minimal-gallery/SKILL.md](../../skills/minimal-gallery/SKILL.md)

## What it is
A hand-picked gallery of website design inspiration, running since 2013. It also lists premium templates and tools. The free part is browsing the gallery. Some links are affiliate links. No downloadable agent skills or reusable code library were found.

## What the site demonstrates
These observations come from the gallery's own pages and stylesheet. The individual showcased designs were not visually inspected.
- **Visual hierarchy:** One font family, Inter. Headings are white and slightly heavier (weight 510); body text and links are gray (`#b3b3b3`). Each entry shows little more than the site preview, its name, and when it was added.
- **Color:** A dark, neutral palette: black page background, a few dark gray surfaces (`#181818`, `#1f1f1f`, `#242424`), and thin gray borders. All values are defined as CSS custom properties on `:root`. The header is nearly opaque black (`rgba(0, 0, 0, 0.92)`).
- **Layout:** A four-column grid of previews by default (`.posts`), with breakpoints and smaller spacing and type tokens for narrower screens. Headings use fluid sizes with `clamp()`. Images scale to their container and keep their aspect ratio.
- **Motion:** Links change color over 0.2 seconds with `ease`. A hover gradient is defined for thumbnails. The fetched stylesheet contained no `prefers-reduced-motion` rule.
- **Interaction:** Browse websites, templates, or tools; filter by tags such as app, healthcare, animation, and one-page, or by platform such as Framer and Webflow. Bookmarks are saved in local browser storage. Entries link both to a gallery detail page and to the original website.
- **Component structure:** Repeated entries share one card layout. The detail page for Hubble Studios shows the preview, credits, publication date, and the capture viewport (1440×800).

## Curation
Submissions are reviewed by people, and the gallery describes itself as highly selective.

## Adaptation notes (synthesis)
- **Nseet (native Kotlin, no AndroidX):** Browse the healthcare, app, and one-page tags for calm layouts. Keep Nseet's interface chrome visually quiet so the next reminder stands out. Build the deep pine palette the same way: shared tokens for background, a few surface levels, primary text, secondary text, and borders. Check contrast rather than copying the gallery's low-contrast grays.
- **AGSL shaders:** Use restrained shader effects and short, subtle transitions. Let the content remain the strongest visual element.
- **Jetpack Compose:** Turn chosen references into written tokens and an original layout. Use a responsive grid that reduces columns as width shrinks.
- **Multi-agent systems:** Share a short written reference brief with links, not a shared dump of gallery images. Have one agent collect references and another review the resulting original design for consistency.
- **Rights:** Save links and original notes only. Do not copy gallery screenshots, scrape listings, or republish its content without permission.
