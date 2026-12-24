import { fileURLToPath } from 'node:url';

// clients/ is the root so the shared packages in clients/shared resolve.
const clientsRoot = fileURLToPath(new URL('..', import.meta.url));

/** @type {import('next').NextConfig} */
const nextConfig = {
  output: 'standalone', // small container image
  reactStrictMode: true,
  turbopack: { root: clientsRoot },
  outputFileTracingRoot: clientsRoot,
  poweredByHeader: false,
};

export default nextConfig;
