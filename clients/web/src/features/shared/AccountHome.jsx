import { t } from '@/lib/i18n';

/**
 * Placeholder home for one account type, until its screens are built.
 * @param {{ type: 'reader' | 'author' | 'library' | 'school' }} props
 */
export function AccountHome({ type }) {
  return (
    <main>
      <h1>{t(`${type}.title`)}</h1>
      <p>{t(`${type}.empty`)}</p>
    </main>
  );
}
