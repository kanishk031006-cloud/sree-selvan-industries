import { defineConfig } from 'vitest/config';
import react from '@vitejs/plugin-react';
import path from 'path';
import { createAutoApiProxyPlugin } from '../shared/viteAutoApiProxy.mjs';

const fromAppNodeModules = (pkg: string) =>
  path.resolve(__dirname, './node_modules', pkg);

export default defineConfig({
  plugins: [react(), createAutoApiProxyPlugin({ ports: [8080, 8082] })],
  resolve: {
    alias: {
      '@': path.resolve(__dirname, './src'),
      '@shared': path.resolve(__dirname, '../shared'),
      react: fromAppNodeModules('react'),
      'react-dom': fromAppNodeModules('react-dom'),
      'react-router-dom': fromAppNodeModules('react-router-dom'),
      '@tanstack/react-query': fromAppNodeModules('@tanstack/react-query'),
      '@radix-ui/react-slot': fromAppNodeModules('@radix-ui/react-slot'),
      '@radix-ui/react-dialog': fromAppNodeModules('@radix-ui/react-dialog'),
      '@radix-ui/react-dropdown-menu': fromAppNodeModules('@radix-ui/react-dropdown-menu'),
      '@radix-ui/react-label': fromAppNodeModules('@radix-ui/react-label'),
      '@radix-ui/react-select': fromAppNodeModules('@radix-ui/react-select'),
      '@radix-ui/react-separator': fromAppNodeModules('@radix-ui/react-separator'),
      '@radix-ui/react-tabs': fromAppNodeModules('@radix-ui/react-tabs'),
      axios: fromAppNodeModules('axios'),
      'class-variance-authority': fromAppNodeModules('class-variance-authority'),
      clsx: fromAppNodeModules('clsx'),
      'lucide-react': fromAppNodeModules('lucide-react'),
      'tailwind-merge': fromAppNodeModules('tailwind-merge'),
    },
    dedupe: ['react', 'react-dom', 'react-router-dom', '@tanstack/react-query'],
  },
  server: {
    port: 5173,
    fs: {
      allow: ['..'],
    },
    proxy: {
      '/ws': {
        target: process.env.VITE_BACKEND_URL ?? 'http://localhost:8080',
        ws: true,
      },
    },
  },
  build: {
    outDir: 'dist',
    rollupOptions: {
      output: {
        manualChunks: {
          'react-vendor': ['react', 'react-dom', 'react-router-dom'],
          'ui-motion': ['framer-motion', 'lucide-react'],
        },
      },
    },
  },
  test: {
    globals: true,
    environment: 'jsdom',
    setupFiles: ['./src/test/setup.ts'],
    css: true,
    server: {
      deps: {
        inline: [/^@radix-ui\//, /^@tanstack\//, /^react-router/, /^lucide-react/],
      },
    },
  },
});
