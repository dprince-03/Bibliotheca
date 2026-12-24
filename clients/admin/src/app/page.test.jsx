import { render, screen } from '@testing-library/react';
import { expect, it } from 'vitest';
import Home from './page';

it('lists the six work queues', () => {
  render(<Home />);
  expect(screen.getAllByRole('listitem')).toHaveLength(6);
});
