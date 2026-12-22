import { createApp } from 'vue';

import Vant from 'vant';
import 'vant/lib/index.css';

import { setUnauthorizedHandler } from '#/api/request';
import { useParentStore } from '#/stores/parent';
import { pinia } from '#/stores/index';
import '#/styles/parent.css';

import App from './App.vue';
import router from './router';

const app = createApp(App);
app.use(pinia);
app.use(router);
app.use(Vant);

setUnauthorizedHandler(() => {
  const store = useParentStore(pinia);
  store.clear();
  if (router.currentRoute.value.path !== '/login') {
    void router.replace({ path: '/login', query: { reason: 'expired' } });
  }
});

app.mount('#app');