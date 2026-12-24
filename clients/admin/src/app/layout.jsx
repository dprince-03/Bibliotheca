import './globals.css';
import { t } from '@/lib/i18n';

export const metadata = {
  title: t('app.title'),
  description: t('app.description'),
  robots: { index: false, follow: false },
};

/** @param {{ children: import('react').ReactNode }} props */
export default function RootLayout({ children }) {
  return (
    <html lang="en">
      <body>{children}</body>
    </html>
  );
}
