import { render, screen } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { AccountHome } from './AccountHome';

describe('AccountHome', () => {
  it('shows the account type title as the page heading', () => {
    render(<AccountHome type="library" />);
    expect(screen.getByRole('heading', { level: 1, name: 'Library' })).toBeInTheDocument();
  });
});
