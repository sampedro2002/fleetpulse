# ADR-006: Landing page (headless CMS for the landing page)

- **Status:** Accepted; Strapi or Contentful still open
- **Date:** 2026-11-27

## Context
The landing page texts and images should change without a new deploy.

## Options
1. Texts inside the Astro code.
2. Strapi.
3. Contentful.

## Decision
Astro with a headless CMS (Jamstack) read when Astro builds the pages. The provider (Strapi or Contentful) is still open.

## Consequences
- **Good:** People without code access can edit the content, and Astro delivers fast static pages (SSG).
- **Bad:** Costs one more service (4.2), and the exact CMS provider (Strapi vs Contentful) is still open and must be finalized before implementation.
