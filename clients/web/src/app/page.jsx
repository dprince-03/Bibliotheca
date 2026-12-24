import Link from 'next/link';
import { t } from '@/lib/i18n';

const ACCOUNT_TYPES = ['reader', 'author', 'library', 'school'];

/** Placeholder start screen. Later: sign in, then the last-used account type. */
export default function Home() {
  return (
    <main>
      <h1>{t('app.title')}</h1>
      <nav aria-label={t('home.accountTypes')}>
        <ul>
          {ACCOUNT_TYPES.map((type) => (
            <li key={type}>
              <Link href={`/${type}`}>{t(`${type}.title`)}</Link>
            </li>
          ))}
        </ul>
      </nav>
    </main>
  );
}
