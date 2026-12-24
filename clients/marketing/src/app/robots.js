/** Public pages are indexable; the app, admin and API hosts are not (docs/SEO_AEO.md). */
export default function robots() {
  return { rules: [{ userAgent: '*', allow: '/' }] };
}
