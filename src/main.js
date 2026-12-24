import { mount } from 'svelte';
import '@fontsource/amiri/400.css';
import '@fontsource/amiri/700.css';
import './app.css';
import App from './App.svelte';

if ('serviceWorker' in navigator) {
  window.addEventListener('load', () => {
    navigator.serviceWorker.register('/sw.js').catch(() => {});
  });
}

const app = mount(App, {
  target: document.getElementById('app'),
});

export default app;
