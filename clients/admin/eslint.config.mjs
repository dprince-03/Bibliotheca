import nextVitals from 'eslint-config-next/core-web-vitals';

// Includes React, hooks and jsx-a11y rules. No TypeScript (ADR 0004).
const config = [...nextVitals, { ignores: ['.next/**', 'out/**', 'coverage/**'] }];

export default config;
