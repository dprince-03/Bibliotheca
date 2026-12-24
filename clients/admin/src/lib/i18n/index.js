import en from './messages/en.json';

const catalogues = { en };

/**
 * Looks up interface text. Every string comes from the translation files (docs/CLIENTS.md).
 * @param {string} key dotted key, such as 'reader.title'
 * @param {string} [locale]
 * @returns {string}
 */
export function t(key, locale = 'en') {
  const value = key.split('.').reduce((node, part) => node?.[part], catalogues[locale]);
  return typeof value === 'string' ? value : key;
}
