import { render, screen } from '@testing-library/react';
import { expect, it } from 'vitest';
import Home from './page';

it('has one main heading', () => {
  render(<Home />);
  expect(screen.getByRole('heading', { level: 1 })).toHaveTextContent('Bibliotheca');
});
