import { t } from '@/lib/i18n';

/** Home page placeholder. Pages to come: for libraries, schools and authors, about, help, contact, privacy, terms. */
export default function Home() {
  return (
    <main>
      <h1>{t('app.title')}</h1>
      <p>{t('home.lead')}</p>
    </main>
  );
}
