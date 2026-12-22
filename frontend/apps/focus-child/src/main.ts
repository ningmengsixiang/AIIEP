import { createApp } from 'vue';

import { createPinia } from 'pinia';

import { setUnauthorizedHandler } from '#/api/request';
import { useAuthStore } from '#/stores/auth';
import { useOfflineStore } from '#/stores/offline';

import App from './App.vue';
import router from './router';

import '#/styles/child.css';

const app = createApp(App);
const pinia = createPinia();
app.use(pinia);
app.use(router);

const auth = useAuthStore(pinia);
const offline = useOfflineStore(pinia);
setUnauthorizedHandler(() => {
  auth.clearSession();
  offline.reset();
  const currentName = router.currentRoute.value.name;
  if (currentName && currentName !== 'login') {
    void router.replace({ name: 'login', query: { reason: 'expired' } });
  }
});

app.mount('#app');

document.querySelector('#__child-loading__')?.remove();
