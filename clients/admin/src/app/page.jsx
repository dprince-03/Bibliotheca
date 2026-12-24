import { t } from '@/lib/i18n';

const QUEUES = ['applications', 'identityChecks', 'bookApprovals', 'reports', 'appeals', 'tickets'];

/** Placeholder for the work queues (docs/REQUIREMENTS_FUNCTIONAL.md, ADM-02). */
export default function Home() {
  return (
    <main>
      <h1>{t('app.title')}</h1>
      <h2>{t('queues.title')}</h2>
      <ul>
        {QUEUES.map((queue) => (
          <li key={queue}>{t(`queues.${queue}`)}</li>
        ))}
      </ul>
    </main>
  );
}
